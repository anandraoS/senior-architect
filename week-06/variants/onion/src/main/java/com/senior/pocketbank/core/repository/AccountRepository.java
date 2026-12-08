package com.senior.pocketbank.core.repository;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.core.model.Account;

/**
 * Domain-services ring: the persistence interface for accounts. The INTERFACE belongs to the inner ring, the
 * implementations (JDBC, memory) belong to the outer ring: that is the inversion at the heart of the onion.
 */
public interface AccountRepository {

    /**
     * All accounts.
     *
     * @return the accounts ordered by id
     */
    List<Account> findAll();

    /**
     * One account.
     *
     * @param id the account id, any text (an id that matches no account is simply absent)
     * @return the account, or empty
     */
    Optional<Account> findById(String id);

    /**
     * Reads and locks the two accounts of a transfer for the rest of the unit of work. Implementations lock in ASCENDING
     * id order whatever the argument order, so two opposite transfers can never wait for each other (no deadlock).
     *
     * @param firstId  one account id
     * @param secondId the other account id (different from the first)
     * @return the accounts that exist among the two, ordered by id (zero, one or two elements)
     */
    List<Account> lockForTransfer(String firstId, String secondId);

    /**
     * Stores the new state of an existing account (its balance).
     *
     * @param account the account to store
     */
    void save(Account account);
}
