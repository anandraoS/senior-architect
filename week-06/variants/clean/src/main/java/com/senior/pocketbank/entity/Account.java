package com.senior.pocketbank.entity;

import java.util.Objects;

/**
 * Entity ring: a bank account. Immutable: {@link #debit} and {@link #credit} return the new state, so a rule can be
 * evaluated without touching storage. The balance can never be negative; that invariant is enforced here, not by a caller.
 *
 * @param id           account id (see {@link Identifiers#isAccountId})
 * @param holder       account holder, fictional
 * @param balanceMinor current balance in minor units (1 INR = 100), never negative
 * @param openingMinor opening balance in minor units, the starting point of the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /** Validates the invariants. */
    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(holder, "holder");
        if (balanceMinor < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        if (openingMinor < 0) {
            throw new IllegalArgumentException("opening balance must not be negative");
        }
    }

    /**
     * Removes money.
     *
     * @param amountMinor positive amount in minor units
     * @return the account with the lower balance
     * @throws InsufficientFundsException when the balance is below the amount (an amount equal to the balance is allowed)
     */
    public Account debit(long amountMinor) {
        requirePositive(amountMinor);
        if (amountMinor > balanceMinor) {
            throw new InsufficientFundsException();
        }
        return new Account(id, holder, balanceMinor - amountMinor, openingMinor);
    }

    /**
     * Adds money.
     *
     * @param amountMinor positive amount in minor units
     * @return the account with the higher balance
     */
    public Account credit(long amountMinor) {
        requirePositive(amountMinor);
        return new Account(id, holder, Math.addExact(balanceMinor, amountMinor), openingMinor);
    }

    private static void requirePositive(long amountMinor) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }
}
