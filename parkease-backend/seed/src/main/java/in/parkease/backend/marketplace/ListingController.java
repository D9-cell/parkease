package in.parkease.backend.marketplace;

import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.ParkingSpot;
import in.parkease.backend.marketplace.MarketplaceModels.SpotAvailability;
import in.parkease.backend.marketplace.MarketplaceModels.SpotDetails;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ListingController {

    private final MarketplaceService marketplaceService;
    private final CurrentUserResolver currentUserResolver;

    public ListingController(MarketplaceService marketplaceService, CurrentUserResolver currentUserResolver) {
        this.marketplaceService = marketplaceService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/spots/{spotId}")
    public ApiEnvelope<SpotDetails> details(@PathVariable UUID spotId) {
        return ApiEnvelope.success(marketplaceService.spotDetails(spotId));
    }

    @GetMapping("/spots/{spotId}/availability")
    public ApiEnvelope<SpotAvailability> availability(
        @PathVariable UUID spotId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startTime,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endTime
    ) {
        return ApiEnvelope.success(marketplaceService.spotAvailability(spotId, startTime, endTime));
    }

    @GetMapping("/host/spots")
    public ApiEnvelope<List<ParkingSpot>> hostSpots(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(marketplaceService.hostSpots(currentUserResolver.requireUser(authorizationHeader)));
    }
}
