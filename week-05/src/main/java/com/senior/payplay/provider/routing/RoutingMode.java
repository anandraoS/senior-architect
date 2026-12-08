package com.senior.payplay.provider.routing;

import java.util.Optional;

/** The selectable routing strategies (switchable at runtime by the lab endpoint). */
public enum RoutingMode {
    /** One candidate: the first capable provider, ascending by name. */
    BY_METHOD,
    /** Every capable provider, ascending by name: the core tries them in order while nothing was processed. */
    FAILOVER,
    /** One candidate: the capable provider with the lowest fee for the amount (ties by name). */
    LOWEST_FEE;

    /** Exact upper-case name only; anything else is empty. */
    public static Optional<RoutingMode> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (RoutingMode mode : values()) {
            if (mode.name().equals(s)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
