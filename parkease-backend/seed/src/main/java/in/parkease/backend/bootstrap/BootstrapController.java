package in.parkease.backend.bootstrap;

import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.BootstrapSnapshot;
import in.parkease.backend.marketplace.MarketplaceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class BootstrapController {

    private final MarketplaceService marketplaceService;

    public BootstrapController(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    @GetMapping("/bootstrap")
    public ApiEnvelope<BootstrapSnapshot> bootstrap() {
        return ApiEnvelope.success(marketplaceService.bootstrapSnapshot());
    }
}
