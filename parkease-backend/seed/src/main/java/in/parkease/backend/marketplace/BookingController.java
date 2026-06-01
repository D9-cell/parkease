package in.parkease.backend.marketplace;

import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceModels.SpotAvailability;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class BookingController {

    private final MarketplaceService marketplaceService;
    private final CurrentUserResolver currentUserResolver;

    public BookingController(MarketplaceService marketplaceService, CurrentUserResolver currentUserResolver) {
        this.marketplaceService = marketplaceService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/bookings")
    public ApiEnvelope<BookingView> createBooking(
        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader,
        @RequestBody CreateBookingRequest request
    ) {
        return ApiEnvelope.success(marketplaceService.createBooking(
            currentUserResolver.requireUser(authorizationHeader),
            new MarketplaceService.CreateBookingCommand(
                request.spotId(),
                request.vehicleId(),
                request.startTime(),
                request.endTime(),
                request.idempotencyKey(),
                request.note()
            )
        ));
    }

    @GetMapping("/bookings/me")
    public ApiEnvelope<List<BookingView>> myBookings(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(marketplaceService.myBookings(currentUserResolver.requireUser(authorizationHeader)));
    }

    @GetMapping("/bookings/spots/{spotId}/availability")
    public ApiEnvelope<SpotAvailability> availability(
        @PathVariable UUID spotId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startTime,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endTime
    ) {
        return ApiEnvelope.success(marketplaceService.spotAvailability(spotId, startTime, endTime));
    }

    @GetMapping("/host/bookings")
    public ApiEnvelope<List<BookingView>> hostBookings(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(marketplaceService.hostBookings(currentUserResolver.requireUser(authorizationHeader)));
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public ApiEnvelope<BookingView> cancel(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader, @PathVariable UUID bookingId) {
        return ApiEnvelope.success(marketplaceService.cancelBooking(currentUserResolver.requireUser(authorizationHeader), bookingId));
    }

    @PostMapping("/bookings/{bookingId}/checkin")
    public ApiEnvelope<BookingView> checkIn(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader, @PathVariable UUID bookingId) {
        return ApiEnvelope.success(marketplaceService.checkIn(currentUserResolver.requireUser(authorizationHeader), bookingId));
    }

    @PostMapping("/bookings/{bookingId}/checkout")
    public ApiEnvelope<BookingView> checkOut(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader, @PathVariable UUID bookingId) {
        return ApiEnvelope.success(marketplaceService.checkOut(currentUserResolver.requireUser(authorizationHeader), bookingId));
    }

    public record CreateBookingRequest(
        @NotNull UUID spotId,
        @NotNull UUID vehicleId,
        @NotNull OffsetDateTime startTime,
        @NotNull OffsetDateTime endTime,
        String idempotencyKey,
        String note
    ) {
    }
}
