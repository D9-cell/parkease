package in.parkease.payment;

import in.parkease.backend.marketplace.MarketplaceModels.BookingStatus;
import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PaymentService {

    private final MarketplaceService marketplaceService;

    public PaymentService(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    public PaymentSummary bookingPayment(UUID bookingId) {
        BookingView booking = marketplaceService.myBookingsForAllUsers().stream()
            .filter(candidate -> candidate.bookingId().equals(bookingId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        BigDecimal totalAmount = booking.lockedPrice();
        BigDecimal platformFee = totalAmount.multiply(BigDecimal.valueOf(0.15)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tds = booking.status() == BookingStatus.COMPLETED || booking.status() == BookingStatus.ACTIVE
            ? totalAmount.multiply(BigDecimal.valueOf(0.01)).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal hostPayout = totalAmount.subtract(platformFee).subtract(tds).setScale(2, RoundingMode.HALF_UP);
        List<LedgerEntry> entries = List.of(
            new LedgerEntry("ORDER_CREATED", totalAmount, "SUCCESS", booking.startTime(), booking.paymentReference()),
            new LedgerEntry("PLATFORM_FEE", platformFee, "SUCCESS", booking.startTime(), "15% marketplace fee"),
            new LedgerEntry("TDS_DEDUCTED", tds, tds.compareTo(BigDecimal.ZERO) > 0 ? "SUCCESS" : "SKIPPED", booking.endTime(), "1% TDS policy"),
            new LedgerEntry("PAYOUT", hostPayout, booking.status() == BookingStatus.COMPLETED ? "INITIATED" : "PENDING", booking.endTime(), "Mock Razorpay Route transfer")
        );
        return new PaymentSummary(
            booking.bookingId(),
            totalAmount,
            platformFee,
            tds,
            hostPayout,
            "INR",
            "INV-" + booking.bookingId().toString().substring(0, 8).toUpperCase(),
            "/api/v1/payments/bookings/" + booking.bookingId() + "/invoice",
            entries
        );
    }

    public record PaymentSummary(
        UUID bookingId,
        BigDecimal totalAmount,
        BigDecimal platformFee,
        BigDecimal tds,
        BigDecimal hostPayout,
        String currency,
        String invoiceNumber,
        String invoicePath,
        List<LedgerEntry> ledger
    ) {
    }

    public record LedgerEntry(String eventType, BigDecimal amount, String status, OffsetDateTime createdAt, String metadata) {
    }
}
