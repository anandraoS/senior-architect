package com.senior.payplay.domain;

/**
 * A payment status does not accept a trigger (409 {@code illegal_transition}). Thrown by the State
 * classes; the webhook path turns it into an "ignored" answer so that a provider keeps getting 2xx.
 */
public class IllegalTransitionException extends PayPlayException {

    private static final long serialVersionUID = 1L;

    /** The single place of this error code and its message text. */
    public static final String CODE = "illegal_transition";

    private final PaymentStatus from;
    private final PaymentTrigger trigger;

    public IllegalTransitionException(PaymentStatus from, PaymentTrigger t) {
        super(409, CODE, "Trigger " + t + " is not allowed while the payment is " + from);
        this.from = from;
        this.trigger = t;
    }

    public PaymentStatus from() {
        return from;
    }

    public PaymentTrigger trigger() {
        return trigger;
    }
}
