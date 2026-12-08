package com.senior.pocketbank.core.model;

import java.util.regex.Pattern;

/**
 * Domain model (centre ring): a bank account with its balance in minor units (1 INR = 100 minor units).
 *
 * <p>The record is immutable: "changing" a balance produces a new {@code Account}. It refuses to exist in an invalid state
 * (negative balance, malformed id), so a rule violation can never be persisted by accident. It knows nothing about
 * persistence, transactions or HTTP.
 *
 * @param id           account id, {@code ^[A-Za-z0-9-]{1,32}$}
 * @param holder       account holder name (fictional)
 * @param balanceMinor current balance in minor units, never negative
 * @param openingMinor opening balance in minor units, the baseline of the audit
 */
public record Account(String id, String holder, long balanceMinor, long openingMinor) {

    /** The only currency of the lab. */
    public static final String CURRENCY = "INR";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9-]{1,32}$");

    /** Validates the invariants. */
    public Account {
        if (!isValidId(id)) {
            throw new IllegalArgumentException("account id does not match the account id pattern");
        }
        if (holder == null || holder.isBlank()) {
            throw new IllegalArgumentException("holder must not be blank");
        }
        if (balanceMinor < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        if (openingMinor < 0) {
            throw new IllegalArgumentException("opening balance must not be negative");
        }
    }

    /**
     * Tells whether a text is a well-formed account id.
     *
     * @param candidate any text, may be null
     * @return true when it matches {@code ^[A-Za-z0-9-]{1,32}$}
     */
    public static boolean isValidId(String candidate) {
        return candidate != null && ID_PATTERN.matcher(candidate).matches();
    }

    /**
     * Returns a copy with another balance.
     *
     * @param newBalanceMinor the new balance, not negative
     * @return the new account value
     */
    public Account withBalance(long newBalanceMinor) {
        return new Account(id, holder, newBalanceMinor, openingMinor);
    }
}
