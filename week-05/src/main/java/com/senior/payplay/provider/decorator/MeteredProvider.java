package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Decorator that counts every call and its outcome in {@link ProviderMetrics}. It changes no result. A call that ends in
 * an exception is counted as {@code UNKNOWN} (its outcome is not known) and the exception is rethrown.
 */
public final class MeteredProvider implements PaymentProvider {

    private final PaymentProvider delegate;
    private final ProviderMetrics metrics;

    public MeteredProvider(PaymentProvider delegate, ProviderMetrics metrics) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public ProviderCapabilities capabilities() {
        return delegate.capabilities();
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        return measured(ProviderMetrics.OP_CHARGE, () -> delegate.charge(charge));
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return measured(ProviderMetrics.OP_REFUND, () -> delegate.refund(refund));
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return measured(ProviderMetrics.OP_QUERY, () -> delegate.queryStatus(merchantRef));
    }

    private ProviderResult measured(String operation, Supplier<ProviderResult> call) {
        long start = System.nanoTime();
        ProviderResult.Outcome outcome = ProviderResult.Outcome.UNKNOWN;
        try {
            ProviderResult result = call.get();
            if (result != null) {
                outcome = result.outcome();
            }
            return result;
        } finally {
            metrics.record(delegate.name(), operation, outcome, System.nanoTime() - start);
        }
    }

    @Override
    public String toString() {
        return "Metered[" + delegate + "]";
    }
}
