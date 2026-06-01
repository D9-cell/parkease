package in.parkease.backend;

import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceModels.ParkingSpot;
import in.parkease.backend.marketplace.MarketplaceModels.Role;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceModels.Vehicle;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class MarketplaceServiceTests {

    @Autowired
    private SeedCatalog seedCatalog;

    @Autowired
    private MarketplaceService marketplaceService;

    @Test
    void seedsLargeMarketplaceDataset() {
        Assertions.assertTrue(seedCatalog.seedSummary().userCount() >= 90);
        Assertions.assertTrue(seedCatalog.seedSummary().spotCount() >= 250);
        Assertions.assertTrue(seedCatalog.seedSummary().bookingCount() >= 600);
    }

    @Test
    void preventsConflictingBookingsForSameSlot() {
        UserProfile firstDriver = seedCatalog.users().stream()
            .filter(user -> user.roles().contains(Role.DRIVER))
            .findFirst()
            .orElseThrow();

        UserProfile secondDriver = seedCatalog.users().stream()
            .filter(user -> user.roles().contains(Role.DRIVER) && !user.id().equals(firstDriver.id()))
            .findFirst()
            .orElseThrow();

        Vehicle firstVehicle = seedCatalog.vehiclesByOwner(firstDriver.id()).get(0);
        Vehicle secondVehicle = seedCatalog.vehiclesByOwner(secondDriver.id()).stream()
            .filter(vehicle -> vehicle.type() == firstVehicle.type())
            .findFirst()
            .orElse(seedCatalog.vehiclesByOwner(secondDriver.id()).get(0));

        OffsetDateTime startTime = OffsetDateTime.now(java.time.ZoneId.of("Asia/Kolkata")).plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        OffsetDateTime endTime = startTime.plusHours(3);
        ParkingSpot spot = findAvailableSpot(firstVehicle, startTime, endTime, firstDriver, secondDriver);

        BookingView booking = marketplaceService.createBooking(firstDriver, new MarketplaceService.CreateBookingCommand(
            spot.id(),
            firstVehicle.id(),
            startTime,
            endTime,
            "test-1",
            "integration test"
        ));
        Assertions.assertNotNull(booking);

        Assertions.assertThrows(ResponseStatusException.class, () -> marketplaceService.createBooking(secondDriver, new MarketplaceService.CreateBookingCommand(
            spot.id(),
            secondVehicle.id(),
            startTime,
            endTime,
            "test-2",
            "integration test conflict"
        )));
    }

    @Test
    void normalizesIncomingBookingTimesToApplicationZone() {
        UserProfile driver = seedCatalog.users().stream()
            .filter(user -> user.roles().contains(Role.DRIVER))
            .findFirst()
            .orElseThrow();

        Vehicle vehicle = seedCatalog.vehiclesByOwner(driver.id()).get(0);

        OffsetDateTime indiaStartTime = OffsetDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        OffsetDateTime indiaEndTime = indiaStartTime.plusHours(3);
        ParkingSpot spot = findAvailableSpot(vehicle, indiaStartTime, indiaEndTime, driver);
        OffsetDateTime utcStartTime = indiaStartTime.atZoneSameInstant(ZoneOffset.UTC).toOffsetDateTime();
        OffsetDateTime utcEndTime = indiaEndTime.atZoneSameInstant(ZoneOffset.UTC).toOffsetDateTime();

        BookingView booking = marketplaceService.createBooking(driver, new MarketplaceService.CreateBookingCommand(
            spot.id(),
            vehicle.id(),
            utcStartTime,
            utcEndTime,
            "test-utc-normalization",
            "integration test timezone normalization"
        ));

        Assertions.assertEquals(indiaStartTime.toInstant(), booking.startTime().toInstant());
        Assertions.assertEquals(indiaEndTime.toInstant(), booking.endTime().toInstant());
        Assertions.assertEquals(indiaStartTime.getOffset(), booking.startTime().getOffset());
        Assertions.assertEquals(indiaEndTime.getOffset(), booking.endTime().getOffset());
    }

    private ParkingSpot findAvailableSpot(Vehicle vehicle, OffsetDateTime startTime, OffsetDateTime endTime, UserProfile... excludedOwners) {
        java.util.Set<java.util.UUID> excludedOwnerIds = java.util.Arrays.stream(excludedOwners)
            .map(UserProfile::id)
            .collect(java.util.stream.Collectors.toSet());

        java.util.UUID spotId = marketplaceService.search(new MarketplaceService.SearchQuery(
                null,
                null,
                null,
                null,
                null,
                vehicle.type(),
                startTime,
                endTime,
                null,
                java.util.Set.of(),
                20
            )).stream()
            .map(result -> seedCatalog.findSpot(result.spotId()).orElse(null))
            .filter(java.util.Objects::nonNull)
            .filter(candidate -> !excludedOwnerIds.contains(candidate.ownerId()))
            .map(ParkingSpot::id)
            .findFirst()
            .orElseThrow();

        return seedCatalog.findSpot(spotId).orElseThrow();
    }
}