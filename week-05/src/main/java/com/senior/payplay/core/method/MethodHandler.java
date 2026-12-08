package com.senior.payplay.core.method;

import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;

/**
 * What the gateway itself knows about one payment method: which instruments are well formed and how an
 * instrument is shown after payment.
 *
 * <p>Pattern: Strategy (one handler per method, chosen through {@link MethodHandlers}); principles:
 * Open/Closed (a new method adds a handler, the orchestration does not change) and Information Expert
 * (the handler owns the grammar of its instrument).
 */
public interface MethodHandler {

    PaymentMethod method();

    /** @throws PayPlayException 400 {@code invalid_instrument}; the message never contains the instrument */
    void validate(String instrument);

    /** Masked form safe to store and return; only call it for an instrument that passed {@link #validate}. */
    String mask(String instrument);
}
