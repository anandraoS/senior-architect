package com.senior.payplay.provider.routing;

import com.senior.payplay.domain.PaymentMethod;

import java.util.Objects;
import java.util.Optional;

/** What a routing strategy needs to know: the payment method, the amount (minor units) and an optional provider hint. */
public record RoutingRequest(PaymentMethod method, long amount, Optional<String> providerHint) {

    public RoutingRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(providerHint, "providerHint");
    }
}
