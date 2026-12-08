package com.senior.ordertown.inventory.internal;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (inventory): the idempotent consumer that keeps stock in step with the order lifecycle.
 *
 * <p>Role: {@link EventSubscriber} named {@code inventory}. It receives every envelope and handles two types:
 * {@code OrderShipped} commits the reservation of that order, {@code OrderCancelled} releases it.
 *
 * <p>Idempotence has TWO keys, because the bus may deliver the same event twice (lab redelivery) and because two
 * different events can concern the same order:
 * <ol>
 *   <li>the event id: an envelope already applied is ignored and counted;</li>
 *   <li>the reservation state: commit and release only act on an ACTIVE reservation, so a shipped order that is
 *       "cancelled" late, or the reverse, changes nothing and is counted.</li>
 * </ol>
 * An event id is remembered only AFTER it was applied, so a delivery that failed before this code ran (the injected
 * failure is thrown by the bus) can still be redelivered and applied later. Lab reset clears the remembered ids.
 */
@Component
public class InventorySubscriber implements EventSubscriber, Resettable {

    private final InMemoryInventory inventory;
    private final Set<String> processed = new HashSet<>();

    /**
     * Creates the subscriber.
     *
     * @param inventory the module's own store (same module, so the concrete class is allowed)
     */
    public InventorySubscriber(InMemoryInventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public String name() {
        return "inventory";
    }

    @Override
    public synchronized void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderShipped shipped -> apply(envelope.eventId(), () -> inventory.commit(shipped.orderId()));
            case OrderCancelled cancelled -> apply(envelope.eventId(), () -> inventory.release(cancelled.orderId()));
            default -> {
                // every other event type is not this module's business
            }
        }
    }

    /** Forgets the processed event ids (lab reset); the counter lives in the store and is reset there. */
    @Override
    public synchronized void reset() {
        processed.clear();
    }

    private void apply(String eventId, BooleanSupplier action) {
        if (processed.contains(eventId)) {
            inventory.recordDuplicateIgnored();
            return;
        }
        if (action.getAsBoolean()) {
            processed.add(eventId);
        } else {
            inventory.recordDuplicateIgnored();
        }
    }
}
