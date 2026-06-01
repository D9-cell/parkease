package in.parkease.backend.marketplace;

import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.HostMetrics;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class AnalyticsController {

    private final MarketplaceService marketplaceService;
    private final CurrentUserResolver currentUserResolver;

    public AnalyticsController(MarketplaceService marketplaceService, CurrentUserResolver currentUserResolver) {
        this.marketplaceService = marketplaceService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/host")
    public ApiEnvelope<HostMetrics> hostMetrics(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(marketplaceService.hostMetrics(currentUserResolver.requireUser(authorizationHeader)));
    }
}
