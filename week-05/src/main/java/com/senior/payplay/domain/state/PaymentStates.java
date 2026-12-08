package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;

import java.util.Objects;

/**
 * Lookup of the state singletons (Flyweight-like registry): the eight states hold no per-payment data,
 * so one instance each is shared by every payment.
 */
public final class PaymentStates {

    private PaymentStates() {
    }

    /** The state every new payment starts in (CREATED). */
    public static PaymentState initial() {
        return CreatedState.INSTANCE;
    }

    /** The singleton state for a status. A switch without default: a new enum constant fails to compile. */
    public static PaymentState of(PaymentStatus s) {
        Objects.requireNonNull(s, "status");
        return switch (s) {
            case CREATED -> CreatedState.INSTANCE;
            case PENDING -> PendingState.INSTANCE;
            case SUCCEEDED -> SucceededState.INSTANCE;
            case DECLINED -> DeclinedState.INSTANCE;
            case FAILED -> FailedState.INSTANCE;
            case UNKNOWN -> UnknownState.INSTANCE;
            case PARTIALLY_REFUNDED -> PartiallyRefundedState.INSTANCE;
            case REFUNDED -> RefundedState.INSTANCE;
        };
    }
}
