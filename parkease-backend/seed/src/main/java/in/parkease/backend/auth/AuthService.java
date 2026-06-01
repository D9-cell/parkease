package in.parkease.backend.auth;

import in.parkease.backend.marketplace.MarketplaceModels.AuthSession;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.seed.SeedCatalog;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final String TOKEN_PREFIX = "demo-token-";

    private final SeedCatalog seedCatalog;

    public AuthService(SeedCatalog seedCatalog) {
        this.seedCatalog = seedCatalog;
    }

    public AuthSession login(UUID userId, String phone) {
        UserProfile user = userId != null
            ? seedCatalog.findUser(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo user not found"))
            : seedCatalog.findUserByPhone(phone).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo user not found"));
        return buildSession(user);
    }

    public AuthSession currentSession(String authorizationHeader) {
        UserProfile user = requireUser(authorizationHeader);
        return buildSession(user);
    }

    public UserProfile requireUser(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing Authorization header");
        }
        String token = authorizationHeader.startsWith(HttpHeaders.AUTHORIZATION.substring(0, 0))
            ? authorizationHeader
            : authorizationHeader;
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (!token.startsWith(TOKEN_PREFIX)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unsupported demo token");
        }
        try {
            UUID userId = UUID.fromString(token.substring(TOKEN_PREFIX.length()));
            return seedCatalog.findUser(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown demo user"));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Malformed demo token");
        }
    }

    public String tokenFor(UserProfile user) {
        return TOKEN_PREFIX + user.id();
    }

    private AuthSession buildSession(UserProfile user) {
        return new AuthSession(tokenFor(user), user, seedCatalog.vehiclesByOwner(user.id()));
    }
}
