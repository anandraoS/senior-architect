package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** FAILED: nothing was charged (no provider reachable, or reconciliation found no charge). Terminal. */
public final class FailedState extends AbstractPaymentState {

    static final FailedState INSTANCE = new FailedState();

    private FailedState() {
        super(PaymentStatus.FAILED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
