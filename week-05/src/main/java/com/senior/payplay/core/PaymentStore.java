package com.senior.payplay.core;

import com.senior.payplay.domain.Payment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * In-memory home of the payments plus everything that must be per payment or per order: id sequences and
 * the lock objects.
 *
 * <p>Principle: Pure Fabrication (the persistence concern kept out of the orchestration; ADR-001 says
 * state lives in memory and a restart forgets it). Locks are per order and per payment, never global,
 * so that one slow provider call never blocks unrelated payments.
 */
final class PaymentStore {

    private final ConcurrentHashMap<String, Payment> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, List<Payment>> byOrder = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Object> orderLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> refundLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> refundRefs = new ConcurrentHashMap<>();
    private final AtomicInteger paymentSequence = new AtomicInteger();
    private final AtomicInteger refundSequence = new AtomicInteger();

    String nextPaymentId() {
        return String.format(Locale.ROOT, "PAY-%06d", paymentSequence.incrementAndGet());
    }

    String nextRefundId() {
        return String.format(Locale.ROOT, "RFD-%06d", refundSequence.incrementAndGet());
    }

    void add(Payment p) {
        byId.put(p.id(), p);
        byOrder.computeIfAbsent(p.orderId(), k -> new CopyOnWriteArrayList<>()).add(p);
    }

    Optional<Payment> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(byId.get(id));
    }

    /** Payments of one order, ascending by id. */
    List<Payment> forOrder(String orderId) {
        List<Payment> list = byOrder.get(orderId);
        List<Payment> copy = list == null ? new ArrayList<>() : new ArrayList<>(list);
        copy.sort(Comparator.comparing(Payment::id));
        return copy;
    }

    /** Every payment, ascending by id. */
    List<Payment> all() {
        List<Payment> copy = new ArrayList<>(byId.values());
        copy.sort(Comparator.comparing(Payment::id));
        return copy;
    }

    /** Monitor object that serializes the duplicate guard and the creation of payments of one order. */
    Object orderLock(String orderId) {
        return orderLocks.computeIfAbsent(orderId, k -> new Object());
    }

    /** Lock that serializes the refunds of one payment (it is held across the provider call). */
    ReentrantLock refundLock(String paymentId) {
        return refundLocks.computeIfAbsent(paymentId, k -> new ReentrantLock());
    }

    /**
     * The refund id (also the provider's refundRef) for an idempotency key plus request fingerprint. A client
     * retry after a 502 reuses it, so a vendor that deduplicates by refundRef cannot refund twice.
     */
    String refundIdFor(String key, String fingerprint) {
        return refundRefs.computeIfAbsent(key + "|" + fingerprint, k -> nextRefundId());
    }

    int size() {
        return byId.size();
    }

    /** Forgets everything and restarts both sequences at 1 (lab reset; not safe while requests are in flight). */
    void clear() {
        byId.clear();
        byOrder.clear();
        orderLocks.clear();
        refundLocks.clear();
        refundRefs.clear();
        paymentSequence.set(0);
        refundSequence.set(0);
    }
}
