package in.parkease.backend.marketplace;

import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.Amenity;
import in.parkease.backend.marketplace.MarketplaceModels.SearchResult;
import in.parkease.backend.marketplace.MarketplaceModels.VehicleType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/spots")
public class SearchController {

    private final MarketplaceService marketplaceService;

    public SearchController(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    @GetMapping("/search")
    public ApiEnvelope<java.util.List<SearchResult>> search(
        @RequestParam(required = false) Double lat,
        @RequestParam(required = false) Double lng,
        @RequestParam(required = false) UUID cityId,
        @RequestParam(required = false) UUID subAreaId,
        @RequestParam(required = false) String query,
        @RequestParam(required = false) VehicleType vehicleType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startTime,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endTime,
        @RequestParam(required = false) BigDecimal maxPricePerHour,
        @RequestParam(required = false) String amenities,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiEnvelope.success(marketplaceService.search(new MarketplaceService.SearchQuery(
            lat,
            lng,
            cityId,
            subAreaId,
            query,
            vehicleType,
            startTime,
            endTime,
            maxPricePerHour,
            parseAmenities(amenities),
            limit
        )));
    }

    private Set<Amenity> parseAmenities(String amenities) {
        if (amenities == null || amenities.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(amenities.split(","))
            .map(value -> value.trim().toUpperCase(Locale.ROOT))
            .filter(value -> !value.isBlank())
            .map(Amenity::valueOf)
            .collect(Collectors.toSet());
    }
}
