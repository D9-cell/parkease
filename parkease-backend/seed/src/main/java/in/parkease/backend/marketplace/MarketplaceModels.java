package in.parkease.backend.marketplace;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class MarketplaceModels {

    private MarketplaceModels() {
    }

    public enum Role {
        DRIVER,
        HOST,
        ADMIN
    }

    public enum VehicleType {
        TWO_WHEELER,
        FOUR_WHEELER,
        SUV,
        COMMERCIAL
    }

    public enum Amenity {
        COVERED,
        CCTV,
        EV_CHARGING,
        SECURITY_GUARD,
        GATED,
        FAST_EXIT,
        WASHROOM,
        SHADE
    }

    public enum BookingStatus {
        INITIATED,
        PENDING_PAYMENT,
        CONFIRMED,
        ACTIVE,
        COMPLETED,
        CANCELLED,
        TIMED_OUT,
        OVERSTAY
    }

    public record City(UUID id, String name, String state, double latitude, double longitude) {
    }

    public record SubArea(UUID id, UUID cityId, String name, double latitude, double longitude) {
    }

    public record UserProfile(
        UUID id,
        String fullName,
        String phone,
        UUID cityId,
        Set<Role> roles,
        double rating,
        boolean verified,
        BigDecimal walletBalance,
        String avatarColor
    ) {
    }

    public record Vehicle(
        UUID id,
        UUID ownerId,
        String registrationNumber,
        VehicleType type,
        String model,
        String color
    ) {
    }

    public record ParkingSpot(
        UUID id,
        UUID ownerId,
        UUID cityId,
        UUID subAreaId,
        String title,
        String description,
        String address,
        double latitude,
        double longitude,
        Set<VehicleType> supportedVehicles,
        Set<Amenity> amenities,
        BigDecimal pricePerHour,
        double rating,
        int reviewCount,
        boolean active,
        boolean instantBook,
        boolean verified,
        String accessType
    ) {
    }

    public record AvailabilityWindow(DayOfWeek dayOfWeek, LocalTime openTime, LocalTime closeTime) {
    }

    public record BlockedSlot(OffsetDateTime startTime, OffsetDateTime endTime, BookingStatus status) {
    }

    public record SearchResult(
        UUID spotId,
        String title,
        String address,
        String cityName,
        String subAreaName,
        BigDecimal pricePerHour,
        BigDecimal estimatedTotal,
        double distanceKm,
        double rating,
        int reviewCount,
        Set<Amenity> amenities,
        Set<VehicleType> vehicleTypes,
        boolean available,
        boolean verified,
        boolean instantBook,
        double latitude,
        double longitude,
        String accessType,
        String hostName
    ) {
    }

    public record SpotDetails(
        ParkingSpot spot,
        City city,
        SubArea subArea,
        UserProfile host,
        List<AvailabilityWindow> weeklyWindows,
        List<BlockedSlot> upcomingBlockedSlots,
        List<String> highlights
    ) {
    }

    public record SpotAvailability(
        UUID spotId,
        OffsetDateTime requestedStart,
        OffsetDateTime requestedEnd,
        boolean available,
        List<AvailabilityWindow> weeklyWindows,
        List<BlockedSlot> blockedSlots
    ) {
    }

    public record AuthSession(String token, UserProfile user, List<Vehicle> vehicles) {
    }

    public record BookingView(
        UUID bookingId,
        UUID spotId,
        String spotTitle,
        String cityName,
        String subAreaName,
        String hostName,
        String driverName,
        String vehicleNumber,
        VehicleType vehicleType,
        BookingStatus status,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        BigDecimal lockedPrice,
        String qrToken,
        String pin,
        String paymentReference,
        String note,
        boolean cancellable,
        boolean canCheckIn,
        boolean canCheckOut
    ) {
    }

    public record SeedSummary(int cityCount, int subAreaCount, int userCount, int vehicleCount, int spotCount, int bookingCount) {
    }

    public record BootstrapSnapshot(
        List<City> cities,
        List<SubArea> subAreas,
        List<UserProfile> demoUsers,
        List<SearchResult> featuredSpots,
        SeedSummary seedSummary
    ) {
    }

    public record HostMetrics(
        int activeSpots,
        int totalBookings,
        BigDecimal monthlyRevenue,
        BigDecimal utilizationPercent,
        double averageRating,
        List<ParkingSpot> ownedSpots,
        List<BookingView> recentBookings
    ) {
    }

    public static final class BookingRecord {
        private final UUID id;
        private final UUID spotId;
        private final UUID driverId;
        private final UUID vehicleId;
        private final OffsetDateTime createdAt;
        private final OffsetDateTime startTime;
        private final OffsetDateTime endTime;
        private final BigDecimal lockedPrice;
        private final String qrToken;
        private final String pin;
        private final String idempotencyKey;
        private final String paymentReference;
        private final String note;
        private BookingStatus status;
        private OffsetDateTime actualCheckInAt;
        private OffsetDateTime actualCheckOutAt;

        public BookingRecord(
            UUID id,
            UUID spotId,
            UUID driverId,
            UUID vehicleId,
            OffsetDateTime createdAt,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            BigDecimal lockedPrice,
            String qrToken,
            String pin,
            String idempotencyKey,
            String paymentReference,
            String note,
            BookingStatus status,
            OffsetDateTime actualCheckInAt,
            OffsetDateTime actualCheckOutAt
        ) {
            this.id = id;
            this.spotId = spotId;
            this.driverId = driverId;
            this.vehicleId = vehicleId;
            this.createdAt = createdAt;
            this.startTime = startTime;
            this.endTime = endTime;
            this.lockedPrice = lockedPrice;
            this.qrToken = qrToken;
            this.pin = pin;
            this.idempotencyKey = idempotencyKey;
            this.paymentReference = paymentReference;
            this.note = note;
            this.status = status;
            this.actualCheckInAt = actualCheckInAt;
            this.actualCheckOutAt = actualCheckOutAt;
        }

        public UUID id() {
            return id;
        }

        public UUID spotId() {
            return spotId;
        }

        public UUID driverId() {
            return driverId;
        }

        public UUID vehicleId() {
            return vehicleId;
        }

        public OffsetDateTime createdAt() {
            return createdAt;
        }

        public OffsetDateTime startTime() {
            return startTime;
        }

        public OffsetDateTime endTime() {
            return endTime;
        }

        public BigDecimal lockedPrice() {
            return lockedPrice;
        }

        public String qrToken() {
            return qrToken;
        }

        public String pin() {
            return pin;
        }

        public String idempotencyKey() {
            return idempotencyKey;
        }

        public String paymentReference() {
            return paymentReference;
        }

        public String note() {
            return note;
        }

        public BookingStatus status() {
            return status;
        }

        public OffsetDateTime actualCheckInAt() {
            return actualCheckInAt;
        }

        public OffsetDateTime actualCheckOutAt() {
            return actualCheckOutAt;
        }

        public void updateStatus(BookingStatus status) {
            this.status = status;
        }

        public void markCheckIn(OffsetDateTime checkedInAt) {
            this.actualCheckInAt = checkedInAt;
            this.status = BookingStatus.ACTIVE;
        }

        public void markCheckOut(OffsetDateTime checkedOutAt) {
            this.actualCheckOutAt = checkedOutAt;
            this.status = BookingStatus.COMPLETED;
        }

        public void markActualTimes(OffsetDateTime checkedInAt, OffsetDateTime checkedOutAt) {
            this.actualCheckInAt = checkedInAt;
            this.actualCheckOutAt = checkedOutAt;
        }
    }
}
