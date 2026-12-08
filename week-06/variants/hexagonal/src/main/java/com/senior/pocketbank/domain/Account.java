package com.senior.pocketbank.domain;

/**
 * Domain entity: one bank account. Money is a bare {@code long} of minor units (1 INR = 100 units), never a double.
 * The record is immutable; a balance change produces a new value through {@link #withBalance(long)}, and the rules that
 * decide whether a change is allowed live in {@link TransferPolicy}.
 *
 * @param id           account id, matches {@code ^[A-Za-z0-9-]{1,32}$}
 * @param holder       holder name (fictional)
 * @param balanceMinor current balance in minor units, never negative
 * @param openingMinor balance at the start; the audit checks {@code opening + credits - debits == balance}
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /**
     * Returns a copy with another balance.
     *
     * @param newBalanceMinor the new balance in minor units
     * @return the changed copy
     */
    public Account withBalance(long newBalanceMinor) {
        return new Account(id, holder, newBalanceMinor, openingMinor);
    }
}
