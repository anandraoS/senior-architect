package com.senior.ordertown.platform.bus;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;

/**
 * Composition root (bus): the bounded log of published envelopes with the latest delivery record per subscriber. It is what
 * makes lab redelivery possible and what {@code GET /lab/events} shows. At most {@value #MAX_EVENTS} envelopes are kept
 * (the oldest is dropped first), so a long running lab cannot grow without bound. In-memory only (known limitation 3: no
 * outbox, nothing survives a restart). Only the bus appends and records; the web layer reads snapshots.
 */
@Component
public class EventLog {

    /** The most envelopes kept. */
    public static final int MAX_EVENTS = 1000;

    /**
     * An immutable view of one logged event.
     *
     * @param envelope   the envelope as published
     * @param deliveries the latest delivery per subscriber, in delivery order (copied)
     */
    public record Entry(EventEnvelope envelope, List<Delivery> deliveries) {

        /** Copies the deliveries so the view cannot change under a reader. */
        public Entry {
            deliveries = List.copyOf(deliveries);
        }
    }

    private final Map<String, Slot> slots = new LinkedHashMap<>();

    /** Mutable holder, only touched under the log's own monitor. */
    private static final class Slot {
        private final EventEnvelope envelope;
        private final Map<String, Delivery> deliveries = new LinkedHashMap<>();

        private Slot(EventEnvelope envelope) {
            this.envelope = envelope;
        }
    }

    /**
     * Appends a freshly published envelope; drops the oldest one beyond the cap.
     *
     * @param envelope the envelope
     */
    synchronized void append(EventEnvelope envelope) {
        slots.put(envelope.eventId(), new Slot(envelope));
        while (slots.size() > MAX_EVENTS) {
            Iterator<String> oldest = slots.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }

    /**
     * Records (or replaces) the delivery of one event to one subscriber; ignored when the event was dropped.
     *
     * @param eventId  the event id
     * @param delivery the outcome
     */
    synchronized void record(String eventId, Delivery delivery) {
        Slot slot = slots.get(eventId);
        if (slot != null) {
            slot.deliveries.put(delivery.subscriber(), delivery);
        }
    }

    /**
     * Finds a logged envelope.
     *
     * @param eventId the event id
     * @return the envelope, empty when unknown or dropped
     */
    public synchronized Optional<EventEnvelope> findEnvelope(String eventId) {
        Slot slot = slots.get(eventId);
        return slot == null ? Optional.empty() : Optional.of(slot.envelope);
    }

    /**
     * Returns the log, oldest first.
     *
     * @return immutable entries (at most {@value #MAX_EVENTS})
     */
    public synchronized List<Entry> snapshot() {
        List<Entry> entries = new ArrayList<>(slots.size());
        for (Slot slot : slots.values()) {
            entries.add(new Entry(slot.envelope, new ArrayList<>(slot.deliveries.values())));
        }
        return List.copyOf(entries);
    }

    /**
     * Returns the number of logged events.
     *
     * @return the size
     */
    public synchronized int size() {
        return slots.size();
    }

    /** Forgets every event (lab reset). */
    public synchronized void clear() {
        slots.clear();
    }
}
