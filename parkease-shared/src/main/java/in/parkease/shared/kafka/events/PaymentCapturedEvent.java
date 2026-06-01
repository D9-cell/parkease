package in.parkease.shared.kafka.events;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentCapturedEvent(UUID bookingId, String paymentReference, BigDecimal amount) {
}
