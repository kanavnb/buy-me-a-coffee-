package kg.coffee.payment;

import java.math.BigDecimal;

/**
 * Webhook payload from the payment provider.
 *
 * @param eventId        unique per event; providers retry, so the same id may arrive many times
 * @param checkoutToken  our reference that we gave the provider when the checkout started
 * @param paymentId      provider's own payment id
 * @param status         "succeeded" or "failed"
 * @param amount         amount actually charged
 */
public record PaymentEvent(String eventId, String checkoutToken, String paymentId, String status,
                           BigDecimal amount, String currency) {
}
