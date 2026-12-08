package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.domain.Account;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Driven adapter (memory) implementing {@link LoadAccountsPort} and {@link SaveAccountsPort} over the shared
 * {@link MemoryStore}. The pair is returned in ascending id order, the same contract as the database adapter's ordered
 * {@code FOR UPDATE}; the "lock" is the store's global lock held by the surrounding unit of work.
 */
public final class MemoryAccountAdapter implements LoadAccountsPort, SaveAccountsPort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryAccountAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public Optional<Account> findAccount(String id) {
        return store.locked(() -> Optional.ofNullable(store.state().accounts.get(id)));
    }

    @Override
    public List<Account> findAllAccounts() {
        return store.locked(() -> new ArrayList<>(store.state().accounts.values()));
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        store.requireUnitOfWork();
        String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
        String high = firstId.compareTo(secondId) <= 0 ? secondId : firstId;
        Map<String, Account> pair = new LinkedHashMap<>();
        Account lowAccount = store.state().accounts.get(low);
        if (lowAccount != null) {
            pair.put(low, lowAccount);
        }
        Account highAccount = store.state().accounts.get(high);
        if (highAccount != null) {
            pair.put(high, highAccount);
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        store.requireUnitOfWork();
        MemoryState state = store.state();
        if (!state.accounts.containsKey(account.id())) {
            throw new IllegalStateException("cannot save an account that does not exist");
        }
        state.accounts.put(account.id(), account);
    }
}
