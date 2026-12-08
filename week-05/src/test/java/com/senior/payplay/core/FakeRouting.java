package com.senior.payplay.core;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.RoutingStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written routing Strategy for the core tests: candidates are the capable providers in the order the
 * test gave them, either only the first (BY_METHOD-like) or all of them (FAILOVER-like). A hint always
 * routes to the hinted provider alone, as the contract demands.
 */
final class FakeRouting implements RoutingStrategy {

    private final List<PaymentProvider> providers;
    private volatile boolean failover;

    FakeRouting(List<PaymentProvider> providers, boolean failover) {
        this.providers = List.copyOf(providers);
        this.failover = failover;
    }

    void failover(boolean on) {
        this.failover = on;
    }

    @Override
    public List<PaymentProvider> route(RoutingRequest r) {
        List<PaymentProvider> out = new ArrayList<>();
        if (r.providerHint().isPresent()) {
            for (PaymentProvider p : providers) {
                if (p.name().equals(r.providerHint().get())) {
                    out.add(p);
                }
            }
            return out;
        }
        for (PaymentProvider p : providers) {
            if (p.capabilities().methods().contains(r.method())) {
                out.add(p);
                if (!failover) {
                    break;
                }
            }
        }
        return out;
    }
}
