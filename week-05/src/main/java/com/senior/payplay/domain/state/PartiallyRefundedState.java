package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * PARTIALLY_REFUNDED: part of the captured amount was returned. Further partial refunds keep the state,
 * the refund that exhausts the amount moves to REFUNDED. The amount arithmetic lives in
 * {@code Payment.addRefund}; this class only owns the status graph.
 */
public final class PartiallyRefundedState extends AbstractPaymentState {

    static final PartiallyRefundedState INSTANCE = new PartiallyRefundedState();

    private PartiallyRefundedState() {
        super(PaymentStatus.PARTIALLY_REFUNDED);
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
