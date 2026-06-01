package in.parkease.shared.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String publish(String topic, String key, Object payload) {
        Map<String, Object> envelope = Map.of(
            "specversion", "1.0",
            "type", topic,
            "source", "parkease-shared",
            "id", UUID.randomUUID().toString(),
            "time", OffsetDateTime.now().toString(),
            "datacontenttype", "application/json",
            "key", key,
            "data", payload
        );
        try {
            String serialized = objectMapper.writeValueAsString(envelope);
            LOGGER.info("Publishing event topic={} key={}", topic, key);
            return serialized;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize event", exception);
        }
    }
}
