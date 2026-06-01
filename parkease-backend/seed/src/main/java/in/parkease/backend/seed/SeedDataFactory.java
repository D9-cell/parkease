package in.parkease.backend.seed;

import in.parkease.backend.marketplace.MarketplaceModels.Amenity;
import in.parkease.backend.marketplace.MarketplaceModels.AvailabilityWindow;
import in.parkease.backend.marketplace.MarketplaceModels.BookingRecord;
import in.parkease.backend.marketplace.MarketplaceModels.BookingStatus;
import in.parkease.backend.marketplace.MarketplaceModels.City;
import in.parkease.backend.marketplace.MarketplaceModels.ParkingSpot;
import in.parkease.backend.marketplace.MarketplaceModels.Role;
import in.parkease.backend.marketplace.MarketplaceModels.SubArea;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceModels.Vehicle;
import in.parkease.backend.marketplace.MarketplaceModels.VehicleType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class SeedDataFactory {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Random RANDOM = new Random(20260514L);

    private record CityBlueprint(
        String name,
        String state,
        double latitude,
        double longitude,
        BigDecimal basePrice,
        String registrationPrefix,
        List<String> subAreas
    ) {
    }

    public void populate(SeedCatalog catalog) {
        List<CityBlueprint> cityBlueprints = cityBlueprints();
        Map<UUID, CityBlueprint> blueprintByCityId = new HashMap<>();
        Map<UUID, List<UUID>> subAreasByCity = new HashMap<>();

        for (CityBlueprint blueprint : cityBlueprints) {
            UUID cityId = namedUuid("city-" + blueprint.name());
            City city = new City(cityId, blueprint.name(), blueprint.state(), blueprint.latitude(), blueprint.longitude());
            catalog.registerCity(city);
            blueprintByCityId.put(cityId, blueprint);

            List<UUID> areaIds = new ArrayList<>();
            for (String areaName : blueprint.subAreas()) {
                UUID subAreaId = namedUuid("sub-area-" + blueprint.name() + "-" + areaName);
                SubArea subArea = new SubArea(
                    subAreaId,
                    cityId,
                    areaName,
                    roundCoordinate(blueprint.latitude() + jitter(0.035)),
                    roundCoordinate(blueprint.longitude() + jitter(0.035))
                );
                catalog.registerSubArea(subArea);
                areaIds.add(subAreaId);
            }
            subAreasByCity.put(cityId, areaIds);
        }

        List<UserProfile> hosts = new ArrayList<>();
        List<UserProfile> drivers = new ArrayList<>();
        String[] firstNames = {
            "Aarav", "Vivaan", "Aditya", "Arjun", "Reyansh", "Ishaan", "Rohan", "Kabir", "Aanya", "Diya",
            "Anika", "Meera", "Myra", "Anaya", "Kavya", "Neha", "Priya", "Sneha", "Rahul", "Nikhil",
            "Sanya", "Tanvi", "Ritika", "Harsh", "Yash", "Siddharth", "Manav", "Karan", "Pooja", "Shreya"
        };
        String[] lastNames = {
            "Sharma", "Patel", "Reddy", "Nair", "Iyer", "Singh", "Verma", "Gupta", "Jain", "Mehta",
            "Rao", "Kulkarni", "Joshi", "Chopra", "Agarwal", "Menon", "Pillai", "Das", "Bose", "Kapoor"
        };
        String[] avatarColors = {"sunrise", "coral", "mint", "ocean", "amber", "sage", "sand", "slate"};

        List<UUID> cityIds = catalog.cities().stream().map(City::id).toList();
        int totalUsers = 96;
        for (int index = 0; index < totalUsers; index++) {
            UUID cityId = cityIds.get(index % cityIds.size());
            Set<Role> roles = new LinkedHashSet<>();
            if (index < 30) {
                roles.add(Role.HOST);
            } else if (index < 72) {
                roles.add(Role.DRIVER);
            } else {
                roles.add(Role.HOST);
                roles.add(Role.DRIVER);
            }
            if (index == 0 || index == 75) {
                roles.add(Role.ADMIN);
            }

            String fullName = firstNames[index % firstNames.length] + " " + lastNames[(index * 3) % lastNames.length];
            String phone = String.valueOf(9000000000L + (long) index * 173L);
            UserProfile user = new UserProfile(
                namedUuid("user-" + index),
                fullName,
                phone,
                cityId,
                Set.copyOf(roles),
                roundRating(3.9 + RANDOM.nextDouble() * 1.0),
                RANDOM.nextDouble() > 0.18,
                money(500 + RANDOM.nextInt(19_500)),
                avatarColors[index % avatarColors.length]
            );
            catalog.registerUser(user);
            if (roles.contains(Role.HOST)) {
                hosts.add(user);
            }
            if (roles.contains(Role.DRIVER)) {
                drivers.add(user);
            }
        }

        for (int index = 0; index < drivers.size(); index++) {
            UserProfile driver = drivers.get(index);
            CityBlueprint blueprint = blueprintByCityId.get(driver.cityId());
            int vehicleCount = RANDOM.nextDouble() > 0.68 ? 2 : 1;
            for (int vehicleIndex = 0; vehicleIndex < vehicleCount; vehicleIndex++) {
                VehicleType type = randomVehicleType();
                Vehicle vehicle = new Vehicle(
                    namedUuid("vehicle-" + driver.id() + "-" + vehicleIndex),
                    driver.id(),
                    registrationNumber(blueprint.registrationPrefix(), index, vehicleIndex),
                    type,
                    modelForType(type),
                    List.of("White", "Silver", "Grey", "Blue", "Red", "Black").get((index + vehicleIndex) % 6)
                );
                catalog.registerVehicle(vehicle);
            }
        }

        List<ParkingSpot> generatedSpots = new ArrayList<>();
        for (int hostIndex = 0; hostIndex < hosts.size(); hostIndex++) {
            UserProfile host = hosts.get(hostIndex);
            CityBlueprint blueprint = blueprintByCityId.get(host.cityId());
            List<UUID> candidateSubAreas = subAreasByCity.get(host.cityId());
            int spotCount = 4 + RANDOM.nextInt(4);
            for (int spotIndex = 0; spotIndex < spotCount; spotIndex++) {
                UUID subAreaId = candidateSubAreas.get(RANDOM.nextInt(candidateSubAreas.size()));
                SubArea subArea = catalog.findSubArea(subAreaId).orElseThrow();
                String accessType = List.of("Driveway", "Basement", "Office Bay", "Gated Plot", "Residential Slot").get((hostIndex + spotIndex) % 5);
                Set<VehicleType> supportedVehicles = supportedVehicles(accessType);
                Set<Amenity> amenities = amenitiesForSpot(accessType);
                double lat = roundCoordinate(subArea.latitude() + jitter(0.008));
                double lng = roundCoordinate(subArea.longitude() + jitter(0.008));
                BigDecimal price = blueprint.basePrice().add(money(RANDOM.nextInt(30) - 8));
                ParkingSpot spot = new ParkingSpot(
                    namedUuid("spot-" + host.id() + "-" + spotIndex),
                    host.id(),
                    host.cityId(),
                    subAreaId,
                    titleForSpot(accessType, subArea.name(), amenities),
                    descriptionForSpot(accessType, subArea.name(), amenities),
                    streetAddress(subArea.name(), spotIndex + 10 + hostIndex),
                    lat,
                    lng,
                    Set.copyOf(supportedVehicles),
                    Set.copyOf(amenities),
                    price.max(BigDecimal.valueOf(25)),
                    roundRating(4.0 + RANDOM.nextDouble() * 0.9),
                    15 + RANDOM.nextInt(240),
                    RANDOM.nextDouble() > 0.06,
                    RANDOM.nextDouble() > 0.20,
                    RANDOM.nextDouble() > 0.12,
                    accessType
                );
                generatedSpots.add(spot);
                catalog.registerSpot(spot);
                catalog.registerAvailability(spot.id(), availabilityPattern(hostIndex + spotIndex));
            }
        }

        generatedSpots.stream()
            .filter(ParkingSpot::active)
            .sorted(Comparator.comparing(ParkingSpot::rating).reversed().thenComparing(ParkingSpot::reviewCount).reversed())
            .limit(18)
            .forEach(spot -> catalog.registerFeaturedSpot(spot.id()));

        List<ParkingSpot> activeSpots = generatedSpots.stream().filter(ParkingSpot::active).toList();
        int createdBookings = 0;
        for (UserProfile driver : drivers) {
            List<Vehicle> driverVehicles = catalog.vehiclesByOwner(driver.id());
            int bookingsForDriver = 5 + RANDOM.nextInt(5);
            for (int bookingIndex = 0; bookingIndex < bookingsForDriver; bookingIndex++) {
                BookingRecord booking = buildRandomBooking(catalog, driver, driverVehicles, activeSpots, createdBookings);
                if (booking != null) {
                    catalog.registerBooking(booking);
                    createdBookings++;
                }
            }
        }

        while (createdBookings < 640) {
            UserProfile driver = drivers.get(RANDOM.nextInt(drivers.size()));
            BookingRecord booking = buildRandomBooking(catalog, driver, catalog.vehiclesByOwner(driver.id()), activeSpots, createdBookings);
            if (booking != null) {
                catalog.registerBooking(booking);
                createdBookings++;
            }
        }
    }

    private BookingRecord buildRandomBooking(
        SeedCatalog catalog,
        UserProfile driver,
        List<Vehicle> driverVehicles,
        List<ParkingSpot> activeSpots,
        int sequence
    ) {
        if (driverVehicles.isEmpty()) {
            return null;
        }

        for (int attempt = 0; attempt < 24; attempt++) {
            Vehicle vehicle = driverVehicles.get(RANDOM.nextInt(driverVehicles.size()));
            ParkingSpot spot = activeSpots.get(RANDOM.nextInt(activeSpots.size()));
            if (spot.ownerId().equals(driver.id()) || !spot.supportedVehicles().contains(vehicle.type())) {
                continue;
            }

            OffsetDateTime startTime = randomStartTime();
            OffsetDateTime endTime = startTime.plusHours(1 + RANDOM.nextInt(5));
            if (!fitsAvailability(catalog.availabilityForSpot(spot.id()), startTime, endTime)) {
                continue;
            }

            BookingStatus status = inferStatus(startTime, endTime);
            if (blocksSlot(status) && hasConflict(catalog.bookingsForSpot(spot.id()), startTime, endTime)) {
                continue;
            }

            BigDecimal lockedPrice = spot.pricePerHour().multiply(BigDecimal.valueOf(hoursBetween(startTime, endTime))).setScale(2, RoundingMode.HALF_UP);
            OffsetDateTime createdAt = startTime.minusHours(12 + RANDOM.nextInt(72));
            String qrToken = "qr_" + shortId(namedUuid("qr-" + sequence));
            String pin = String.format("%04d", 1000 + RANDOM.nextInt(9000));
            String paymentReference = "mock_pay_" + shortId(namedUuid("pay-" + sequence));
            OffsetDateTime actualCheckInAt = null;
            OffsetDateTime actualCheckOutAt = null;
            if (status == BookingStatus.ACTIVE || status == BookingStatus.COMPLETED || status == BookingStatus.OVERSTAY) {
                actualCheckInAt = startTime.plusMinutes(RANDOM.nextInt(20));
            }
            if (status == BookingStatus.COMPLETED) {
                actualCheckOutAt = endTime.minusMinutes(RANDOM.nextInt(10));
            }
            return new BookingRecord(
                namedUuid("booking-" + sequence),
                spot.id(),
                driver.id(),
                vehicle.id(),
                createdAt,
                startTime,
                endTime,
                lockedPrice,
                qrToken,
                pin,
                "seed-" + sequence,
                paymentReference,
                "Seeded booking",
                status,
                actualCheckInAt,
                actualCheckOutAt
            );
        }
        return null;
    }

    private List<CityBlueprint> cityBlueprints() {
        return List.of(
            new CityBlueprint("Bengaluru", "Karnataka", 12.9716, 77.5946, money(55), "KA01", List.of(
                "Indiranagar", "Koramangala 4th Block", "HSR Layout", "Whitefield", "Jayanagar", "MG Road",
                "Hebbal", "Malleshwaram", "Electronic City", "Bellandur", "Yelahanka", "Rajajinagar"
            )),
            new CityBlueprint("Pune", "Maharashtra", 18.5204, 73.8567, money(45), "MH12", List.of(
                "Kothrud", "Baner", "Hinjawadi", "Viman Nagar", "Koregaon Park", "Wakad",
                "Shivaji Nagar", "Kharadi", "Hadapsar", "Aundh", "Camp", "Pimpri"
            )),
            new CityBlueprint("Mumbai", "Maharashtra", 19.0760, 72.8777, money(70), "MH01", List.of(
                "Andheri West", "Bandra West", "Powai", "Lower Parel", "Dadar", "BKC",
                "Goregaon", "Chembur", "Thane West", "Navi Mumbai", "Juhu", "Kurla"
            )),
            new CityBlueprint("Delhi NCR", "Delhi", 28.6139, 77.2090, money(60), "DL01", List.of(
                "Cyber City", "Connaught Place", "Saket", "Dwarka", "Noida Sector 62", "Greater Kailash",
                "Rohini", "Karol Bagh", "Gurugram Sector 29", "Vasant Kunj", "Indirapuram", "Nehru Place"
            )),
            new CityBlueprint("Hyderabad", "Telangana", 17.3850, 78.4867, money(50), "TS09", List.of(
                "Hitech City", "Gachibowli", "Jubilee Hills", "Banjara Hills", "Madhapur", "Secunderabad",
                "Kondapur", "Begumpet", "Kukatpally", "Financial District", "Charminar", "Miyapur"
            )),
            new CityBlueprint("Chennai", "Tamil Nadu", 13.0827, 80.2707, money(48), "TN07", List.of(
                "Anna Nagar", "OMR", "T Nagar", "Adyar", "Velachery", "Guindy",
                "Nungambakkam", "Porur", "Alwarpet", "Tambaram", "Royapettah", "Mylapore"
            ))
        );
    }

    private Set<VehicleType> supportedVehicles(String accessType) {
        EnumSet<VehicleType> types = EnumSet.of(VehicleType.FOUR_WHEELER);
        if (RANDOM.nextDouble() > 0.30) {
            types.add(VehicleType.SUV);
        }
        if (!"Basement".equals(accessType) || RANDOM.nextDouble() > 0.55) {
            types.add(VehicleType.TWO_WHEELER);
        }
        if ("Gated Plot".equals(accessType) || RANDOM.nextDouble() > 0.90) {
            types.add(VehicleType.COMMERCIAL);
        }
        return types;
    }

    private Set<Amenity> amenitiesForSpot(String accessType) {
        EnumSet<Amenity> amenities = EnumSet.of(Amenity.CCTV, Amenity.GATED);
        if (!"Gated Plot".equals(accessType)) {
            amenities.add(Amenity.COVERED);
        }
        if (RANDOM.nextDouble() > 0.50) {
            amenities.add(Amenity.EV_CHARGING);
        }
        if (RANDOM.nextDouble() > 0.35) {
            amenities.add(Amenity.SECURITY_GUARD);
        }
        if (RANDOM.nextDouble() > 0.40) {
            amenities.add(Amenity.FAST_EXIT);
        }
        if (RANDOM.nextDouble() > 0.45) {
            amenities.add(Amenity.WASHROOM);
        }
        if (RANDOM.nextDouble() > 0.55) {
            amenities.add(Amenity.SHADE);
        }
        return amenities;
    }

    private String titleForSpot(String accessType, String subAreaName, Set<Amenity> amenities) {
        if (amenities.contains(Amenity.EV_CHARGING)) {
            return "EV-ready " + accessType.toLowerCase() + " near " + subAreaName;
        }
        if (amenities.contains(Amenity.COVERED)) {
            return "Covered " + accessType.toLowerCase() + " in " + subAreaName;
        }
        return "Secure " + accessType.toLowerCase() + " at " + subAreaName;
    }

    private String descriptionForSpot(String accessType, String subAreaName, Set<Amenity> amenities) {
        List<String> phrases = new ArrayList<>();
        phrases.add("Fast access to the main road around " + subAreaName);
        if (amenities.contains(Amenity.CCTV)) {
            phrases.add("24x7 camera coverage");
        }
        if (amenities.contains(Amenity.SECURITY_GUARD)) {
            phrases.add("attended by on-site security");
        }
        if (amenities.contains(Amenity.EV_CHARGING)) {
            phrases.add("slow EV charging is available");
        }
        return accessType + " with " + String.join(", ", phrases) + ".";
    }

    private String streetAddress(String subAreaName, int number) {
        return number + ", " + List.of("1st Cross", "Lake View Road", "Metro Street", "Market Lane", "Temple Road").get(number % 5)
            + ", " + subAreaName;
    }

    private List<AvailabilityWindow> availabilityPattern(int index) {
        if (index % 3 == 0) {
            return List.of(
                new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(6, 0), LocalTime.of(23, 0)),
                new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(6, 0), LocalTime.of(23, 0)),
                new AvailabilityWindow(DayOfWeek.WEDNESDAY, LocalTime.of(6, 0), LocalTime.of(23, 0)),
                new AvailabilityWindow(DayOfWeek.THURSDAY, LocalTime.of(6, 0), LocalTime.of(23, 0)),
                new AvailabilityWindow(DayOfWeek.FRIDAY, LocalTime.of(6, 0), LocalTime.of(23, 0)),
                new AvailabilityWindow(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(23, 30)),
                new AvailabilityWindow(DayOfWeek.SUNDAY, LocalTime.of(8, 0), LocalTime.of(22, 0))
            );
        }
        if (index % 3 == 1) {
            return List.of(
                new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(7, 0), LocalTime.of(22, 0)),
                new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(7, 0), LocalTime.of(22, 0)),
                new AvailabilityWindow(DayOfWeek.WEDNESDAY, LocalTime.of(7, 0), LocalTime.of(22, 0)),
                new AvailabilityWindow(DayOfWeek.THURSDAY, LocalTime.of(7, 0), LocalTime.of(22, 0)),
                new AvailabilityWindow(DayOfWeek.FRIDAY, LocalTime.of(7, 0), LocalTime.of(22, 0)),
                new AvailabilityWindow(DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(21, 0)),
                new AvailabilityWindow(DayOfWeek.SUNDAY, LocalTime.of(9, 0), LocalTime.of(21, 0))
            );
        }
        return List.of(
            new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(5, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.TUESDAY, LocalTime.of(5, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.WEDNESDAY, LocalTime.of(5, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.THURSDAY, LocalTime.of(5, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.FRIDAY, LocalTime.of(5, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.SATURDAY, LocalTime.of(6, 30), LocalTime.of(23, 30)),
            new AvailabilityWindow(DayOfWeek.SUNDAY, LocalTime.of(6, 30), LocalTime.of(23, 0))
        );
    }

    private VehicleType randomVehicleType() {
        double draw = RANDOM.nextDouble();
        if (draw < 0.24) {
            return VehicleType.TWO_WHEELER;
        }
        if (draw < 0.74) {
            return VehicleType.FOUR_WHEELER;
        }
        if (draw < 0.93) {
            return VehicleType.SUV;
        }
        return VehicleType.COMMERCIAL;
    }

    private String modelForType(VehicleType type) {
        return switch (type) {
            case TWO_WHEELER -> List.of("Activa", "Jupiter", "Ntorq", "Ather 450X").get(RANDOM.nextInt(4));
            case FOUR_WHEELER -> List.of("Swift Dzire", "Baleno", "i20", "Altroz", "City").get(RANDOM.nextInt(5));
            case SUV -> List.of("Creta", "Seltos", "Scorpio N", "XUV700").get(RANDOM.nextInt(4));
            case COMMERCIAL -> List.of("Ace Gold", "Bolero Pickup", "Super Carry").get(RANDOM.nextInt(3));
        };
    }

    private String registrationNumber(String prefix, int userIndex, int vehicleIndex) {
        int suffix = 1000 + ((userIndex * 17) + vehicleIndex * 43) % 9000;
        return prefix + " " + (char) ('A' + (userIndex % 26)) + (char) ('A' + ((userIndex + vehicleIndex) % 26)) + " " + suffix;
    }

    private OffsetDateTime randomStartTime() {
        int dayOffset = RANDOM.nextInt(41) - 20;
        int hour = 6 + RANDOM.nextInt(15);
        int minute = List.of(0, 15, 30, 45).get(RANDOM.nextInt(4));
        return OffsetDateTime.now(APP_ZONE)
            .plusDays(dayOffset)
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0);
    }

    private BookingStatus inferStatus(OffsetDateTime startTime, OffsetDateTime endTime) {
        OffsetDateTime now = OffsetDateTime.now(APP_ZONE);
        if (endTime.isBefore(now.minusDays(1))) {
            double draw = RANDOM.nextDouble();
            if (draw < 0.68) {
                return BookingStatus.COMPLETED;
            }
            if (draw < 0.80) {
                return BookingStatus.CANCELLED;
            }
            if (draw < 0.92) {
                return BookingStatus.TIMED_OUT;
            }
            return BookingStatus.OVERSTAY;
        }
        if (startTime.isBefore(now) && endTime.isAfter(now)) {
            return RANDOM.nextDouble() > 0.18 ? BookingStatus.ACTIVE : BookingStatus.CONFIRMED;
        }
        if (startTime.isAfter(now)) {
            double draw = RANDOM.nextDouble();
            if (draw < 0.72) {
                return BookingStatus.CONFIRMED;
            }
            if (draw < 0.86) {
                return BookingStatus.PENDING_PAYMENT;
            }
            if (draw < 0.94) {
                return BookingStatus.CANCELLED;
            }
            return BookingStatus.TIMED_OUT;
        }
        return BookingStatus.COMPLETED;
    }

    private boolean fitsAvailability(List<AvailabilityWindow> windows, OffsetDateTime startTime, OffsetDateTime endTime) {
        if (!startTime.toLocalDate().equals(endTime.toLocalDate())) {
            return false;
        }
        return windows.stream()
            .filter(window -> window.dayOfWeek() == startTime.getDayOfWeek())
            .anyMatch(window -> !startTime.toLocalTime().isBefore(window.openTime()) && !endTime.toLocalTime().isAfter(window.closeTime()));
    }

    private boolean hasConflict(List<BookingRecord> existingBookings, OffsetDateTime startTime, OffsetDateTime endTime) {
        return existingBookings.stream()
            .filter(booking -> blocksSlot(booking.status()))
            .anyMatch(booking -> overlaps(booking.startTime(), booking.endTime(), startTime, endTime));
    }

    private boolean overlaps(OffsetDateTime leftStart, OffsetDateTime leftEnd, OffsetDateTime rightStart, OffsetDateTime rightEnd) {
        return leftStart.isBefore(rightEnd) && rightStart.isBefore(leftEnd);
    }

    private boolean blocksSlot(BookingStatus status) {
        return status != BookingStatus.CANCELLED && status != BookingStatus.TIMED_OUT;
    }

    private double hoursBetween(OffsetDateTime startTime, OffsetDateTime endTime) {
        long minutes = java.time.Duration.between(startTime, endTime).toMinutes();
        return Math.max(1, Math.ceil(minutes / 60.0));
    }

    private BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private double jitter(double spread) {
        return (RANDOM.nextDouble() * 2.0 - 1.0) * spread;
    }

    private double roundCoordinate(double value) {
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).doubleValue();
    }

    private double roundRating(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private UUID namedUuid(String value) {
        return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
    }

    private String shortId(UUID value) {
        return value.toString().substring(0, 8).replace("-", "");
    }
}
