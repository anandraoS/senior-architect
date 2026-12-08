package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * CREATED: the payment exists, no provider was called yet. Accepts SENT (to PENDING) and
 * PROVIDER_FAILURE (to FAILED, when no provider could be tried).
 */
public final class CreatedState extends AbstractPaymentState {

    static final CreatedState INSTANCE = new CreatedState();

    private CreatedState() {
        super(PaymentStatus.CREATED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case SENT -> PaymentStatus.PENDING;
            case PROVIDER_FAILURE -> PaymentStatus.FAILED;
            default -> null;
        };
    }
}
