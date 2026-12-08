package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/** Strategy BY_METHOD: one candidate, the first capable provider ascending by name. */
public final class ByMethodRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public ByMethodRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> registry.supporting(request.method())
                .stream().limit(1).toList());
    }
}
