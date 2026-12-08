package com.senior.payplay.domain;

import java.util.Optional;

/**
 * How the shopper pays. The set is closed on purpose: every method has exactly one handler in the core
 * (Strategy, see {@code core.method}) and at least one provider that supports it.
 *
 * <p>Principle: parse, do not guess. {@link #parse(String)} accepts only the exact upper-case name, so a
 * request body with {@code "card"} or {@code " CARD"} is an input error, not a silently normalised value.
 */
public enum PaymentMethod {
    CARD, UPI, WALLET;

    /** Exact upper-case name only; null, blank, lower-case and padded values give an empty result. */
    public static Optional<PaymentMethod> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (PaymentMethod m : values()) {
            if (m.name().equals(s)) {
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }
}
