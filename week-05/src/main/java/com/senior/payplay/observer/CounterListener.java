package com.senior.payplay.observer;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Counts the events it receives per type; independent of the bus's own counters (a second observer). */
public final class CounterListener implements PaymentListener {

    private final ConcurrentHashMap<String, AtomicLong> counts = new ConcurrentHashMap<>();

    public CounterListener() {
        // no counts yet
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        counts.computeIfAbsent(e.type(), t -> new AtomicLong()).incrementAndGet();
    }

    /** Count per event type, sorted by type; a copy. */
    public Map<String, Long> counts() {
        Map<String, Long> copy = new TreeMap<>();
        counts.forEach((type, count) -> copy.put(type, count.get()));
        return copy;
    }

    public void clear() {
        counts.clear();
    }
}
