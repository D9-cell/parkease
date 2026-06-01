package in.parkease.backend.seed;

import in.parkease.backend.marketplace.MarketplaceModels.AvailabilityWindow;
import in.parkease.backend.marketplace.MarketplaceModels.BookingRecord;
import in.parkease.backend.marketplace.MarketplaceModels.City;
import in.parkease.backend.marketplace.MarketplaceModels.ParkingSpot;
import in.parkease.backend.marketplace.MarketplaceModels.SeedSummary;
import in.parkease.backend.marketplace.MarketplaceModels.SubArea;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceModels.Vehicle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class SeedCatalog {

    private final Map<UUID, City> cities = new LinkedHashMap<>();
    private final Map<UUID, SubArea> subAreas = new LinkedHashMap<>();
    private final Map<UUID, UserProfile> users = new LinkedHashMap<>();
    private final Map<UUID, Vehicle> vehicles = new LinkedHashMap<>();
    private final Map<UUID, ParkingSpot> spots = new LinkedHashMap<>();
    private final Map<UUID, List<AvailabilityWindow>> spotAvailability = new HashMap<>();
    private final Map<UUID, List<UUID>> vehiclesByOwner = new HashMap<>();
    private final Map<UUID, List<UUID>> spotsByOwner = new HashMap<>();
    private final Map<String, UUID> userByPhone = new HashMap<>();
    private final List<UUID> featuredSpotIds = new ArrayList<>();
    private final Map<UUID, BookingRecord> bookings = new ConcurrentHashMap<>();

    public SeedCatalog() {
        new SeedDataFactory().populate(this);
    }

    void registerCity(City city) {
        cities.put(city.id(), city);
    }

    void registerSubArea(SubArea subArea) {
        subAreas.put(subArea.id(), subArea);
    }

    void registerUser(UserProfile user) {
        users.put(user.id(), user);
        userByPhone.put(normalizePhone(user.phone()), user.id());
    }

    void registerVehicle(Vehicle vehicle) {
        vehicles.put(vehicle.id(), vehicle);
        vehiclesByOwner.computeIfAbsent(vehicle.ownerId(), ignored -> new ArrayList<>()).add(vehicle.id());
    }

    void registerSpot(ParkingSpot spot) {
        spots.put(spot.id(), spot);
        spotsByOwner.computeIfAbsent(spot.ownerId(), ignored -> new ArrayList<>()).add(spot.id());
    }

    void registerAvailability(UUID spotId, List<AvailabilityWindow> windows) {
        spotAvailability.put(spotId, List.copyOf(windows));
    }

    void registerFeaturedSpot(UUID spotId) {
        if (!featuredSpotIds.contains(spotId)) {
            featuredSpotIds.add(spotId);
        }
    }

    public void registerBooking(BookingRecord booking) {
        bookings.put(booking.id(), booking);
    }

    public List<City> cities() {
        return List.copyOf(cities.values());
    }

    public List<SubArea> subAreas() {
        return List.copyOf(subAreas.values());
    }

    public List<UserProfile> users() {
        return List.copyOf(users.values());
    }

    public List<Vehicle> vehicles() {
        return List.copyOf(vehicles.values());
    }

    public List<ParkingSpot> spots() {
        return List.copyOf(spots.values());
    }

    public List<BookingRecord> bookings() {
        return bookings.values().stream()
            .sorted(Comparator.comparing(BookingRecord::createdAt).reversed())
            .toList();
    }

    public Optional<City> findCity(UUID cityId) {
        return Optional.ofNullable(cities.get(cityId));
    }

    public Optional<SubArea> findSubArea(UUID subAreaId) {
        return Optional.ofNullable(subAreas.get(subAreaId));
    }

    public Optional<UserProfile> findUser(UUID userId) {
        return Optional.ofNullable(users.get(userId));
    }

    public Optional<UserProfile> findUserByPhone(String phone) {
        UUID userId = userByPhone.get(normalizePhone(phone));
        return userId == null ? Optional.empty() : findUser(userId);
    }

    public Optional<Vehicle> findVehicle(UUID vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId));
    }

    public Optional<ParkingSpot> findSpot(UUID spotId) {
        return Optional.ofNullable(spots.get(spotId));
    }

    public Optional<BookingRecord> findBooking(UUID bookingId) {
        return Optional.ofNullable(bookings.get(bookingId));
    }

    public List<Vehicle> vehiclesByOwner(UUID ownerId) {
        return vehiclesByOwner.getOrDefault(ownerId, List.of())
            .stream()
            .map(vehicles::get)
            .toList();
    }

    public List<ParkingSpot> spotsByOwner(UUID ownerId) {
        return spotsByOwner.getOrDefault(ownerId, List.of())
            .stream()
            .map(spots::get)
            .toList();
    }

    public List<AvailabilityWindow> availabilityForSpot(UUID spotId) {
        return spotAvailability.getOrDefault(spotId, List.of());
    }

    public List<BookingRecord> bookingsForSpot(UUID spotId) {
        return bookings.values().stream()
            .filter(booking -> booking.spotId().equals(spotId))
            .sorted(Comparator.comparing(BookingRecord::startTime))
            .toList();
    }

    public List<BookingRecord> bookingsForDriver(UUID driverId) {
        return bookings.values().stream()
            .filter(booking -> booking.driverId().equals(driverId))
            .sorted(Comparator.comparing(BookingRecord::startTime).reversed())
            .toList();
    }

    public List<ParkingSpot> featuredSpots() {
        return featuredSpotIds.stream()
            .map(spots::get)
            .toList();
    }

    public SeedSummary seedSummary() {
        return new SeedSummary(cities.size(), subAreas.size(), users.size(), vehicles.size(), spots.size(), bookings.size());
    }

    private String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("[^0-9]", "");
    }
}
