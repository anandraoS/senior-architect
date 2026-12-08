package com.senior.pocketbank.model;

/**
 * Sum of the credits and debits of one account, read by the audit (architectural role: passive read model).
 *
 * @param accountId    the account
 * @param creditsMinor sum of its CREDIT lines
 * @param debitsMinor  sum of its DEBIT lines
 */
public record LedgerTotals(String accountId, long creditsMinor, long debitsMinor) {
}
