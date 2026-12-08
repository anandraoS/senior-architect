package com.senior.ordertown.ordering.internal;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (ordering): the idempotent consumer that moves an order forward when billing and fulfilment report.
 *
 * <p>Role: {@link EventSubscriber} named {@code ordering}. {@code InvoiceIssued} asks for INVOICED, {@code OrderShipped}
 * asks for SHIPPED. The state machine decides ({@link InMemoryOrderStore#moveTo}); an event whose transition is
 * invalid (a duplicate, a late event after CANCELLED, an event that would move the order backwards, an unknown order)
 * is IGNORED and counted in {@code duplicateEventsIgnored}, never applied.
 *
 * <p>Two keys make it idempotent: the event id (an envelope already applied is ignored and counted) and the order
 * state (above). An event id is remembered only after the transition was APPLIED, so an event that arrived too early
 * can still take effect when it is redelivered after the missing predecessor. Lab reset clears the remembered ids.
 */
@Component
public class OrderSubscriber implements EventSubscriber, Resettable {

    private final InMemoryOrderStore store;
    private final Set<String> processed = new HashSet<>();

    /**
     * Creates the subscriber.
     *
     * @param store the module's own store (same module, so the concrete class is allowed)
     */
    public OrderSubscriber(InMemoryOrderStore store) {
        this.store = store;
    }

    @Override
    public String name() {
        return "ordering";
    }

    @Override
    public synchronized void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case InvoiceIssued invoiced -> apply(envelope.eventId(), invoiced.orderId(), OrderStatus.INVOICED);
            case OrderShipped shipped -> apply(envelope.eventId(), shipped.orderId(), OrderStatus.SHIPPED);
            default -> {
                // other event types do not concern the order state
            }
        }
    }

    /** Forgets the processed event ids (lab reset); the counter lives in the store and is reset there. */
    @Override
    public synchronized void reset() {
        processed.clear();
    }

    private void apply(String eventId, String orderId, OrderStatus target) {
        if (processed.contains(eventId)) {
            store.recordDuplicateIgnored();
            return;
        }
        InMemoryOrderStore.Move move = store.moveTo(orderId, target);
        if (move.outcome() == InMemoryOrderStore.Outcome.APPLIED) {
            processed.add(eventId);
        } else {
            store.recordDuplicateIgnored();
        }
    }
}
