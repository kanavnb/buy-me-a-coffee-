package kg.coffee.payment;

import kg.coffee.entity.ProcessedWebhookEvent;
import kg.coffee.entity.Support;
import kg.coffee.entity.SupportStatus;
import kg.coffee.repository.ProcessedWebhookEventRepository;
import kg.coffee.repository.SupportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applies payment results. Rules:
 * <ul>
 *   <li>each eventId is applied once (provider retries are acknowledged and ignored);</li>
 *   <li>the charged amount and currency must match what we asked for;</li>
 *   <li>only a PENDING support can change status, so a late "failed" cannot undo a payment.</li>
 * </ul>
 * The caller has already verified the signature.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWebhookService {

    private final SupportRepository supportRepository;
    private final ProcessedWebhookEventRepository processedEvents;

    @Value("${app.payments.currency}")
    private String currency;

    @Transactional
    public WebhookResult handle(PaymentEvent event) {
        if (event.eventId() == null || event.checkoutToken() == null || event.status() == null) {
            return WebhookResult.REJECTED;
        }
        if (processedEvents.existsById(event.eventId())) {
            return WebhookResult.DUPLICATE;
        }
        Support support = supportRepository.findByCheckoutToken(event.checkoutToken()).orElse(null);
        if (support == null) {
            log.warn("Webhook {} for unknown checkout {}", event.eventId(), event.checkoutToken());
            return WebhookResult.REJECTED;
        }
        if (support.getStatus() != SupportStatus.PENDING) {
            processedEvents.save(new ProcessedWebhookEvent(event.eventId()));
            return WebhookResult.DUPLICATE;
        }

        switch (event.status()) {
            case "succeeded" -> {
                boolean amountMatches = event.amount() != null && event.amount().compareTo(support.getAmount()) == 0
                        && currency.equals(event.currency());
                if (!amountMatches) {
                    log.warn("Webhook {} amount {} {} does not match support {} ({} {})", event.eventId(),
                            event.amount(), event.currency(), support.getId(), support.getAmount(), currency);
                    return WebhookResult.REJECTED;
                }
                support.markPaid(event.paymentId());
            }
            case "failed" -> support.markFailed(event.paymentId());
            default -> {
                return WebhookResult.REJECTED;
            }
        }
        // the primary key on event_id also protects against two deliveries racing each other
        processedEvents.saveAndFlush(new ProcessedWebhookEvent(event.eventId()));
        return WebhookResult.APPLIED;
    }
}
