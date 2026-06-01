package in.parkease.notification;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    public List<NotificationPreview> latest() {
        return List.of(
            new NotificationPreview("SMS", "booking.confirmed", "Driver booking confirmation template", OffsetDateTime.now().minusMinutes(8)),
            new NotificationPreview("PUSH", "booking.active", "Host arrival notification template", OffsetDateTime.now().minusMinutes(4)),
            new NotificationPreview("EMAIL", "payment.payout_initiated", "Host payout advice template", OffsetDateTime.now().minusMinutes(1))
        );
    }

    public record NotificationPreview(String channel, String eventType, String templateName, OffsetDateTime generatedAt) {
    }
}
