package kg.coffee.payment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Verify signature -> parse -> apply. Shared by the HTTP endpoint and the mock provider. */
@Component
@RequiredArgsConstructor
public class WebhookReceiver {

    private final WebhookSigner signer;
    private final ObjectMapper objectMapper;
    private final PaymentWebhookService service;

    public WebhookResult receive(String rawBody, String signature) {
        if (!signer.isValid(rawBody, signature)) {
            throw new InvalidSignatureException();
        }
        try {
            return service.handle(objectMapper.readValue(rawBody, PaymentEvent.class));
        } catch (JsonProcessingException e) {
            return WebhookResult.REJECTED;
        }
    }

    public static class InvalidSignatureException extends RuntimeException {
        public InvalidSignatureException() {
            super("Invalid webhook signature");
        }
    }
}
