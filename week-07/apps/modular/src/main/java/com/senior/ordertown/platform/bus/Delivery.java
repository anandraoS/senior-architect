package com.senior.ordertown.platform.bus;

/**
 * Composition root (bus): the recorded outcome of delivering one event to one subscriber. The failure text is the
 * exception CLASS NAME only (never a message, which could quote data, and never a stack).
 *
 * @param subscriber the subscriber name
 * @param status     the outcome
 * @param error      the exception class name for a failure, otherwise null
 */
public record Delivery(String subscriber, Status status, String error) {

    /** The outcome of one delivery. */
    public enum Status {
        /** The subscriber handled (or deliberately ignored) the event without an exception. */
        DELIVERED,
        /** The subscriber, or the injected failure, threw. */
        FAILED
    }

    /**
     * Creates a successful record.
     *
     * @param subscriber the subscriber name
     * @return a {@code DELIVERED} record
     */
    public static Delivery delivered(String subscriber) {
        return new Delivery(subscriber, Status.DELIVERED, null);
    }

    /**
     * Creates a failure record.
     *
     * @param subscriber the subscriber name
     * @param error      the exception class name
     * @return a {@code FAILED} record
     */
    public static Delivery failed(String subscriber, String error) {
        return new Delivery(subscriber, Status.FAILED, error);
    }

    /**
     * Tells whether the delivery failed.
     *
     * @return true for {@code FAILED}
     */
    public boolean isFailed() {
        return status == Status.FAILED;
    }
}
