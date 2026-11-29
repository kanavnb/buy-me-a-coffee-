package kg.coffee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "processed_webhook_events")
public class ProcessedWebhookEvent {

    @Id
    private String eventId;

    @Column(nullable = false)
    private Instant receivedAt = Instant.now();

    public ProcessedWebhookEvent(String eventId) {
        this.eventId = eventId;
    }
}
