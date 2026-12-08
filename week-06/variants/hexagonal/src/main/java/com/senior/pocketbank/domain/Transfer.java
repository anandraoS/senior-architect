package com.senior.pocketbank.domain;

import java.time.Instant;

/**
 * Domain entity: a completed transfer. It also remembers the idempotency key and the fingerprint of the request that
 * created it, so a repeated request can be recognised as a replay (same fingerprint) or as a reuse of the key (another
 * fingerprint).
 *
 * @param id               transfer id, {@code TRF-} plus six digits
 * @param idempotencyKey   the client key that created the transfer
 * @param requestHash      SHA-256 of {@code from|to|amount} (see {@link TransferPolicy#requestHash})
 * @param fromAccount      debited account id
 * @param toAccount        credited account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record Transfer(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                       long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {
}
