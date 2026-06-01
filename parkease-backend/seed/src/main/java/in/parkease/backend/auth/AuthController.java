package in.parkease.backend.auth;

import in.parkease.backend.common.ApiEnvelope;
import in.parkease.backend.marketplace.MarketplaceModels.AuthSession;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/demo-login")
    public ApiEnvelope<AuthSession> demoLogin(@RequestBody DemoLoginRequest request) {
        if (request.userId() == null && (request.phone() == null || request.phone().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Either userId or phone is required");
        }
        return ApiEnvelope.success(authService.login(request.userId(), request.phone()));
    }

    @GetMapping("/session")
    public ApiEnvelope<AuthSession> session(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(authService.currentSession(authorizationHeader));
    }

    public record DemoLoginRequest(UUID userId, @NotBlank(message = "Phone is required when userId is absent") String phone) {
    }
}
