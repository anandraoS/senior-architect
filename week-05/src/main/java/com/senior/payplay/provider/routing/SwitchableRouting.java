package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Strategy of strategies: delegates to the strategy of the current {@link RoutingMode}, which can be changed while the
 * application runs (lab endpoint). The mode is one volatile reference read once per routing decision, so a concurrent
 * switch never yields a mixture of two strategies; all three strategies are immutable and created up front.
 */
public final class SwitchableRouting implements RoutingStrategy {

    private final Map<RoutingMode, RoutingStrategy> strategies = new EnumMap<>(RoutingMode.class);
    private volatile RoutingMode mode;

    public SwitchableRouting(ProviderRegistry registry, RoutingMode initial) {
        Objects.requireNonNull(registry, "registry");
        this.mode = Objects.requireNonNull(initial, "initial");
        strategies.put(RoutingMode.BY_METHOD, new ByMethodRouting(registry));
        strategies.put(RoutingMode.FAILOVER, new FailoverRouting(registry));
        strategies.put(RoutingMode.LOWEST_FEE, new LowestFeeRouting(registry));
    }

    public void setMode(RoutingMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public RoutingMode mode() {
        return mode;
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        RoutingMode current = mode; // read once
        return strategies.get(current).route(request);
    }
}
