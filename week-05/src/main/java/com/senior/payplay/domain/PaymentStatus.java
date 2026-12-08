package com.senior.payplay.domain;

/**
 * Lifecycle status of a payment. The legal moves between statuses are NOT here: they live in the State
 * pattern ({@code domain.state}), one class per status. This enum only names the statuses and answers two
 * questions that do not depend on the trigger.
 */
public enum PaymentStatus {
    CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED;

    /** No trigger is accepted any more: DECLINED, FAILED, REFUNDED. */
    public boolean terminal() {
        return this == DECLINED || this == FAILED || this == REFUNDED;
    }

    /**
     * The outcome of the charge is known: everything except CREATED, PENDING and UNKNOWN. UNKNOWN is
     * deliberately NOT settled: money may or may not have moved, only reconciliation can tell.
     */
    public boolean settled() {
        return this != CREATED && this != PENDING && this != UNKNOWN;
    }
}
