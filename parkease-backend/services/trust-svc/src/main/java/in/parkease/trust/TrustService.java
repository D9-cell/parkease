package in.parkease.trust;

import in.parkease.backend.marketplace.MarketplaceModels.BookingStatus;
import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceService;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Service;

@Service
public class TrustService {

    private final MarketplaceService marketplaceService;
    private final List<Review> reviews = new CopyOnWriteArrayList<>();
    private final List<Dispute> disputes = new CopyOnWriteArrayList<>();

    public TrustService(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    public List<ReviewWindow> eligibleReviews(UserProfile user) {
        List<ReviewWindow> windows = new ArrayList<>();
        for (BookingView booking : marketplaceService.myBookings(user)) {
            if (booking.status() == BookingStatus.COMPLETED) {
                windows.add(new ReviewWindow(booking.bookingId(), booking.spotTitle(), booking.hostName(), booking.endTime(), booking.endTime().plusHours(72)));
            }
        }
        return windows;
    }

    public Review submitReview(UserProfile user, CreateReviewRequest request) {
        Review review = new Review(UUID.randomUUID(), request.bookingId(), user.id(), request.rating(), request.comment(), OffsetDateTime.now());
        reviews.add(review);
        return review;
    }

    public List<Review> reviewsForUser(UserProfile user) {
        return reviews.stream().filter(review -> review.authorId().equals(user.id())).toList();
    }

    public Dispute createDispute(UserProfile user, CreateDisputeRequest request) {
        Dispute dispute = new Dispute(UUID.randomUUID(), request.bookingId(), user.id(), request.reason(), "OPEN", OffsetDateTime.now());
        disputes.add(dispute);
        return dispute;
    }

    public List<Dispute> disputesForUser(UserProfile user) {
        return disputes.stream().filter(dispute -> dispute.authorId().equals(user.id())).toList();
    }

    public record Review(UUID id, UUID bookingId, UUID authorId, int rating, String comment, OffsetDateTime createdAt) {
    }

    public record Dispute(UUID id, UUID bookingId, UUID authorId, String reason, String status, OffsetDateTime createdAt) {
    }

    public record ReviewWindow(UUID bookingId, String spotTitle, String hostName, OffsetDateTime completedAt, OffsetDateTime closesAt) {
    }

    public record CreateReviewRequest(UUID bookingId, int rating, String comment) {
    }

    public record CreateDisputeRequest(UUID bookingId, String reason) {
    }
}
