package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.Optional;

/**
 * Driven adapter (memory) implementing {@link TransferStorePort}: transfers by id and by idempotency key and the id
 * sequence, all inside the shared {@link MemoryStore} state so that the snapshot rollback covers them (the sequence too:
 * after a rollback the next id is the one that was never used).
 */
public final class MemoryTransferStoreAdapter implements TransferStorePort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryTransferStoreAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersById.get(id)));
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        return store.locked(() -> {
            MemoryState state = store.state();
            String id = state.transferIdByKey.get(key);
            return id == null ? Optional.<Transfer>empty() : Optional.ofNullable(state.transfersById.get(id));
        });
    }

    @Override
    public String nextTransferId() {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        state.sequence++;
        return TransferPolicy.formatTransferId(state.sequence);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        if (state.transferIdByKey.containsKey(transfer.idempotencyKey())) {
            throw new IllegalStateException("the idempotency key is already stored");
        }
        state.transfersById.put(transfer.id(), transfer);
        state.transferIdByKey.put(transfer.idempotencyKey(), transfer.id());
    }

    @Override
    public long countTransfers() {
        return store.locked(() -> (long) store.state().transfersById.size());
    }
}
