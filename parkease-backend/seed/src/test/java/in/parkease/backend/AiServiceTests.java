package in.parkease.backend;

import in.parkease.backend.ai.AiService;
import in.parkease.backend.marketplace.MarketplaceModels.Role;
import in.parkease.backend.marketplace.MarketplaceModels.UserProfile;
import in.parkease.backend.marketplace.MarketplaceService;
import in.parkease.backend.seed.SeedCatalog;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class AiServiceTests {

    @Test
    void broadAssistantPromptStillReturnsMatches() {
        SeedCatalog seedCatalog = new SeedCatalog();
        MarketplaceService marketplaceService = new MarketplaceService(seedCatalog);
        AiService aiService = new AiService(marketplaceService, seedCatalog);

        UserProfile driver = seedCatalog.users().stream()
            .filter(user -> user.roles().contains(Role.DRIVER))
            .findFirst()
            .orElseThrow();

        AiService.ChatReply reply = aiService.reply(
            driver,
            new AiService.ChatRequest("", "Find covered parking near my city center for tomorrow morning under Rs 70 per hour")
        );

        Assertions.assertFalse(reply.suggestedSpots().isEmpty());
        Assertions.assertTrue(reply.reply().contains("Here are the best matches I found"));
    }
}