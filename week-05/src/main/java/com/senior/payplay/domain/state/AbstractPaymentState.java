package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * Shared plumbing of the eight state classes: they only declare their own transition table in
 * {@link #targetOf(PaymentTrigger)}; acceptance and the exception are derived once, here, so a state can
 * never accept a trigger without a target (or the reverse).
 */
abstract class AbstractPaymentState implements PaymentState {

    private final PaymentStatus status;

    AbstractPaymentState(PaymentStatus status) {
        this.status = status;
    }

    /** The target status for the trigger, or null when this state does not accept it. */
    abstract PaymentStatus targetOf(PaymentTrigger t);

    @Override
    public final PaymentStatus status() {
        return status;
    }

    @Override
    public final boolean accepts(PaymentTrigger t) {
        return t != null && targetOf(t) != null;
    }

    @Override
    public final PaymentState next(PaymentTrigger t) {
        PaymentStatus target = t == null ? null : targetOf(t);
        if (target == null) {
            throw new IllegalTransitionException(status, t);
        }
        return PaymentStates.of(target);
    }

    @Override
    public final String toString() {
        return "PaymentState[" + status + "]";
    }
}
