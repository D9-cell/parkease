package in.parkease.analytics;

import in.parkease.backend.auth.AuthService;
import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiExceptionHandler;
import in.parkease.backend.config.WebConfig;
import in.parkease.backend.marketplace.AnalyticsController;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackageClasses = {
    AnalyticsApplication.class,
    ApiExceptionHandler.class,
    WebConfig.class,
    SeedCatalog.class
})
@Import({
    AnalyticsController.class,
    MarketplaceService.class,
    AuthService.class,
    CurrentUserResolver.class
})
public class AnalyticsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalyticsApplication.class, args);
    }
}
