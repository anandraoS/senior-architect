package com.senior.payplay.observer;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-process event bus (Observer subject). Delivery is synchronous, in subscription order, on the
 * publisher's thread. Failure isolation: a listener that throws is caught, counted in
 * {@link #listenerFailures()} and skipped; the remaining listeners still get the event and the publisher
 * never sees the exception. Isolation covers exceptions only: a slow listener still slows the payment
 * (known defect 11).
 *
 * <p>Counter order: the per-type count is incremented AFTER all listeners ran, so a reader that sees a
 * type count also sees every listener failure that event caused (the "total last" rule).
 */
public final class PaymentEventBus {

    private final CopyOnWriteArrayList<PaymentListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicInteger failures = new AtomicInteger();
    private final ConcurrentHashMap<String, AtomicLong> byType = new ConcurrentHashMap<>();

    public PaymentEventBus() {
        // no listeners yet
    }

    public void subscribe(PaymentListener l) {
        listeners.add(Objects.requireNonNull(l, "listener"));
    }

    /** Delivers the event to every listener; never throws because of a listener. */
    public void publish(PaymentDomainEvent e) {
        Objects.requireNonNull(e, "event");
        for (PaymentListener l : listeners) { // snapshot iteration: subscribing meanwhile is safe
            try {
                l.onEvent(e);
            } catch (RuntimeException ex) {
                failures.incrementAndGet();
            }
        }
        byType.computeIfAbsent(e.type(), t -> new AtomicLong()).incrementAndGet();
    }

    public int listenerFailures() {
        return failures.get();
    }

    public int listenerCount() {
        return listeners.size();
    }

    /** Number of published events per type, sorted by type; a copy. */
    public Map<String, Long> countsByType() {
        Map<String, Long> copy = new TreeMap<>();
        byType.forEach((type, count) -> copy.put(type, count.get()));
        return copy;
    }

    /** Clears the counters (failures and per-type counts). Subscriptions are kept. */
    public void reset() {
        failures.set(0);
        byType.clear();
    }
}
