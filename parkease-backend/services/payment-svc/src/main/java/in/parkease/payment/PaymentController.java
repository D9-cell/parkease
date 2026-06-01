package in.parkease.payment;

import in.parkease.backend.common.ApiEnvelope;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/bookings/{bookingId}")
    public ApiEnvelope<PaymentService.PaymentSummary> bookingPayment(@PathVariable UUID bookingId) {
        return ApiEnvelope.success(paymentService.bookingPayment(bookingId));
    }
}
