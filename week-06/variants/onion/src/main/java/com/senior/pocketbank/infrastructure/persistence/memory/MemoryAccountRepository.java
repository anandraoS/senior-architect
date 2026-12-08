package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.repository.AccountRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link AccountRepository} over a map. Registered only when
 * {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryAccountRepository implements AccountRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryAccountRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public List<Account> findAll() {
        return store.locked(() -> List.copyOf(store.state().accounts.values()));
    }

    @Override
    public Optional<Account> findById(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().accounts.get(id)));
    }

    /**
     * Returns the existing accounts among the two ids, lowest id first. No row locks exist here: the unit of work already
     * holds the one global lock, which is stronger than any ordered row locking.
     */
    @Override
    public List<Account> lockForTransfer(String firstId, String secondId) {
        String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
        String high = low.equals(firstId) ? secondId : firstId;
        return store.locked(() -> {
            List<Account> found = new ArrayList<>(2);
            Account lowAccount = store.state().accounts.get(low);
            if (lowAccount != null) {
                found.add(lowAccount);
            }
            Account highAccount = store.state().accounts.get(high);
            if (highAccount != null && !high.equals(low)) {
                found.add(highAccount);
            }
            return found;
        });
    }

    @Override
    public void save(Account account) {
        store.locked(() -> store.state().accounts.put(account.id(), account));
    }
}
