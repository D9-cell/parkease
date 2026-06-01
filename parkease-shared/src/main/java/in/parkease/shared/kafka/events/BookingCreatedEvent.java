package in.parkease.shared.kafka.events;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record BookingCreatedEvent(UUID bookingId, UUID spotId, UUID driverId, OffsetDateTime startTime, OffsetDateTime endTime, BigDecimal amount) {
}
