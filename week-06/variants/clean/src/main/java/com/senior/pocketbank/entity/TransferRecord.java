package com.senior.pocketbank.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * Entity ring: a completed transfer as it is stored. It carries the balances after the transfer, so a replay of the same
 * idempotency key can answer with the SAME body without recomputing anything from later state.
 *
 * @param id               transfer id ({@code TRF-000001})
 * @param idempotencyKey   the key the client sent
 * @param requestHash      SHA-256 fingerprint of the request meaning, see {@link RequestFingerprint}
 * @param fromAccount      source account id
 * @param toAccount        destination account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor source balance after the transfer
 * @param toBalanceMinor   destination balance after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record TransferRecord(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                             long amountMinor, long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {

    /** Validates the invariants. */
    public TransferRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(requestHash, "requestHash");
        Objects.requireNonNull(fromAccount, "fromAccount");
        Objects.requireNonNull(toAccount, "toAccount");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Tells whether a new request has the same meaning as the one that created this transfer.
     *
     * @param otherRequestHash fingerprint of the new request
     * @return true for a replay, false for a key that is reused for something else
     */
    public boolean isSameRequest(String otherRequestHash) {
        return requestHash.equals(otherRequestHash);
    }
}
