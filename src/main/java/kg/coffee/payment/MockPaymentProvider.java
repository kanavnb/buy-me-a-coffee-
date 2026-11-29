package kg.coffee.payment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import kg.coffee.entity.Support;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Stands in for a real payment provider (Stripe, Freedom Pay, ...). It produces exactly what a
 * provider would send — a signed JSON event — and pushes it through the same verification path
 * as the public webhook endpoint, so swapping in a real provider changes only this class.
 */
@Component
@RequiredArgsConstructor
public class MockPaymentProvider {

    private final ObjectMapper objectMapper;
    private final WebhookSigner signer;
    private final WebhookReceiver receiver;

    @Value("${app.payments.currency}")
    private String currency;

    public WebhookResult complete(Support support, boolean success) {
        PaymentEvent event = new PaymentEvent("evt_" + UUID.randomUUID(), support.getCheckoutToken(),
                "pay_" + UUID.randomUUID(), success ? "succeeded" : "failed", support.getAmount(), currency);
        try {
            String body = objectMapper.writeValueAsString(event);
            return receiver.receive(body, signer.sign(body));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
