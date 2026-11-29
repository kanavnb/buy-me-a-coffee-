package kg.coffee.controller;

import kg.coffee.entity.Support;
import kg.coffee.entity.SupportStatus;
import kg.coffee.payment.MockPaymentProvider;
import kg.coffee.service.SupportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The hosted payment page of the simulated provider. With a real provider the supporter would be
 * redirected to the provider's site here, and the result would come back only via the webhook.
 */
@Controller
@RequiredArgsConstructor
public class CheckoutController {

    private final SupportService supportService;
    private final MockPaymentProvider provider;

    @GetMapping("/checkout/{token}")
    public String checkout(@PathVariable String token, Model model) {
        Support support = supportService.byCheckoutToken(token);
        if (support.getStatus() != SupportStatus.PENDING) {
            return "redirect:/c/" + support.getCreator().getSlug();
        }
        model.addAttribute("support", support);
        return "checkout";
    }

    @PostMapping("/checkout/{token}/pay")
    public String pay(@PathVariable String token, RedirectAttributes redirect) {
        return finish(token, true, redirect);
    }

    @PostMapping("/checkout/{token}/cancel")
    public String cancel(@PathVariable String token, RedirectAttributes redirect) {
        return finish(token, false, redirect);
    }

    private String finish(String token, boolean success, RedirectAttributes redirect) {
        Support support = supportService.byCheckoutToken(token);
        if (support.getStatus() == SupportStatus.PENDING) {
            provider.complete(support, success);
        }
        redirect.addFlashAttribute(success ? "thanks" : "cancelled", support.getSupporterName());
        return "redirect:/c/" + support.getCreator().getSlug();
    }
}
