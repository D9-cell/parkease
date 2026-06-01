package in.parkease.shared.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JwtUtil {

    public String generateToken(UUID userId, List<String> roles, Instant expiry) {
        String payload = userId + ":" + String.join(",", roles) + ":" + expiry.toEpochMilli();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
    }

    public Map<String, String> validateToken(String token) {
        String decoded = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
        String[] parts = decoded.split(":", 3);
        return Map.of(
            "userId", parts.length > 0 ? parts[0] : "",
            "roles", parts.length > 1 ? parts[1] : "",
            "expiry", parts.length > 2 ? parts[2] : "0"
        );
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(validateToken(token).get("userId"));
    }
}
