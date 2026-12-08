package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Objects;

/**
 * Strategy LOWEST_FEE: one candidate, the capable provider whose fee policy gives the lowest fee for the amount. The
 * registry lists providers ascending by name and only a strictly lower fee replaces the current choice, so ties go to the
 * first name.
 */
public final class LowestFeeRouting implements RoutingStrategy {

    private final ProviderRegistry registry;

    public LowestFeeRouting(ProviderRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest request) {
        return RoutingSupport.hinted(registry, request).orElseGet(() -> cheapest(request));
    }

    private List<PaymentProvider> cheapest(RoutingRequest request) {
        PaymentProvider best = null;
        long bestFee = Long.MAX_VALUE;
        for (PaymentProvider candidate : registry.supporting(request.method())) {
            long fee = candidate.capabilities().fee().feeFor(request.amount());
            if (best == null || fee < bestFee) {
                best = candidate;
                bestFee = fee;
            }
        }
        return best == null ? List.of() : List.of(best);
    }
}
