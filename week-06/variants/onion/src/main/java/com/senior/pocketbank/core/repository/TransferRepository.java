package com.senior.pocketbank.core.repository;

import java.util.Optional;

import com.senior.pocketbank.core.model.Transfer;

/**
 * Domain-services ring: the persistence interface for transfers, including the idempotency lookup (the stored transfer IS
 * the idempotency record).
 */
public interface TransferRepository {

    /**
     * Finds the transfer stored for an idempotency key.
     *
     * @param idempotencyKey the client's key
     * @return the transfer, or empty when the key was never used successfully
     */
    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    /**
     * Finds a transfer by id.
     *
     * @param transferId the transfer id, any text
     * @return the transfer, or empty
     */
    Optional<Transfer> findById(String transferId);

    /**
     * Takes the next transfer id of the sequence ({@code TRF-000001}, ...). Only call it inside a unit of work.
     *
     * @return the new id
     */
    String nextTransferId();

    /**
     * Stores a new transfer.
     *
     * @param transfer the transfer
     * @throws DuplicateIdempotencyKeyException when another transfer already holds the same idempotency key (two
     *                                          concurrent requests with the same key: the loser must be answered as a replay)
     */
    void save(Transfer transfer);

    /**
     * Counts the stored transfers.
     *
     * @return the number of transfers
     */
    long count();
}
