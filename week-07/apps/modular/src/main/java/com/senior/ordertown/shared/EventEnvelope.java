package com.senior.ordertown.shared;

import java.time.Instant;
import java.util.Objects;

/**
 * Shared kernel: a domain event as the bus delivers it, with the id and the time the bus assigned. Subscribers receive the
 * envelope (never the bare event) so that idempotent consumers can remember the {@code eventId}.
 *
 * @param eventId    the bus-assigned id, {@code EVT-} plus six digits
 * @param occurredAt the publication time, truncated to seconds by the bus
 * @param payload    the event
 */
public record EventEnvelope(String eventId, Instant occurredAt, DomainEvent payload) {

    /** Rejects null parts: an envelope without id, time or payload is a programming error. */
    public EventEnvelope {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(payload, "payload");
    }

    /**
     * Returns the event type name.
     *
     * @return the simple class name of the payload, for example {@code OrderConfirmed}
     */
    public String type() {
        return payload.getClass().getSimpleName();
    }
}
