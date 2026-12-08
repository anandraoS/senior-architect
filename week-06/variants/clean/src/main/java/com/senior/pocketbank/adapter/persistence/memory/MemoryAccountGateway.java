package com.senior.pocketbank.adapter.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.usecase.AccountGateway;

/**
 * Interface adapter (memory persistence): implements the use-case ring's {@link AccountGateway} over the in-memory state.
 * The "lock" of {@link #lockForUpdate} is the store's one global lock, already held by the surrounding unit of work, so
 * this method only has to return the rows in ascending id order, the same order the jdbc adapter locks them in.
 */
public final class MemoryAccountGateway implements AccountGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryAccountGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public List<Account> findAll() {
        return store.locked(state -> List.copyOf(state.accounts.values()));
    }

    @Override
    public Optional<Account> findById(String id) {
        return store.locked(state -> Optional.ofNullable(state.accounts.get(id)));
    }

    @Override
    public List<Account> lockForUpdate(String firstId, String secondId) {
        return store.locked(state -> {
            List<Account> found = new ArrayList<>(2);
            // Ascending id order, whatever the argument order (the contract of AccountGateway).
            String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
            String high = low.equals(firstId) ? secondId : firstId;
            Account lowAccount = state.accounts.get(low);
            if (lowAccount != null) {
                found.add(lowAccount);
            }
            if (!high.equals(low)) {
                Account highAccount = state.accounts.get(high);
                if (highAccount != null) {
                    found.add(highAccount);
                }
            }
            return found;
        });
    }

    @Override
    public void save(Account account) {
        store.locked(state -> state.accounts.put(account.id(), account));
    }
}
