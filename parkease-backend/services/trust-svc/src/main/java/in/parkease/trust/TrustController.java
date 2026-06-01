package in.parkease.trust;

import in.parkease.backend.auth.CurrentUserResolver;
import in.parkease.backend.common.ApiEnvelope;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class TrustController {

    private final TrustService trustService;
    private final CurrentUserResolver currentUserResolver;

    public TrustController(TrustService trustService, CurrentUserResolver currentUserResolver) {
        this.trustService = trustService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/reviews/window")
    public ApiEnvelope<List<TrustService.ReviewWindow>> reviewWindow(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(trustService.eligibleReviews(currentUserResolver.requireUser(authorizationHeader)));
    }

    @GetMapping("/reviews")
    public ApiEnvelope<List<TrustService.Review>> reviews(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(trustService.reviewsForUser(currentUserResolver.requireUser(authorizationHeader)));
    }

    @PostMapping("/reviews")
    public ApiEnvelope<TrustService.Review> createReview(
        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader,
        @RequestBody TrustService.CreateReviewRequest request
    ) {
        return ApiEnvelope.success(trustService.submitReview(currentUserResolver.requireUser(authorizationHeader), request));
    }

    @GetMapping("/disputes")
    public ApiEnvelope<List<TrustService.Dispute>> disputes(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return ApiEnvelope.success(trustService.disputesForUser(currentUserResolver.requireUser(authorizationHeader)));
    }

    @PostMapping("/disputes")
    public ApiEnvelope<TrustService.Dispute> createDispute(
        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader,
        @RequestBody TrustService.CreateDisputeRequest request
    ) {
        return ApiEnvelope.success(trustService.createDispute(currentUserResolver.requireUser(authorizationHeader), request));
    }
}
