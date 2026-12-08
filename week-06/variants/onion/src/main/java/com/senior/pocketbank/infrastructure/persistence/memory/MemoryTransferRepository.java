package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.TransferRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link TransferRepository} over two maps (by id and by
 * idempotency key). The sequence counter lives in the snapshotted state, so a rolled-back transfer gives its number back.
 * Registered only when {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryTransferRepository implements TransferRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryTransferRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String idempotencyKey) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersByKey.get(idempotencyKey)));
    }

    @Override
    public Optional<Transfer> findById(String transferId) {
        return store.locked(() -> Optional.ofNullable(store.state().transfersById.get(transferId)));
    }

    @Override
    public String nextTransferId() {
        return store.locked(() -> Transfer.idFor(++store.state().sequence));
    }

    @Override
    public void save(Transfer transfer) {
        store.locked(() -> {
            MemoryState state = store.state();
            if (state.transfersByKey.containsKey(transfer.idempotencyKey())) {
                throw new DuplicateIdempotencyKeyException();
            }
            state.transfersById.put(transfer.id(), transfer);
            state.transfersByKey.put(transfer.idempotencyKey(), transfer);
            return null;
        });
    }

    @Override
    public long count() {
        return store.locked(() -> (long) store.state().transfersById.size());
    }
}
