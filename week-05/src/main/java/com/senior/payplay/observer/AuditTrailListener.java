package com.senior.payplay.observer;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps every event per payment in arrival order (an in-memory audit trail). Events without a payment id
 * are not kept. Memory is unbounded until {@link #clear()} (lab simplification).
 */
public final class AuditTrailListener implements PaymentListener {

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<PaymentDomainEvent>> trails = new ConcurrentHashMap<>();

    public AuditTrailListener() {
        // empty trail
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (e.paymentId() == null) {
            return;
        }
        trails.computeIfAbsent(e.paymentId(), id -> new CopyOnWriteArrayList<>()).add(e);
    }

    /** The events of one payment in arrival order; an empty list for an unknown payment; a copy. */
    public List<PaymentDomainEvent> trail(String paymentId) {
        CopyOnWriteArrayList<PaymentDomainEvent> trail = paymentId == null ? null : trails.get(paymentId);
        return trail == null ? List.of() : List.copyOf(trail);
    }

    public void clear() {
        trails.clear();
    }
}
