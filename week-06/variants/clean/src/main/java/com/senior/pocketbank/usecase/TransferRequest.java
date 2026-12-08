package com.senior.pocketbank.usecase;

import java.util.Objects;

/**
 * Use-case ring, request model of {@link TransferMoney}: plain data, no HTTP types. The web adapter has already checked the
 * SHAPE (types, required fields); the use case judges the VALUES.
 *
 * @param idempotencyKey the client's key (format not yet checked)
 * @param fromAccount    source account id (format not yet checked)
 * @param toAccount      destination account id (format not yet checked)
 * @param amountMinor    amount in minor units (range not yet checked)
 */
public record TransferRequest(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {

    /** Rejects missing parts early; an adapter must never hand over a null. */
    public TransferRequest {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
    }
}
