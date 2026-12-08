package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Objects;

/** Factory recipe for the {@code walletly} provider; found by component scan (Open/Closed). */
@Component
public final class WalletlyBlueprint implements ProviderBlueprint {

    public static final String NAME = "walletly";

    private final VendorSimulators vendors;

    public WalletlyBlueprint(VendorSimulators vendors) {
        this.vendors = Objects.requireNonNull(vendors, "vendors");
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PaymentProvider create(Clock clock) {
        return new WalletlyAdapter(vendors.walletly());
    }
}
