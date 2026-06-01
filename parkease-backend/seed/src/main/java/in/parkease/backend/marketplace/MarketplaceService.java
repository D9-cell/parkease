package in.parkease.backend.marketplace;

import in.parkease.backend.marketplace.MarketplaceModels.Amenity;
import in.parkease.backend.marketplace.MarketplaceModels.BlockedSlot;
import in.parkease.backend.marketplace.MarketplaceModels.BookingRecord;
import in.parkease.backend.marketplace.MarketplaceModels.BookingStatus;
import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceModels.BootstrapSnapshot;
import in.parkease.backend.marketplace.MarketplaceModels.City;
import in.parkease.backend.marketplace.MarketplaceModels.HostMetrics;
import in.parkease.backend.marketplace.MarketplaceModels.ParkingSpot;
import in.parkease.backend.marketplace.MarketplaceModels.Role;
import in.parkease.backend.marketplace.MarketplaceModels.SearchResult;
import in.parkease.backend.marketplace.MarketplaceModels.SpotAvailability;
import in.parkease.backend.marketplace.MarketplaceModels.SpotDetails;
import in.parkease.backend.marketplace.MarketplaceModels.SubArea;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceModels.Vehicle;
import in.parkease.backend.marketplace.MarketplaceModels.VehicleType;
import in.parkease.backend.seed.SeedCatalog;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketplaceService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");

    private final SeedCatalog seedCatalog;
    private final Map<String, UUID> idempotencyKeys = new ConcurrentHashMap<>();

    public MarketplaceService(SeedCatalog seedCatalog) {
        this.seedCatalog = seedCatalog;
    }

    public BootstrapSnapshot bootstrapSnapshot() {
        List<SearchResult> featured = seedCatalog.featuredSpots().stream()
            .map(spot -> toSearchResult(spot, defaultStart(), defaultEnd(), cityFor(spot.cityId()).latitude(), cityFor(spot.cityId()).longitude()))
            .toList();
        List<UserProfile> demoUsers = seedCatalog.users().stream()
            .sorted(Comparator.comparing((UserProfile user) -> user.roles().contains(Role.ADMIN)).reversed()
                .thenComparing(UserProfile::verified).reversed()
                .thenComparing(UserProfile::rating).reversed())
            .limit(18)
            .toList();
        return new BootstrapSnapshot(seedCatalog.cities(), seedCatalog.subAreas(), demoUsers, featured, seedCatalog.seedSummary());
    }

    public List<SearchResult> search(SearchQuery query) {
        OffsetDateTime startTime = normalizeStart(query.startTime());
        OffsetDateTime endTime = normalizeEnd(startTime, query.endTime());
        VehicleType vehicleType = query.vehicleType() == null ? VehicleType.FOUR_WHEELER : query.vehicleType();
        Set<Amenity> amenities = query.amenities() == null ? Set.of() : query.amenities();
        double anchorLat = resolveAnchorLatitude(query);
        double anchorLng = resolveAnchorLongitude(query);
        int limit = query.limit() == null || query.limit() < 1 ? 60 : Math.min(query.limit(), 120);
        String normalizedQuery = query.query() == null ? "" : query.query().trim().toLowerCase();

        return seedCatalog.spots().stream()
            .filter(ParkingSpot::active)
            .filter(spot -> query.cityId() == null || spot.cityId().equals(query.cityId()))
            .filter(spot -> query.subAreaId() == null || spot.subAreaId().equals(query.subAreaId()))
            .filter(spot -> spot.supportedVehicles().contains(vehicleType))
            .filter(spot -> query.maxPricePerHour() == null || spot.pricePerHour().compareTo(query.maxPricePerHour()) <= 0)
            .filter(spot -> amenities.isEmpty() || spot.amenities().containsAll(amenities))
            .filter(spot -> normalizedQuery.isBlank() || matchesQuery(spot, normalizedQuery))
            .map(spot -> toSearchResult(spot, startTime, endTime, anchorLat, anchorLng))
            .filter(SearchResult::available)
            .sorted(Comparator.comparingDouble(SearchResult::distanceKm)
                .thenComparing(SearchResult::rating, Comparator.reverseOrder())
                .thenComparing(SearchResult::pricePerHour))
            .limit(limit)
            .toList();
    }

    public SpotDetails spotDetails(UUID spotId) {
        ParkingSpot spot = spot(spotId);
        UserProfile host = user(spot.ownerId());
        City city = cityFor(spot.cityId());
        SubArea subArea = subArea(spot.subAreaId());
        List<BlockedSlot> blockedSlots = seedCatalog.bookingsForSpot(spotId).stream()
            .filter(booking -> booking.endTime().isAfter(now().minusDays(1)))
            .filter(booking -> booking.status() != BookingStatus.CANCELLED && booking.status() != BookingStatus.TIMED_OUT)
            .limit(10)
            .map(booking -> new BlockedSlot(booking.startTime(), booking.endTime(), booking.status()))
            .toList();
        List<String> highlights = List.of(
            spot.accessType() + " access",
            spot.verified() ? "Verified host" : "New host",
            spot.instantBook() ? "Instant booking enabled" : "Manual confirmation by host",
            spot.amenities().contains(Amenity.COVERED) ? "All-weather parking" : "Open-air parking"
        );
        return new SpotDetails(spot, city, subArea, host, seedCatalog.availabilityForSpot(spotId), blockedSlots, highlights);
    }

    public SpotAvailability spotAvailability(UUID spotId, OffsetDateTime requestedStart, OffsetDateTime requestedEnd) {
        ParkingSpot spot = spot(spotId);
        OffsetDateTime startTime = normalizeStart(requestedStart);
        OffsetDateTime endTime = normalizeEnd(startTime, requestedEnd);
        List<BlockedSlot> blockedSlots = seedCatalog.bookingsForSpot(spot.id()).stream()
            .filter(booking -> booking.status() != BookingStatus.CANCELLED && booking.status() != BookingStatus.TIMED_OUT)
            .filter(booking -> overlaps(booking.startTime(), booking.endTime(), startTime.minusDays(1), endTime.plusDays(7)))
            .map(booking -> new BlockedSlot(booking.startTime(), booking.endTime(), booking.status()))
            .toList();
        return new SpotAvailability(
            spotId,
            startTime,
            endTime,
            isSpotAvailable(spot, startTime, endTime),
            seedCatalog.availabilityForSpot(spotId),
            blockedSlots
        );
    }

    public synchronized BookingView createBooking(UserProfile driver, CreateBookingCommand command) {
        if (command.idempotencyKey() != null && !command.idempotencyKey().isBlank()) {
            UUID existingId = idempotencyKeys.get(command.idempotencyKey());
            if (existingId != null) {
                return seedCatalog.findBooking(existingId)
                    .map(this::toBookingView)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Existing booking response is unavailable"));
            }
        }

        OffsetDateTime startTime = normalizeStart(command.startTime());
        OffsetDateTime endTime = normalizeEnd(startTime, command.endTime());
        if (!endTime.isAfter(startTime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking end time must be after the start time");
        }
        if (startTime.isBefore(now().minusMinutes(15))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking start time must be in the future");
        }

        ParkingSpot spot = spot(command.spotId());
        Vehicle vehicle = vehicle(command.vehicleId());
        if (!vehicle.ownerId().equals(driver.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vehicle does not belong to the signed-in user");
        }
        if (!spot.active()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This parking spot is not accepting bookings");
        }
        if (!spot.supportedVehicles().contains(vehicle.type())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Selected vehicle type is not supported for this spot");
        }
        if (!isSpotAvailable(spot, startTime, endTime)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This slot is no longer available for the requested time window");
        }

        BigDecimal lockedPrice = spot.pricePerHour().multiply(BigDecimal.valueOf(hoursBetween(startTime, endTime))).setScale(2, RoundingMode.HALF_UP);
        UUID bookingId = UUID.randomUUID();
        String qrToken = Base64.getUrlEncoder().withoutPadding().encodeToString(("qr:" + bookingId + ":" + spot.id()).getBytes(StandardCharsets.UTF_8));
        String pin = String.format("%04d", 1000 + Math.abs(bookingId.hashCode() % 9000));
        String paymentReference = "mock_pay_" + bookingId.toString().substring(0, 8);
        String idempotencyKey = command.idempotencyKey() == null || command.idempotencyKey().isBlank() ? bookingId.toString() : command.idempotencyKey();
        BookingRecord booking = new BookingRecord(
            bookingId,
            spot.id(),
            driver.id(),
            vehicle.id(),
            now(),
            startTime,
            endTime,
            lockedPrice,
            qrToken,
            pin,
            idempotencyKey,
            paymentReference,
            command.note(),
            BookingStatus.CONFIRMED,
            null,
            null
        );
        seedCatalog.registerBooking(booking);
        idempotencyKeys.put(idempotencyKey, bookingId);
        return toBookingView(booking);
    }

    public List<BookingView> myBookings(UserProfile driver) {
        return seedCatalog.bookingsForDriver(driver.id()).stream()
            .map(this::toBookingView)
            .toList();
    }

    public List<BookingView> myBookingsForAllUsers() {
        return seedCatalog.bookings().stream()
            .map(this::toBookingView)
            .toList();
    }

    public List<BookingView> hostBookings(UserProfile host) {
        Set<UUID> ownedSpotIds = seedCatalog.spotsByOwner(host.id()).stream().map(ParkingSpot::id).collect(java.util.stream.Collectors.toSet());
        return seedCatalog.bookings().stream()
            .filter(booking -> ownedSpotIds.contains(booking.spotId()))
            .map(this::toBookingView)
            .toList();
    }

    public List<ParkingSpot> hostSpots(UserProfile host) {
        return seedCatalog.spotsByOwner(host.id()).stream()
            .sorted(Comparator.comparing(ParkingSpot::rating).reversed())
            .toList();
    }

    public synchronized BookingView cancelBooking(UserProfile actor, UUID bookingId) {
        BookingRecord booking = bookingRecord(bookingId);
        ParkingSpot spot = spot(booking.spotId());
        boolean actorOwnsBooking = booking.driverId().equals(actor.id());
        boolean actorOwnsSpot = spot.ownerId().equals(actor.id());
        if (!actorOwnsBooking && !actorOwnsSpot) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot cancel this booking");
        }
        if (!(booking.status() == BookingStatus.CONFIRMED || booking.status() == BookingStatus.PENDING_PAYMENT || booking.status() == BookingStatus.INITIATED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only upcoming bookings can be cancelled");
        }
        booking.updateStatus(BookingStatus.CANCELLED);
        return toBookingView(booking);
    }

    public synchronized BookingView checkIn(UserProfile actor, UUID bookingId) {
        BookingRecord booking = bookingRecord(bookingId);
        ParkingSpot spot = spot(booking.spotId());
        if (!booking.driverId().equals(actor.id()) && !spot.ownerId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot check in for this booking");
        }
        if (booking.status() != BookingStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only confirmed bookings can be checked in");
        }
        booking.markCheckIn(now());
        return toBookingView(booking);
    }

    public synchronized BookingView checkOut(UserProfile actor, UUID bookingId) {
        BookingRecord booking = bookingRecord(bookingId);
        ParkingSpot spot = spot(booking.spotId());
        if (!booking.driverId().equals(actor.id()) && !spot.ownerId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot check out this booking");
        }
        if (booking.status() != BookingStatus.ACTIVE && booking.status() != BookingStatus.OVERSTAY) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active bookings can be checked out");
        }
        booking.markCheckOut(now());
        return toBookingView(booking);
    }

    public HostMetrics hostMetrics(UserProfile host) {
        List<ParkingSpot> ownedSpots = hostSpots(host);
        Set<UUID> ownedSpotIds = ownedSpots.stream().map(ParkingSpot::id).collect(java.util.stream.Collectors.toSet());
        List<BookingRecord> relevantBookings = seedCatalog.bookings().stream()
            .filter(booking -> ownedSpotIds.contains(booking.spotId()))
            .toList();
        BigDecimal monthlyRevenue = relevantBookings.stream()
            .filter(booking -> booking.status() == BookingStatus.COMPLETED || booking.status() == BookingStatus.ACTIVE)
            .filter(booking -> booking.startTime().getMonth() == LocalDate.now(APP_ZONE).getMonth() && booking.startTime().getYear() == LocalDate.now(APP_ZONE).getYear())
            .map(BookingRecord::lockedPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
        double totalBookedHours = relevantBookings.stream()
            .filter(booking -> booking.status() != BookingStatus.CANCELLED && booking.status() != BookingStatus.TIMED_OUT)
            .mapToDouble(booking -> hoursBetween(booking.startTime(), booking.endTime()))
            .sum();
        double availableHours = Math.max(ownedSpots.size() * 30.0 * 14.0, 1.0);
        BigDecimal utilization = BigDecimal.valueOf((totalBookedHours / availableHours) * 100.0).setScale(1, RoundingMode.HALF_UP);
        double averageRating = ownedSpots.stream().mapToDouble(ParkingSpot::rating).average().orElse(0.0);
        return new HostMetrics(
            (int) ownedSpots.stream().filter(ParkingSpot::active).count(),
            relevantBookings.size(),
            monthlyRevenue,
            utilization,
            BigDecimal.valueOf(averageRating).setScale(1, RoundingMode.HALF_UP).doubleValue(),
            ownedSpots,
            relevantBookings.stream().limit(8).map(this::toBookingView).toList()
        );
    }

    private SearchResult toSearchResult(ParkingSpot spot, OffsetDateTime startTime, OffsetDateTime endTime, double anchorLat, double anchorLng) {
        City city = cityFor(spot.cityId());
        SubArea subArea = subArea(spot.subAreaId());
        UserProfile host = user(spot.ownerId());
        double distanceKm = haversine(anchorLat, anchorLng, spot.latitude(), spot.longitude());
        BigDecimal estimatedTotal = spot.pricePerHour().multiply(BigDecimal.valueOf(hoursBetween(startTime, endTime))).setScale(2, RoundingMode.HALF_UP);
        return new SearchResult(
            spot.id(),
            spot.title(),
            spot.address(),
            city.name(),
            subArea.name(),
            spot.pricePerHour(),
            estimatedTotal,
            BigDecimal.valueOf(distanceKm).setScale(2, RoundingMode.HALF_UP).doubleValue(),
            spot.rating(),
            spot.reviewCount(),
            spot.amenities(),
            spot.supportedVehicles(),
            isSpotAvailable(spot, startTime, endTime),
            spot.verified(),
            spot.instantBook(),
            spot.latitude(),
            spot.longitude(),
            spot.accessType(),
            host.fullName()
        );
    }

    private BookingView toBookingView(BookingRecord booking) {
        ParkingSpot spot = spot(booking.spotId());
        City city = cityFor(spot.cityId());
        SubArea subArea = subArea(spot.subAreaId());
        UserProfile host = user(spot.ownerId());
        UserProfile driver = user(booking.driverId());
        Vehicle vehicle = vehicle(booking.vehicleId());
        OffsetDateTime currentTime = now();
        return new BookingView(
            booking.id(),
            spot.id(),
            spot.title(),
            city.name(),
            subArea.name(),
            host.fullName(),
            driver.fullName(),
            vehicle.registrationNumber(),
            vehicle.type(),
            booking.status(),
            booking.startTime(),
            booking.endTime(),
            booking.lockedPrice(),
            booking.qrToken(),
            booking.pin(),
            booking.paymentReference(),
            booking.note(),
            booking.status() == BookingStatus.CONFIRMED || booking.status() == BookingStatus.PENDING_PAYMENT || booking.status() == BookingStatus.INITIATED,
            booking.status() == BookingStatus.CONFIRMED
                && currentTime.isAfter(booking.startTime().minusMinutes(30))
                && currentTime.isBefore(booking.endTime().plusMinutes(30)),
            booking.status() == BookingStatus.ACTIVE || booking.status() == BookingStatus.OVERSTAY
        );
    }

    private boolean matchesQuery(ParkingSpot spot, String normalizedQuery) {
        SubArea subArea = subArea(spot.subAreaId());
        City city = cityFor(spot.cityId());
        String searchSurface = String.join(" ", spot.title(), spot.description(), spot.address(), subArea.name(), city.name()).toLowerCase();
        return searchSurface.contains(normalizedQuery);
    }

    private boolean isSpotAvailable(ParkingSpot spot, OffsetDateTime startTime, OffsetDateTime endTime) {
        if (!fitsAvailability(seedCatalog.availabilityForSpot(spot.id()), startTime, endTime)) {
            return false;
        }
        return seedCatalog.bookingsForSpot(spot.id()).stream()
            .filter(existing -> existing.status() != BookingStatus.CANCELLED && existing.status() != BookingStatus.TIMED_OUT)
            .noneMatch(existing -> overlaps(existing.startTime(), existing.endTime(), startTime, endTime));
    }

    private boolean fitsAvailability(List<MarketplaceModels.AvailabilityWindow> windows, OffsetDateTime startTime, OffsetDateTime endTime) {
        if (!startTime.toLocalDate().equals(endTime.toLocalDate())) {
            return false;
        }
        return windows.stream()
            .filter(window -> window.dayOfWeek() == startTime.getDayOfWeek())
            .anyMatch(window -> !startTime.toLocalTime().isBefore(window.openTime()) && !endTime.toLocalTime().isAfter(window.closeTime()));
    }

    private boolean overlaps(OffsetDateTime leftStart, OffsetDateTime leftEnd, OffsetDateTime rightStart, OffsetDateTime rightEnd) {
        return leftStart.isBefore(rightEnd) && rightStart.isBefore(leftEnd);
    }

    private double resolveAnchorLatitude(SearchQuery query) {
        if (query.lat() != null) {
            return query.lat();
        }
        if (query.subAreaId() != null) {
            return subArea(query.subAreaId()).latitude();
        }
        if (query.cityId() != null) {
            return cityFor(query.cityId()).latitude();
        }
        return seedCatalog.cities().getFirst().latitude();
    }

    private double resolveAnchorLongitude(SearchQuery query) {
        if (query.lng() != null) {
            return query.lng();
        }
        if (query.subAreaId() != null) {
            return subArea(query.subAreaId()).longitude();
        }
        if (query.cityId() != null) {
            return cityFor(query.cityId()).longitude();
        }
        return seedCatalog.cities().getFirst().longitude();
    }

    private OffsetDateTime normalizeStart(OffsetDateTime value) {
        return value == null ? defaultStart() : toAppZone(value);
    }

    private OffsetDateTime normalizeEnd(OffsetDateTime startTime, OffsetDateTime value) {
        return value == null ? startTime.plusHours(3) : toAppZone(value);
    }

    private OffsetDateTime defaultStart() {
        return now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
    }

    private OffsetDateTime defaultEnd() {
        return defaultStart().plusHours(3);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(APP_ZONE);
    }

    private OffsetDateTime toAppZone(OffsetDateTime value) {
        return value.atZoneSameInstant(APP_ZONE).toOffsetDateTime();
    }

    private double hoursBetween(OffsetDateTime startTime, OffsetDateTime endTime) {
        long minutes = Duration.between(startTime, endTime).toMinutes();
        return Math.max(1.0, Math.ceil(minutes / 60.0));
    }

    private City cityFor(UUID cityId) {
        return seedCatalog.findCity(cityId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "City not found"));
    }

    private SubArea subArea(UUID subAreaId) {
        return seedCatalog.findSubArea(subAreaId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sub-area not found"));
    }

    private UserProfile user(UUID userId) {
        return seedCatalog.findUser(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Vehicle vehicle(UUID vehicleId) {
        return seedCatalog.findVehicle(vehicleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
    }

    private ParkingSpot spot(UUID spotId) {
        return seedCatalog.findSpot(spotId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parking spot not found"));
    }

    private BookingRecord bookingRecord(UUID bookingId) {
        return seedCatalog.findBooking(bookingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6_371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    public record SearchQuery(
        Double lat,
        Double lng,
        UUID cityId,
        UUID subAreaId,
        String query,
        VehicleType vehicleType,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        BigDecimal maxPricePerHour,
        Set<Amenity> amenities,
        Integer limit
    ) {
    }

    public record CreateBookingCommand(
        UUID spotId,
        UUID vehicleId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String idempotencyKey,
        String note
    ) {
    }
}
