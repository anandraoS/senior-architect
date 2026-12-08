package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Account;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Output port (driven side): reading accounts. Implemented by the persistence adapters. */
public interface LoadAccountsPort {

    /**
     * One account by id; an id of any format is allowed (a malformed id is just not found).
     *
     * @param id the id
     * @return the account, empty when absent
     */
    Optional<Account> findAccount(String id);

    /**
     * All accounts ordered by id.
     *
     * @return the accounts
     */
    List<Account> findAllAccounts();

    /**
     * Loads the two accounts of a transfer and LOCKS them until the surrounding unit of work ends. The adapter locks in
     * ASCENDING id order whatever the argument order (so opposite concurrent transfers cannot deadlock) and returns the
     * accounts in that order. An account that does not exist is simply missing from the map.
     *
     * @param firstId  one account id
     * @param secondId the other account id
     * @return the existing accounts by id, ascending
     */
    Map<String, Account> loadPairForUpdate(String firstId, String secondId);
}
