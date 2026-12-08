package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/** DECLINED: the provider definitively said no. Terminal: every trigger is an illegal transition. */
public final class DeclinedState extends AbstractPaymentState {

    static final DeclinedState INSTANCE = new DeclinedState();

    private DeclinedState() {
        super(PaymentStatus.DECLINED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return null;
    }
}
