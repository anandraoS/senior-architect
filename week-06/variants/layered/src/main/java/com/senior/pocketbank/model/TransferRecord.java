package com.senior.pocketbank.model;

import java.time.Instant;

/**
 * A stored, completed transfer (architectural role: anemic entity). It carries the idempotency key and the request
 * hash so that a replay can be answered from this one row, and the two balances after the transfer so that the stored
 * body can be rebuilt exactly.
 *
 * @param id                 transfer id, {@code TRF-} plus six digits
 * @param idempotencyKey     the client's key
 * @param requestHash        SHA-256 of {@code from|to|amount} (see the service's IdempotencyHasher)
 * @param fromAccount        debited account
 * @param toAccount          credited account
 * @param amountMinor        amount in minor units
 * @param fromBalanceMinor   balance of the debited account after the transfer
 * @param toBalanceMinor     balance of the credited account after the transfer
 * @param createdAt          creation time, truncated to seconds
 */
public record TransferRecord(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                             long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {
}
