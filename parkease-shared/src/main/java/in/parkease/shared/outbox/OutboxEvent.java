package in.parkease.shared.outbox;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEvent(UUID id, String topic, String eventKey, String payload, boolean sent, OffsetDateTime createdAt) {

    public static OutboxEvent of(String topic, String eventKey, String payload) {
        return new OutboxEvent(UUID.randomUUID(), topic, eventKey, payload, false, OffsetDateTime.now());
    }
}
