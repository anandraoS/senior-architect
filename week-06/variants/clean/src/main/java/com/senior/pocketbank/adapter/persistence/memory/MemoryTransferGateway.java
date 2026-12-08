package com.senior.pocketbank.adapter.persistence.memory;

import java.util.Locale;
import java.util.Optional;

import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.usecase.TransferGateway;

/**
 * Interface adapter (memory persistence): implements {@link TransferGateway}. Transfers are kept by id and by idempotency
 * key; the id sequence lives in the snapshot, so a rolled-back transfer gives its number back.
 */
public final class MemoryTransferGateway implements TransferGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryTransferGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey) {
        return store.locked(state -> Optional.ofNullable(state.transfersByKey.get(idempotencyKey)));
    }

    @Override
    public Optional<TransferRecord> findById(String id) {
        return store.locked(state -> Optional.ofNullable(state.transfersById.get(id)));
    }

    @Override
    public String nextId() {
        return store.locked(state -> {
            state.sequence++;
            return String.format(Locale.ROOT, "TRF-%06d", state.sequence);
        });
    }

    @Override
    public void insert(TransferRecord transfer) {
        store.locked(state -> {
            if (state.transfersByKey.containsKey(transfer.idempotencyKey())) {
                throw new DuplicateIdempotencyKeyException(new IllegalStateException("key already in the in-memory index"));
            }
            state.transfersById.put(transfer.id(), transfer);
            state.transfersByKey.put(transfer.idempotencyKey(), transfer);
            return null;
        });
    }

    @Override
    public long countTransfers() {
        return store.locked(state -> (long) state.transfersById.size());
    }
}
