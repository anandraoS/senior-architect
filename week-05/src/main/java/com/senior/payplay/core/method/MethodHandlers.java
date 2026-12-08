package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Lookup of the handler of a payment method.
 *
 * <p>Pattern: Strategy registry. A new method is one handler class plus one line here; the
 * orchestration in {@code PaymentService} never switches on the method.
 */
public final class MethodHandlers {

    private final Map<PaymentMethod, MethodHandler> handlers = new EnumMap<>(PaymentMethod.class);

    public MethodHandlers() {
        register(new CardHandler());
        register(new UpiHandler());
        register(new WalletHandler());
    }

    private void register(MethodHandler h) {
        handlers.put(h.method(), h);
    }

    public MethodHandler of(PaymentMethod m) {
        Objects.requireNonNull(m, "method");
        MethodHandler h = handlers.get(m);
        if (h == null) {
            throw new IllegalArgumentException("no handler for " + m);
        }
        return h;
    }
}
