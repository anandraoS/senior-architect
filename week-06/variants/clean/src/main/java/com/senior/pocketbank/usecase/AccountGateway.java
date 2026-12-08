package com.senior.pocketbank.usecase;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;

/**
 * Use-case ring, gateway port: how the use cases read and change accounts. Implemented by a persistence adapter (jdbc or
 * memory) in an outer ring; the use cases only see this interface and the {@link Account} entity.
 */
public interface AccountGateway {

    /**
     * All accounts.
     *
     * @return the accounts ascending by id
     */
    List<Account> findAll();

    /**
     * One account.
     *
     * @param id the account id
     * @return the account, empty when it does not exist
     */
    Optional<Account> findById(String id);

    /**
     * Loads the named accounts and holds them against concurrent transfers until the surrounding {@link TransactionBoundary}
     * ends. Implementations MUST acquire the locks in ASCENDING account id order, whatever the argument order, so that two
     * opposite transfers can never deadlock (ADR-008).
     *
     * @param firstId  one account id
     * @param secondId the other account id
     * @return the accounts that exist among the two, ascending by id
     */
    List<Account> lockForUpdate(String firstId, String secondId);

    /**
     * Stores the new balance of an account that was loaded by {@link #lockForUpdate}.
     *
     * @param account the account with its new balance
     */
    void save(Account account);
}
