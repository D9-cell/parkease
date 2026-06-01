package in.parkease.backend.ai;

import in.parkease.backend.marketplace.MarketplaceModels.Amenity;
import in.parkease.backend.marketplace.MarketplaceModels.BookingView;
import in.parkease.backend.marketplace.MarketplaceModels.City;
import in.parkease.backend.marketplace.MarketplaceModels.SearchResult;
import in.parkease.backend.marketplace.MarketplaceModels.SubArea;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceModels.Vehicle;
import in.parkease.backend.marketplace.MarketplaceModels.VehicleType;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AiService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Pattern PRICE_PATTERN = Pattern.compile("(?:under|below|<=?)\\s*[₹rs. ]*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS_PATTERN = Pattern.compile("(\\d+)\\s*(?:hours|hour|hrs|hr)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)", Pattern.CASE_INSENSITIVE);

    private final MarketplaceService marketplaceService;
    private final SeedCatalog seedCatalog;
    private final Map<String, ChatState> sessions = new ConcurrentHashMap<>();

    public AiService(MarketplaceService marketplaceService, SeedCatalog seedCatalog) {
        this.marketplaceService = marketplaceService;
        this.seedCatalog = seedCatalog;
    }

    public ChatReply reply(UserProfile user, ChatRequest request) {
        String sessionId = request.sessionId() == null || request.sessionId().isBlank() ? UUID.randomUUID().toString() : request.sessionId();
        String message = request.message() == null ? "" : request.message().trim();
        String normalized = message.toLowerCase(Locale.ROOT);

        if (normalized.contains("my booking") || normalized.contains("my bookings") || normalized.contains("status")) {
            List<BookingView> bookings = marketplaceService.myBookings(user).stream().limit(5).toList();
            String reply = bookings.isEmpty()
                ? "You do not have any bookings yet. Ask me to find parking near a metro, office hub, or market."
                : formatBookingSummary(bookings);
            return new ChatReply(sessionId, reply, List.of(), bookings.isEmpty() ? null : bookings.get(0), quickReplies());
        }

        if (normalized.contains("book")) {
            ChatState state = sessions.get(sessionId);
            if (state != null && !state.lastResults().isEmpty()) {
                int selection = resolveSelection(normalized);
                if (selection <= state.lastResults().size()) {
                    SearchResult selected = state.lastResults().get(selection - 1);
                    Vehicle vehicle = firstCompatibleVehicle(user, selected.vehicleTypes());
                    BookingView booking = marketplaceService.createBooking(
                        user,
                        new MarketplaceService.CreateBookingCommand(
                            selected.spotId(),
                            vehicle.id(),
                            state.query().startTime(),
                            state.query().endTime(),
                            "ai-" + sessionId + "-" + selection,
                            "Created from assistant"
                        )
                    );
                    return new ChatReply(
                        sessionId,
                        "Booked " + selected.title() + " for " + vehicle.registrationNumber() + ". Payment has been simulated and the QR token is ready.",
                        List.of(),
                        booking,
                        List.of("Show my bookings", "Find a cheaper alternative", "Search near a metro")
                    );
                }
            }
        }

        MarketplaceService.SearchQuery query = parseQuery(user, normalized);
        List<SearchResult> results = searchWithFallback(query);
        sessions.put(sessionId, new ChatState(results, query));
        if (results.isEmpty()) {
            return new ChatReply(
                sessionId,
                "I could not find a matching spot for that request. Try widening the radius, removing a filter, or asking for another area.",
                List.of(),
                null,
                quickReplies()
            );
        }
        return new ChatReply(sessionId, formatSearchSummary(results), results, null, quickReplies());
    }

    public void clearSession(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            sessions.remove(sessionId);
        }
    }

    private MarketplaceService.SearchQuery parseQuery(UserProfile user, String normalized) {
        UUID cityId = user.cityId();
        UUID subAreaId = null;
        for (City city : seedCatalog.cities()) {
            if (normalized.contains(city.name().toLowerCase(Locale.ROOT))) {
                cityId = city.id();
            }
        }
        for (SubArea subArea : seedCatalog.subAreas()) {
            if (normalized.contains(subArea.name().toLowerCase(Locale.ROOT))) {
                subAreaId = subArea.id();
                cityId = subArea.cityId();
                break;
            }
        }

        VehicleType vehicleType = resolveVehicleType(user, normalized);
        OffsetDateTime startTime = resolveStartTime(normalized);
        OffsetDateTime endTime = resolveEndTime(startTime, normalized);
        BigDecimal maxPrice = extractPriceCap(normalized);
        List<Amenity> amenityList = new ArrayList<>();
        if (normalized.contains("covered") || normalized.contains("basement")) {
            amenityList.add(Amenity.COVERED);
        }
        if (normalized.contains("cctv") || normalized.contains("camera")) {
            amenityList.add(Amenity.CCTV);
        }
        if (normalized.contains("ev") || normalized.contains("charger")) {
            amenityList.add(Amenity.EV_CHARGING);
        }
        if (normalized.contains("guard") || normalized.contains("security")) {
            amenityList.add(Amenity.SECURITY_GUARD);
        }
        return new MarketplaceService.SearchQuery(
            null,
            null,
            cityId,
            subAreaId,
            normalized,
            vehicleType,
            startTime,
            endTime,
            maxPrice,
            Set.copyOf(amenityList),
            5
        );
    }

    private VehicleType resolveVehicleType(UserProfile user, String normalized) {
        if (normalized.contains("bike") || normalized.contains("scooter") || normalized.contains("two wheeler")) {
            return VehicleType.TWO_WHEELER;
        }
        if (normalized.contains("suv")) {
            return VehicleType.SUV;
        }
        if (normalized.contains("commercial") || normalized.contains("tempo") || normalized.contains("pickup")) {
            return VehicleType.COMMERCIAL;
        }
        return seedCatalog.vehiclesByOwner(user.id()).stream()
            .findFirst()
            .map(Vehicle::type)
            .orElse(VehicleType.FOUR_WHEELER);
    }

    private OffsetDateTime resolveStartTime(String normalized) {
        LocalDate date = LocalDate.now(APP_ZONE);
        if (normalized.contains("day after tomorrow")) {
            date = date.plusDays(2);
        } else if (normalized.contains("tomorrow")) {
            date = date.plusDays(1);
        }

        LocalTime time = LocalTime.of(9, 0);
        if (normalized.contains("afternoon")) {
            time = LocalTime.of(14, 0);
        } else if (normalized.contains("evening")) {
            time = LocalTime.of(18, 0);
        } else if (normalized.contains("night")) {
            time = LocalTime.of(21, 0);
        } else if (normalized.contains("morning")) {
            time = LocalTime.of(9, 0);
        }
        Matcher matcher = TIME_PATTERN.matcher(normalized);
        if (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1));
            int minute = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
            String meridiem = matcher.group(3).toLowerCase(Locale.ROOT);
            if (hour == 12) {
                hour = 0;
            }
            if ("pm".equals(meridiem)) {
                hour += 12;
            }
            time = LocalTime.of(hour, minute);
        }
        return date.atTime(time).atZone(APP_ZONE).toOffsetDateTime();
    }

    private OffsetDateTime resolveEndTime(OffsetDateTime startTime, String normalized) {
        Matcher hoursMatcher = HOURS_PATTERN.matcher(normalized);
        if (hoursMatcher.find()) {
            return startTime.plusHours(Integer.parseInt(hoursMatcher.group(1)));
        }
        if (normalized.contains("full day")) {
            return startTime.plusHours(10);
        }
        return startTime.plusHours(3);
    }

    private BigDecimal extractPriceCap(String normalized) {
        Matcher matcher = PRICE_PATTERN.matcher(normalized);
        if (matcher.find()) {
            return BigDecimal.valueOf(Long.parseLong(matcher.group(1)));
        }
        return null;
    }

    private String formatSearchSummary(List<SearchResult> results) {
        StringBuilder builder = new StringBuilder("Here are the best matches I found:\n");
        for (int index = 0; index < results.size(); index++) {
            SearchResult result = results.get(index);
            builder.append(index + 1)
                .append(". ")
                .append(result.title())
                .append(" in ")
                .append(result.subAreaName())
                .append(" at Rs ")
                .append(result.pricePerHour().setScale(0, java.math.RoundingMode.HALF_UP))
                .append("/hour, ")
                .append(result.distanceKm())
                .append(" km away.\n");
        }
        builder.append("Reply with 'book the first one' or 'book the second one' when you are ready.");
        return builder.toString();
    }

    private List<SearchResult> searchWithFallback(MarketplaceService.SearchQuery query) {
        List<SearchResult> initialResults = marketplaceService.search(query).stream().limit(5).toList();
        if (!initialResults.isEmpty() || query.query() == null || query.query().isBlank()) {
            return initialResults;
        }

        MarketplaceService.SearchQuery relaxedQuery = new MarketplaceService.SearchQuery(
            query.lat(),
            query.lng(),
            query.cityId(),
            query.subAreaId(),
            null,
            query.vehicleType(),
            query.startTime(),
            query.endTime(),
            query.maxPricePerHour(),
            query.amenities(),
            query.limit()
        );
        return marketplaceService.search(relaxedQuery).stream().limit(5).toList();
    }

    private String formatBookingSummary(List<BookingView> bookings) {
        StringBuilder builder = new StringBuilder("Here are your latest bookings:\n");
        for (BookingView booking : bookings) {
            builder.append("- ")
                .append(booking.spotTitle())
                .append(" | ")
                .append(booking.status())
                .append(" | ")
                .append(booking.startTime().toLocalDate())
                .append(" ")
                .append(booking.startTime().toLocalTime())
                .append("\n");
        }
        return builder.toString();
    }

    private Vehicle firstCompatibleVehicle(UserProfile user, java.util.Set<VehicleType> supportedTypes) {
        return seedCatalog.vehiclesByOwner(user.id()).stream()
            .filter(vehicle -> supportedTypes.contains(vehicle.type()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "No compatible vehicle found for the selected spot"));
    }

    private int resolveSelection(String normalized) {
        if (normalized.contains("second")) {
            return 2;
        }
        if (normalized.contains("third")) {
            return 3;
        }
        if (normalized.contains("fourth")) {
            return 4;
        }
        return 1;
    }

    private List<String> quickReplies() {
        return List.of("Find covered parking near me", "Show my bookings", "Book the first one");
    }

    public record ChatRequest(String sessionId, String message) {
    }

    public record ChatReply(String sessionId, String reply, List<SearchResult> suggestedSpots, BookingView booking, List<String> quickReplies) {
    }

    private record ChatState(List<SearchResult> lastResults, MarketplaceService.SearchQuery query) {
    }
}
