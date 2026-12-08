package com.senior.pocketbank.model;

/**
 * Anemic account entity (architectural role: passive data of the model package; the rules live in the service layer).
 *
 * @param id           account id, matches {@link Ids#isAccountId(String)}
 * @param holder       account holder name (fictional)
 * @param balanceMinor current balance in minor units (1 INR = 100 minor units), never negative
 * @param openingMinor opening balance in minor units, used by the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {
}
