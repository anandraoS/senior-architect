package com.senior.phonerush.service;

import java.util.UUID;

import com.senior.phonerush.api.ApiException;

/**
 * A deterministic stand-in for a payment provider. It touches no network and no database, and it is called OUTSIDE any
 * transaction: holding a database connection while waiting for a payment provider is a classic way to exhaust a pool.
 * {@code SIMULATED_OK} authorises, {@code SIMULATED_DECLINE} declines; anything else is a client error.
 */
public final class SimulatedPayment {

    public static final String OK = "SIMULATED_OK";
    public static final String DECLINE = "SIMULATED_DECLINE";

    private SimulatedPayment() {
    }

    /** Returns the simulated payment reference, or throws 402 {@code payment_declined} / 400 for an unknown method. */
    public static String authorise(String method, UUID reservationId) {
        if (OK.equals(method)) {
            return "SIM-" + reservationId.toString().substring(0, 8);
        }
        if (DECLINE.equals(method)) {
            throw new ApiException(402, "payment_declined", "the simulated payment was declined");
        }
        throw new ApiException(400, "invalid_request", "paymentMethod must be SIMULATED_OK or SIMULATED_DECLINE");
    }
}
