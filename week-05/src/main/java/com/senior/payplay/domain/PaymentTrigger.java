package com.senior.payplay.domain;

/**
 * Something that happened to a payment and may change its status. Triggers are facts (the provider
 * answered, the reconciliation learned the truth, a refund was recorded), not commands: the State
 * pattern decides whether the current status accepts the fact.
 */
public enum PaymentTrigger {
    /** The payment was handed to a provider. */
    SENT,
    /** The provider approved the charge (synchronously or by webhook). */
    PROVIDER_SUCCESS,
    /** The provider definitively declined. */
    PROVIDER_DECLINE,
    /** The provider certainly did nothing, or no provider could be tried. */
    PROVIDER_FAILURE,
    /** The provider did not answer in time: the outcome is unknown. */
    PROVIDER_TIMEOUT,
    /** Reconciliation found an approved charge at the provider. */
    RECONCILED_SUCCESS,
    /** Reconciliation found a declined charge at the provider. */
    RECONCILED_DECLINE,
    /** Reconciliation found no charge at the provider. */
    RECONCILED_FAILURE,
    /** A refund smaller than the remaining refundable amount was recorded. */
    REFUND_PARTIAL,
    /** A refund that exhausts the captured amount was recorded. */
    REFUND_FULL
}
