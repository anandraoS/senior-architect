package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** REFUNDED: the whole captured amount was returned. Terminal: a further refund is an illegal transition. */
public final class RefundedState extends AbstractPaymentState {

    static final RefundedState INSTANCE = new RefundedState();

    private RefundedState() {
        super(PaymentStatus.REFUNDED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
