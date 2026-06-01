package in.parkease.payment;

import in.parkease.backend.common.ApiExceptionHandler;
import in.parkease.backend.config.WebConfig;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackageClasses = {
    PaymentApplication.class,
    ApiExceptionHandler.class,
    WebConfig.class,
    SeedCatalog.class
})
@Import(MarketplaceService.class)
public class PaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }
}
