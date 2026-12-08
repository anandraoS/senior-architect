package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.Account;

/**
 * Use-case ring, response model of an account read. The currency is not part of it: it is a constant of the presentation.
 *
 * @param id           account id
 * @param holder       account holder
 * @param balanceMinor balance in minor units
 */
public record AccountResponse(String id, String holder, long balanceMinor) {

    /**
     * Maps an entity to its response model.
     *
     * @param account the entity
     * @return the response model
     */
    public static AccountResponse from(Account account) {
        return new AccountResponse(account.id(), account.holder(), account.balanceMinor());
    }
}
