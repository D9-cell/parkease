package in.parkease.backend.auth;

import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserResolver {

    private final AuthService authService;

    public CurrentUserResolver(AuthService authService) {
        this.authService = authService;
    }

    public UserProfile requireUser(String authorizationHeader) {
        return authService.requireUser(authorizationHeader);
    }
}
