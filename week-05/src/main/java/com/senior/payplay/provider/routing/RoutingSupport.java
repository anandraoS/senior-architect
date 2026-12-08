package com.senior.payplay.provider.routing;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.List;
import java.util.Optional;

/** The rule every strategy shares: a provider hint wins (package private, one place instead of three copies). */
final class RoutingSupport {

    private RoutingSupport() {
    }

    /** Present when the request carries a non-blank hint: the hinted provider alone, or an empty list when unknown. */
    static Optional<List<PaymentProvider>> hinted(ProviderRegistry registry, RoutingRequest request) {
        Optional<String> hint = request.providerHint().filter(h -> !h.isBlank());
        if (hint.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(registry.find(hint.get()).map(List::of).orElse(List.of()));
    }
}
