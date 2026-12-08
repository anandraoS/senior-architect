package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/**
 * Strategy FAILOVER: every capable provider ascending by name. Whether the core really moves on to the next candidate
 * is the core's decision (only after NOT_PROCESSED, never after UNKNOWN); this strategy only supplies the order.
 */
public final class FailoverRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public FailoverRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> registry.supporting(request.method()));
    }
}
