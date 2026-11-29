package kg.coffee.controller;

import kg.coffee.payment.WebhookReceiver;
import kg.coffee.payment.WebhookResult;
import kg.coffee.payment.WebhookSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Payment provider -> us. The body is read as a raw String because the signature is computed
 * over the exact bytes; re-serializing parsed JSON would change them.
 * Duplicates answer 200 so the provider stops retrying.
 */
@RestController
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookReceiver receiver;

    @PostMapping("/api/payments/webhook")
    public ResponseEntity<Map<String, String>> webhook(@RequestBody String body,
                                                       @RequestHeader(value = WebhookSigner.HEADER, required = false)
                                                       String signature) {
        WebhookResult result = receiver.receive(body, signature);
        HttpStatus status = result == WebhookResult.REJECTED ? HttpStatus.UNPROCESSABLE_ENTITY : HttpStatus.OK;
        return ResponseEntity.status(status).body(Map.of("result", result.name()));
    }

    @ExceptionHandler(WebhookReceiver.InvalidSignatureException.class)
    public ResponseEntity<Map<String, String>> invalidSignature() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "invalid signature"));
    }
}
