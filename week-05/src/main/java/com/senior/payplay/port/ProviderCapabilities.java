package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.Objects;
import java.util.Set;

/**
 * What a provider can do, declared by the provider itself (Information Expert): the methods it serves, whether its
 * confirmation is asynchronous, and the fee policy that prices a payment. Routing strategies read this, never a
 * provider's name.
 */
public record ProviderCapabilities(Set<PaymentMethod> methods, boolean asynchronous, FeePolicy fee) {

    public ProviderCapabilities {
        Objects.requireNonNull(methods, "methods");
        Objects.requireNonNull(fee, "fee");
        methods = Set.copyOf(methods);
    }
}
