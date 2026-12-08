package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * PENDING: handed to a provider, the answer is not known yet (asynchronous confirmation, or the call is
 * still running). Every provider answer and every reconciliation result is accepted, including the
 * timeout that moves the payment to the explicit UNKNOWN state.
 */
public final class PendingState extends AbstractPaymentState {

    static final PendingState INSTANCE = new PendingState();

    private PendingState() {
        super(PaymentStatus.PENDING);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case PROVIDER_SUCCESS, RECONCILED_SUCCESS -> PaymentStatus.SUCCEEDED;
            case PROVIDER_DECLINE, RECONCILED_DECLINE -> PaymentStatus.DECLINED;
            case PROVIDER_FAILURE, RECONCILED_FAILURE -> PaymentStatus.FAILED;
            case PROVIDER_TIMEOUT -> PaymentStatus.UNKNOWN;
            default -> null;
        };
    }
}
