package com.senior.payplay.domain;

import com.senior.payplay.domain.state.PaymentState;
import com.senior.payplay.domain.state.PaymentStates;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The payment aggregate: identity, immutable facts of the request, and the mutable lifecycle (status via
 * the State pattern, event history, refunds). Principles: Information Expert (the payment knows how much
 * is refundable), High Cohesion, and a single consistency boundary: every mutator and every multi-field
 * reader is {@code synchronized} on the instance, so a reader never sees a status without its event.
 *
 * <p>Locking rules: nothing in here calls a provider, a listener or any other foreign code while the
 * monitor is held, so holding it can never deadlock with the orchestration. {@link #awaitSettled(long)}
 * uses plain wait/notify on the same monitor: {@link #apply} calls {@code notifyAll()} on every change.
 */
public final class Payment {

    /** Error text of the refund rules; each code carries exactly one message, defined here. */
    static final String MSG_REFUND_STATE = "Only a succeeded or partially refunded payment can be refunded";
    static final String MSG_REFUND_EXCEEDS = "Refund amount exceeds the refundable amount of the payment";
    static final String MSG_REFUND_AMOUNT = "Refund amount must be at least 1";

    private final String id;
    private final String idempotencyKey;
    private final String fingerprint;
    private final String orderId;
    private final long amount;
    private final String currency;
    private final PaymentMethod method;
    private final String instrumentMask;
    private final long fee;
    private final Instant createdAt;

    // Guarded by "this":
    private PaymentState state = PaymentStates.initial();
    private String provider;
    private String failureCode;
    private long refundedAmount;
    private Instant updatedAt;
    private final List<PaymentEvent> events = new ArrayList<>();
    private final List<Refund> refunds = new ArrayList<>();

    public Payment(String id, String idempotencyKey, String fingerprint, Order order, PaymentMethod method,
                   String instrumentMask, long fee, Instant now) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.fingerprint = fingerprint;
        this.orderId = order.orderId();
        this.amount = order.amount();
        this.currency = order.currency();
        this.method = method;
        this.instrumentMask = instrumentMask;
        this.fee = fee;
        this.createdAt = now;
        this.updatedAt = now;
    }

    // ---- immutable facts: no locking needed ----

    public String id() {
        return id;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public String fingerprint() {
        return fingerprint;
    }

    public String orderId() {
        return orderId;
    }

    public long amount() {
        return amount;
    }

    public String currency() {
        return currency;
    }

    public PaymentMethod method() {
        return method;
    }

    public String instrumentMask() {
        return instrumentMask;
    }

    public long fee() {
        return fee;
    }

    public Instant createdAt() {
        return createdAt;
    }

    // ---- mutable state ----

    /** The provider the payment was routed to; null until routed. */
    public synchronized String provider() {
        return provider;
    }

    public synchronized void assignProvider(String name) {
        this.provider = name;
    }

    public synchronized String failureCode() {
        return failureCode;
    }

    public synchronized void failureCode(String code) {
        this.failureCode = code;
    }

    public synchronized PaymentStatus status() {
        return state.status();
    }

    public synchronized Instant updatedAt() {
        return updatedAt;
    }

    /**
     * Applies a trigger: the current State object decides whether it is accepted and which state follows
     * (State pattern). On success a {@link PaymentEvent} with the next sequence number (from 1) is
     * appended and every thread in {@link #awaitSettled(long)} is woken.
     *
     * @return the new status
     * @throws IllegalTransitionException when the current status does not accept the trigger; nothing
     *                                    is changed in that case
     */
    public synchronized PaymentStatus apply(PaymentTrigger t, Instant now, String detail) {
        PaymentState next = state.next(t); // throws before any mutation
        PaymentStatus from = state.status();
        state = next;
        updatedAt = now;
        events.add(new PaymentEvent(events.size() + 1, from, next.status(), t, detail, now));
        notifyAll();
        return next.status();
    }

    /** Total of the recorded refunds. */
    public synchronized long refundedAmount() {
        return refundedAmount;
    }

    /** Amount - refunded while SUCCEEDED or PARTIALLY_REFUNDED, otherwise 0. */
    public synchronized long refundable() {
        PaymentStatus s = state.status();
        if (s == PaymentStatus.SUCCEEDED || s == PaymentStatus.PARTIALLY_REFUNDED) {
            return amount - refundedAmount;
        }
        return 0L;
    }

    /**
     * Records a refund that the provider already approved. Checks, in this order: amount at least 1
     * (400 {@code invalid_refund_amount}), status SUCCEEDED or PARTIALLY_REFUNDED (409
     * {@code invalid_refund_state}), amount not above {@link #refundable()} (422
     * {@code refund_exceeds_captured}). Applies REFUND_FULL when the total reaches the captured amount,
     * otherwise REFUND_PARTIAL. Check and update happen under one monitor, so two concurrent refunds can
     * never exceed the captured amount together.
     */
    public synchronized Refund addRefund(String refundId, String key, long refundAmount, String reason, Instant now) {
        if (refundAmount < 1) {
            throw new PayPlayException(400, "invalid_refund_amount", MSG_REFUND_AMOUNT);
        }
        PaymentStatus s = state.status();
        if (s != PaymentStatus.SUCCEEDED && s != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new PayPlayException(409, "invalid_refund_state", MSG_REFUND_STATE);
        }
        if (refundAmount > amount - refundedAmount) {
            throw new PayPlayException(422, "refund_exceeds_captured", MSG_REFUND_EXCEEDS);
        }
        long total = refundedAmount + refundAmount;
        PaymentTrigger trigger = total == amount ? PaymentTrigger.REFUND_FULL : PaymentTrigger.REFUND_PARTIAL;
        apply(trigger, now, "refund " + refundId);
        refundedAmount = total;
        Refund refund = new Refund(refundId, key, refundAmount, reason, now);
        refunds.add(refund);
        return refund;
    }

    /** Snapshot of the history, ascending by sequence number. */
    public synchronized List<PaymentEvent> events() {
        return List.copyOf(events);
    }

    /** Snapshot of the refunds in the order they were recorded. */
    public synchronized List<Refund> refunds() {
        return List.copyOf(refunds);
    }

    /**
     * Waits until the status is settled (see {@link PaymentStatus#settled()}) or the time is over.
     * Uses wait/notify on this instance in a guarded loop (spurious wake-ups are harmless); the monitor
     * is released while waiting, so {@link #apply} can proceed.
     *
     * @return true when the payment is settled, false on timeout
     * @throws InterruptedException when the waiting thread is interrupted
     */
    public synchronized boolean awaitSettled(long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMs));
        while (!state.status().settled()) {
            long remainingNanos = deadline - System.nanoTime();
            if (remainingNanos <= 0) {
                return false;
            }
            // wait(0) would mean "forever": round up to at least one millisecond.
            long waitMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(remainingNanos));
            wait(waitMs);
        }
        return true;
    }
}
