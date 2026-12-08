package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/**
 * Factory recipe for the {@code zenpay} provider. Always discovered, but only built when {@code zenpay} is listed in
 * {@code payplay.providers.enabled}: adding it to a running configuration changes no core class (Open/Closed).
 */
@Component
public final class ZenPayBlueprint implements ProviderBlueprint {

    public static final String NAME = "zenpay";

    private final VendorSimulators vendors;

    public ZenPayBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new ZenPayAdapter(vendors.zenPay());
    }
}
