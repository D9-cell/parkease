package in.parkease.backend.ai;

import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiEnvelope;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
public class AiController {

    private final AiService aiService;
    private final CurrentUserResolver currentUserResolver;

    public AiController(AiService aiService, CurrentUserResolver currentUserResolver) {
        this.aiService = aiService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping
    public ApiEnvelope<AiService.ChatReply> chat(
        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader,
        @RequestBody AiService.ChatRequest request
    ) {
        return ApiEnvelope.success(aiService.reply(currentUserResolver.requireUser(authorizationHeader), request));
    }

    @DeleteMapping("/session")
    public ApiEnvelope<Void> clearSession(@RequestParam String sessionId) {
        aiService.clearSession(sessionId);
        return ApiEnvelope.success(null);
    }
}
