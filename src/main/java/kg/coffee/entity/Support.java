package kg.coffee.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "supports")
public class Support {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id", nullable = false)
    private Creator creator;

    @Column(nullable = false)
    private String supporterName;

    private String message;

    @Column(nullable = false)
    private int coffees;

    /** Fixed when the support is created: later price changes do not affect it. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "private_message", nullable = false)
    private boolean privateMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SupportStatus status = SupportStatus.PENDING;

    @Column(nullable = false, unique = true)
    private String checkoutToken;

    private String providerPaymentId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant paidAt;

    public Support(Creator creator, String supporterName, String message, int coffees,
                   boolean privateMessage, String checkoutToken) {
        this.creator = creator;
        this.supporterName = supporterName;
        this.message = message;
        this.coffees = coffees;
        this.privateMessage = privateMessage;
        this.checkoutToken = checkoutToken;
        this.amount = creator.getCoffeePrice().multiply(BigDecimal.valueOf(coffees));
    }

    public void markPaid(String providerPaymentId) {
        this.status = SupportStatus.PAID;
        this.providerPaymentId = providerPaymentId;
        this.paidAt = Instant.now();
    }

    public void markFailed(String providerPaymentId) {
        this.status = SupportStatus.FAILED;
        this.providerPaymentId = providerPaymentId;
    }
}
