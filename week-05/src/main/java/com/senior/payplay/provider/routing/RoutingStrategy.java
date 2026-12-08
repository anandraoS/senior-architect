package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;

import java.util.List;

/**
 * Strategy: decides which providers may serve a payment and in which order. The core iterates the answer and never
 * knows which rule produced it.
 */
public interface RoutingStrategy {

    /**
     * Ordered candidates, possibly empty. With a provider hint the answer is always the hinted provider alone (or empty
     * when no such provider is registered).
     */
    List<PaymentProvider> route(RoutingRequest request);
}
