package com.senior.payplay.observer;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A fact published on the {@link PaymentEventBus} (Observer pattern: the subject publishes, listeners
 * decide what to do; the publisher does not know them).
 *
 * <p>Event types: {@code payment.created}, {@code payment.state_changed}, {@code payment.failover},
 * {@code refund.completed}, {@code webhook.applied}, {@code webhook.duplicate}, {@code webhook.ignored},
 * {@code reconcile.resolved}.
 *
 * <p><b>Detail format of {@code payment.state_changed} (a contract between publisher and listeners):</b>
 * exactly {@code FROM->TO via TRIGGER}, where FROM and TO are {@link PaymentStatus} names and TRIGGER is a
 * {@link PaymentTrigger} name, for example {@code PENDING->SUCCEEDED via PROVIDER_SUCCESS}. The
 * {@code ReceiptListener} parses it (see {@link #stateChange()}); publishers should build it with
 * {@link #stateChangeDetail(PaymentStatus, PaymentStatus, PaymentTrigger)} so the format exists in one
 * place. The detail of the other types is free text for humans.
 */
public record PaymentDomainEvent(String type, String paymentId, String orderId, String detail, Instant at) {

    public static final String PAYMENT_CREATED = "payment.created";
    public static final String PAYMENT_STATE_CHANGED = "payment.state_changed";
    public static final String PAYMENT_FAILOVER = "payment.failover";
    public static final String REFUND_COMPLETED = "refund.completed";
    public static final String WEBHOOK_APPLIED = "webhook.applied";
    public static final String WEBHOOK_DUPLICATE = "webhook.duplicate";
    public static final String WEBHOOK_IGNORED = "webhook.ignored";
    public static final String RECONCILE_RESOLVED = "reconcile.resolved";

    private static final Pattern STATE_CHANGE = Pattern.compile("^([A-Z_]+)->([A-Z_]+) via ([A-Z_]+)$");

    /** The parsed detail of a {@code payment.state_changed} event. */
    public record StateChange(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
    }

    /** Builds the exact detail text {@code FROM->TO via TRIGGER}. */
    public static String stateChangeDetail(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
        return from + "->" + to + " via " + trigger;
    }

    /**
     * Parses the detail of a {@code payment.state_changed} event. Empty for any other type, for a null or
     * malformed detail and for names that are not statuses or triggers (a listener must never fail on a
     * detail it does not understand).
     */
    public Optional<StateChange> stateChange() {
        if (!PAYMENT_STATE_CHANGED.equals(type) || detail == null) {
            return Optional.empty();
        }
        Matcher m = STATE_CHANGE.matcher(detail);
        if (!m.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new StateChange(PaymentStatus.valueOf(m.group(1)),
                    PaymentStatus.valueOf(m.group(2)), PaymentTrigger.valueOf(m.group(3))));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
