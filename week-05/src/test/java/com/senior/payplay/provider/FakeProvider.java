package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Hand-written fake provider for routing, registry and decorator tests: always approves, counts its calls. */
public final class FakeProvider implements PaymentProvider {

    private final String name;
    private final ProviderCapabilities capabilities;
    private final AtomicInteger charges = new AtomicInteger();

    public FakeProvider(String name, Set<PaymentMethod> methods, FeePolicy fee) {
        this.name = name;
        this.capabilities = new ProviderCapabilities(methods, false, fee);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public ProviderCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        charges.incrementAndGet();
        return ProviderResult.approved(name + "-" + charge.merchantRef());
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return ProviderResult.approved(name + "-" + refund.refundRef());
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return ProviderResult.notProcessed("no_record", "none");
    }

    public int charges() {
        return charges.get();
    }
}
