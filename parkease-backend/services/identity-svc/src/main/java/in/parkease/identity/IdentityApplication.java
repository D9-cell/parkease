package in.parkease.identity;

import in.parkease.backend.auth.AuthController;
import in.parkease.backend.auth.AuthService;
import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiExceptionHandler;
import in.parkease.backend.config.WebConfig;
import in.parkease.backend.seed.SeedCatalog;
import in.parkease.shared.exception.GlobalExceptionHandler;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackageClasses = {
    IdentityApplication.class,
    ApiExceptionHandler.class,
    WebConfig.class,
    SeedCatalog.class,
    GlobalExceptionHandler.class
})
@Import({
    AuthController.class,
    AuthService.class,
    CurrentUserResolver.class
})
public class IdentityApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityApplication.class, args);
    }
}
