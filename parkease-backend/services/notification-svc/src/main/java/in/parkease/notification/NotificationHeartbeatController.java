package in.parkease.notification;

import in.parkease.backend.common.ApiEnvelope;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/notification")
public class NotificationHeartbeatController {

    private final NotificationService notificationService;

    public NotificationHeartbeatController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/previews")
    public ApiEnvelope<List<NotificationService.NotificationPreview>> previews() {
        return ApiEnvelope.success(notificationService.latest());
    }
}
