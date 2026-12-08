package com.senior.payplay.domain.state;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * UNKNOWN: the provider did not answer in time, money may or may not have moved. Never retried or failed
 * over blindly; it waits for a late provider answer or for reconciliation. A second timeout is not
 * accepted (the state already says "we do not know").
 */
public final class UnknownState extends AbstractPaymentState {

    static final UnknownState INSTANCE = new UnknownState();

    private UnknownState() {
        super(PaymentStatus.UNKNOWN);
    }

    @Override
    PaymentStatus targetOf(PaymentTrigger t) {
        return switch (t) {
            case PROVIDER_SUCCESS, RECONCILED_SUCCESS -> PaymentStatus.SUCCEEDED;
            case PROVIDER_DECLINE, RECONCILED_DECLINE -> PaymentStatus.DECLINED;
            case PROVIDER_FAILURE, RECONCILED_FAILURE -> PaymentStatus.FAILED;
            default -> null;
        };
    }
}
