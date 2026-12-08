package com.senior.pocketbank.usecase;

import java.util.Optional;

import com.senior.pocketbank.entity.TransferRecord;

/**
 * Use-case ring, gateway port: how the use cases store and find transfers (including the idempotency key and the request
 * fingerprint that travel with each transfer).
 */
public interface TransferGateway {

    /**
     * Finds the transfer that was stored under an idempotency key.
     *
     * @param idempotencyKey the key
     * @return the transfer, empty when the key is unknown
     */
    Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey);

    /**
     * Finds a transfer by id.
     *
     * @param id the transfer id
     * @return the transfer, empty when unknown
     */
    Optional<TransferRecord> findById(String id);

    /**
     * Issues the next transfer id ({@code TRF-000001}, {@code TRF-000002}, ...).
     *
     * @return a fresh id
     */
    String nextId();

    /**
     * Stores a transfer.
     *
     * @param transfer the transfer
     * @throws DuplicateIdempotencyKeyException when another transfer already holds the same idempotency key
     */
    void insert(TransferRecord transfer);

    /**
     * Counts the stored transfers.
     *
     * @return the number of transfers
     */
    long countTransfers();
}
