package kg.coffee.payment;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookSignerTest {

    private final WebhookSigner signer = new WebhookSigner("secret");

    @Test
    void matchesKnownHmacSha256Vector() {
        // echo -n '{"a":1}' | openssl dgst -sha256 -hmac secret
        assertThat(signer.sign("{\"a\":1}")).isEqualTo("aa9e2e3575f5d7098b6caccd790888c36d5fdb63342a73bada2d6a51747a8494");
    }

    @Test
    void anyChangeToTheBodyInvalidatesTheSignature() {
        String body = "{\"amount\":150.00}";
        String sig = signer.sign(body);
        assertThat(signer.isValid(body, sig)).isTrue();
        assertThat(signer.isValid(body, sig.toUpperCase())).isTrue();
        assertThat(signer.isValid("{\"amount\":15000.00}", sig)).isFalse();
        assertThat(signer.isValid(body, null)).isFalse();
        assertThat(new WebhookSigner("other-secret").isValid(body, sig)).isFalse();
    }
}
