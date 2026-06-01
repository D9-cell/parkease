package in.parkease.trust;

import in.parkease.backend.auth.AuthService;
import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiExceptionHandler;
import in.parkease.backend.config.WebConfig;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackageClasses = {
    TrustApplication.class,
    ApiExceptionHandler.class,
    WebConfig.class,
    SeedCatalog.class
})
@Import({
    AuthService.class,
    CurrentUserResolver.class,
    MarketplaceService.class
})
public class TrustApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrustApplication.class, args);
    }
}
