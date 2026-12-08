package com.senior.pocketbank.application;

import java.util.Objects;

/**
 * Application ring DTO: the request to move money. The web adapter fills it from HTTP; nothing here is HTTP-specific.
 *
 * @param idempotencyKey the raw Idempotency-Key header value, or null when the header was absent
 * @param fromAccount    debited account id
 * @param toAccount      credited account id
 * @param amountMinor    amount in minor units
 */
public record TransferCommand(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {

    /** Both account ids are required (the key may be null: its absence is a business answer, not a programming error). */
    public TransferCommand {
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
    }
}
