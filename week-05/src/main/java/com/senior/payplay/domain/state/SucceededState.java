package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * SUCCEEDED: money moved. Only refunds are accepted; a late provider answer (for example a duplicate
 * failure webhook) is an illegal transition and must not rewrite history.
 */
public final class SucceededState extends AbstractPaymentState {

    static final SucceededState INSTANCE = new SucceededState();

    private SucceededState() {
        super(PaymentStatus.SUCCEEDED);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case REFUND_PARTIAL -> PaymentStatus.PARTIALLY_REFUNDED;
            case REFUND_FULL -> PaymentStatus.REFUNDED;
            default -> null;
        };
    }
}
