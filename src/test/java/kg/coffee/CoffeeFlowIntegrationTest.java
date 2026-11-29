package kg.coffee;

import com.fasterxml.jackson.databind.ObjectMapper;
import kg.coffee.entity.Support;
import kg.coffee.entity.SupportStatus;
import kg.coffee.payment.PaymentEvent;
import kg.coffee.payment.WebhookSigner;
import kg.coffee.repository.SupportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CoffeeFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    WebhookSigner signer;

    @Autowired
    SupportRepository supports;

    // ---------- signup & login ----------

    @Test
    void signupCreatesPageAndLogsIn() throws Exception {
        String slug = slug();
        MockHttpSession session = signup(slug);
        mvc.perform(get("/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/c/" + slug)));
        mvc.perform(get("/c/{slug}", slug)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Buy Creator " + slug + " a coffee")));
    }

    @Test
    void signupRejectsTakenAndReservedSlugs() throws Exception {
        String slug = slug();
        signup(slug);
        for (String bad : new String[]{slug, "dashboard", "A_B", "x"}) {
            mvc.perform(post("/signup").with(csrf())
                            .param("email", slug() + "@test.kg").param("password", "password123")
                            .param("displayName", "Someone").param("slug", bad).param("coffeePrice", "150"))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeHasFieldErrors("form", "slug"));
        }
    }

    @Test
    void formsRequireCsrfToken() throws Exception {
        mvc.perform(post("/signup").param("email", "a@b.kg")).andExpect(status().isForbidden());
    }

    @Test
    void dashboardRequiresLogin() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    // ---------- supporting ----------

    @Test
    void paidSupportShowsOnPageAndDashboardPrivateMessageOnlyOnDashboard() throws Exception {
        String slug = slug();
        MockHttpSession creator = signup(slug);

        String publicToken = startSupport(slug, "Aibek", "Great videos!", 2, false);
        String privateToken = startSupport(slug, "Aida", "secret thanks", 1, true);
        // a PENDING support is not counted anywhere yet
        mvc.perform(get("/c/{slug}", slug)).andExpect(content().string(not(containsString("Aibek"))));

        mvc.perform(post("/checkout/{t}/pay", publicToken).with(csrf()))
                .andExpect(redirectedUrl("/c/" + slug))
                .andExpect(flash().attribute("thanks", "Aibek"));
        mvc.perform(post("/checkout/{t}/pay", privateToken).with(csrf()));

        Support paid = supports.findByCheckoutToken(publicToken).orElseThrow();
        assertThat(paid.getStatus()).isEqualTo(SupportStatus.PAID);
        assertThat(paid.getAmount()).isEqualByComparingTo("300.00");

        mvc.perform(get("/c/{slug}", slug))
                .andExpect(content().string(containsString("Great videos!")))
                .andExpect(content().string(containsString("Aida")))
                .andExpect(content().string(not(containsString("secret thanks"))))
                .andExpect(content().string(containsString("2 supporters · 3 coffees")));
        mvc.perform(get("/dashboard").session(creator))
                .andExpect(content().string(containsString("secret thanks")))
                .andExpect(content().string(containsString("450 KGS")));
    }

    @Test
    void cancelledPaymentIsNotCounted() throws Exception {
        String slug = slug();
        signup(slug);
        String token = startSupport(slug, "Bakyt", null, 3, false);
        mvc.perform(post("/checkout/{t}/cancel", token).with(csrf()))
                .andExpect(flash().attributeExists("cancelled"));
        assertThat(supports.findByCheckoutToken(token).orElseThrow().getStatus()).isEqualTo(SupportStatus.FAILED);
        mvc.perform(get("/c/{slug}", slug)).andExpect(content().string(containsString("0 supporters")));
    }

    @Test
    void supportFormIsValidated() throws Exception {
        String slug = slug();
        signup(slug);
        mvc.perform(post("/c/{slug}/support", slug).with(csrf())
                        .param("supporterName", "").param("coffees", "50"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "supporterName", "coffees"));
    }

    // ---------- webhook ----------

    @Test
    void webhookRejectsBadSignature() throws Exception {
        String token = newPendingSupport();
        String body = event("evt_" + UUID.randomUUID(), token, "succeeded", "150.00");
        mvc.perform(post("/api/payments/webhook").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header(WebhookSigner.HEADER, "deadbeef"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/payments/webhook").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        assertThat(supports.findByCheckoutToken(token).orElseThrow().getStatus()).isEqualTo(SupportStatus.PENDING);
    }

    @Test
    void webhookRetriesAreAppliedOnce() throws Exception {
        String token = newPendingSupport();
        String body = event("evt_" + UUID.randomUUID(), token, "succeeded", "150.00");

        sendSigned(body).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("APPLIED"));
        sendSigned(body).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("DUPLICATE"));
        // a late "failed" for an already paid support cannot undo it
        sendSigned(event("evt_" + UUID.randomUUID(), token, "failed", "150.00"))
                .andExpect(jsonPath("$.result").value("DUPLICATE"));

        assertThat(supports.findByCheckoutToken(token).orElseThrow().getStatus()).isEqualTo(SupportStatus.PAID);
    }

    @Test
    void webhookWithWrongAmountIsRejected() throws Exception {
        String token = newPendingSupport();
        sendSigned(event("evt_" + UUID.randomUUID(), token, "succeeded", "1.00"))
                .andExpect(status().isUnprocessableEntity());
        sendSigned(event("evt_" + UUID.randomUUID(), "no-such-token", "succeeded", "150.00"))
                .andExpect(status().isUnprocessableEntity());
        assertThat(supports.findByCheckoutToken(token).orElseThrow().getStatus()).isEqualTo(SupportStatus.PENDING);
    }

    // ---------- helpers ----------

    private static String slug() {
        return "c-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private MockHttpSession signup(String slug) throws Exception {
        var result = mvc.perform(post("/signup").with(csrf())
                        .param("email", slug + "@test.kg").param("password", "password123")
                        .param("displayName", "Creator " + slug).param("slug", slug).param("coffeePrice", "150"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard?welcome"))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession();
    }

    private String startSupport(String slug, String name, String message, int coffees, boolean isPrivate) throws Exception {
        var req = post("/c/{slug}/support", slug).with(csrf())
                .param("supporterName", name).param("coffees", String.valueOf(coffees))
                .param("privateMessage", String.valueOf(isPrivate));
        if (message != null) {
            req.param("message", message);
        }
        String location = mvc.perform(req).andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(location).startsWith("/checkout/");
        return location.substring("/checkout/".length());
    }

    private String newPendingSupport() throws Exception {
        String slug = slug();
        signup(slug);
        return startSupport(slug, "Tester", null, 1, false);
    }

    private String event(String id, String token, String status, String amount) throws Exception {
        return json.writeValueAsString(new PaymentEvent(id, token, "pay_test", status, new BigDecimal(amount), "KGS"));
    }

    private org.springframework.test.web.servlet.ResultActions sendSigned(String body) throws Exception {
        return mvc.perform(post("/api/payments/webhook").contentType(MediaType.APPLICATION_JSON).content(body)
                .header(WebhookSigner.HEADER, signer.sign(body)));
    }
}
