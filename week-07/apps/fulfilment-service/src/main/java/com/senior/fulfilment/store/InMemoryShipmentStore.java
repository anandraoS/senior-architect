package com.senior.fulfilment.store;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.senior.fulfilment.domain.Shipment;
import com.senior.fulfilment.domain.ShipmentRules;

/**
 * Store: the in-memory, thread-safe home of the shipments, keyed by order id. State is private to this class and volatile
 * (a restart or a lab reset empties it).
 *
 * <p>The idempotency decision (create, replay, conflict) and the creation happen under ONE lock in
 * {@link #createOrReplay}. Why: two concurrent requests for the same order must not both see "no shipment yet"; exactly one
 * creates, the others replay or conflict. A conflict or a replay never consumes a sequence number.
 */
@Component
public class InMemoryShipmentStore {

    /**
     * Result of {@link #createOrReplay}.
     *
     * @param decision CREATE (the shipment is new), REPLAY (the stored one, same lines) or CONFLICT (the stored one, other lines)
     * @param shipment the shipment created, or the one already stored
     */
    public record Outcome(ShipmentRules.Decision decision, Shipment shipment) {
    }

    private final Object lock = new Object();
    private final Map<String, Shipment> byOrder = new LinkedHashMap<>();
    private long sequence;

    /**
     * Decides and, when the order is new, creates the shipment, atomically.
     *
     * @param orderId a validated order id
     * @param lines   the validated lines
     * @return what happened and the shipment concerned
     * @throws IllegalStateException when the six-digit sequence is exhausted (answered as 500 by the web layer)
     */
    public Outcome createOrReplay(String orderId, List<Shipment.Line> lines) {
        synchronized (lock) {
            Shipment existing = byOrder.get(orderId);
            ShipmentRules.Decision decision = ShipmentRules.decide(existing, lines);
            if (decision != ShipmentRules.Decision.CREATE) {
                return new Outcome(decision, existing);
            }
            Shipment created = ShipmentRules.newShipment(sequence + 1, orderId, lines);
            sequence++;
            byOrder.put(orderId, created);
            return new Outcome(ShipmentRules.Decision.CREATE, created);
        }
    }

    /**
     * Looks a shipment up by its order.
     *
     * @param orderId the order id
     * @return the shipment, or empty
     */
    public Optional<Shipment> find(String orderId) {
        synchronized (lock) {
            return Optional.ofNullable(byOrder.get(orderId));
        }
    }

    /**
     * Number of shipments held.
     *
     * @return the count
     */
    public int count() {
        synchronized (lock) {
            return byOrder.size();
        }
    }

    /** Deletes every shipment and restarts the sequence (lab reset). */
    public void reset() {
        synchronized (lock) {
            byOrder.clear();
            sequence = 0;
        }
    }
}
