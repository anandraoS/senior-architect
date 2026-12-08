package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Transfer;

import java.util.Optional;

/** Output port (driven side): the store of completed transfers and their idempotency keys. */
public interface TransferStorePort {

    /**
     * One transfer by id; an id of any format is allowed (a malformed id is just not found).
     *
     * @param id the id
     * @return the transfer, empty when absent
     */
    Optional<Transfer> findTransfer(String id);

    /**
     * The transfer created with an idempotency key.
     *
     * @param key the key
     * @return the transfer, empty when the key was never used successfully
     */
    Optional<Transfer> findByIdempotencyKey(String key);

    /**
     * Reserves the next transfer id ({@code TRF-000001}, ...). Must be called inside the unit of work.
     *
     * @return the id
     */
    String nextTransferId();

    /**
     * Stores a new transfer together with its idempotency key.
     *
     * @param transfer the transfer
     * @throws IdempotencyRaceException when a concurrent request stored the same key first (database adapters)
     */
    void saveTransfer(Transfer transfer);

    /**
     * Number of stored transfers.
     *
     * @return the count
     */
    long countTransfers();
}
