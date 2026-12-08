package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The providers that are enabled in this run, looked up by name or by the payment method they serve. Immutable and
 * ordered ascending by name, so every routing decision that depends on order is reproducible.
 */
public final class ProviderRegistry {

    private final List<PaymentProvider> providers;

    public ProviderRegistry(List<PaymentProvider> providers) {
        Objects.requireNonNull(providers, "providers");
        List<PaymentProvider> sorted = new ArrayList<>(providers);
        sorted.sort(Comparator.comparing(PaymentProvider::name));
        Set<String> seen = new HashSet<>();
        for (PaymentProvider provider : sorted) {
            if (!seen.add(provider.name())) {
                throw new IllegalArgumentException("duplicate provider name: " + provider.name());
            }
        }
        this.providers = List.copyOf(sorted);
    }

    public Optional<PaymentProvider> find(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return providers.stream().filter(p -> p.name().equals(name)).findFirst();
    }

    /** All providers, ascending by name. */
    public List<PaymentProvider> all() {
        return providers;
    }

    /** The providers that serve {@code method}, ascending by name. */
    public List<PaymentProvider> supporting(PaymentMethod method) {
        return providers.stream().filter(p -> p.capabilities().methods().contains(method)).toList();
    }
}
