package in.parkease.shared.outbox;

import java.util.ArrayList;
import java.util.List;

public class OutboxRelayService {

    private final List<OutboxEvent> relayBuffer = new ArrayList<>();

    public void register(OutboxEvent event) {
        relayBuffer.add(event);
    }

    public List<OutboxEvent> pendingEvents() {
        return List.copyOf(relayBuffer);
    }
}
