package com.senior.pocketbank.entity;

import java.util.regex.Pattern;

/**
 * Entity ring: the formats of the identifiers the business talks about (account id, transfer id, idempotency key). They are
 * business rules, so they live in the innermost ring and every outer ring asks here instead of keeping its own regex.
 */
public final class Identifiers {

    private static final Pattern ACCOUNT_ID = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern TRANSFER_ID = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    private Identifiers() {
    }

    /**
     * Tells whether the text is a well-formed account id.
     *
     * @param value the candidate, may be null
     * @return true for 1 to 32 characters of letters, digits and dash
     */
    public static boolean isAccountId(String value) {
        return value != null && ACCOUNT_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a well-formed transfer id.
     *
     * @param value the candidate, may be null
     * @return true for {@code TRF-} followed by six digits
     */
    public static boolean isTransferId(String value) {
        return value != null && TRANSFER_ID.matcher(value).matches();
    }

    /**
     * Tells whether the text is a well-formed idempotency key.
     *
     * @param value the candidate, may be null
     * @return true for 8 to 64 characters of letters, digits, dot, underscore and dash
     */
    public static boolean isIdempotencyKey(String value) {
        return value != null && IDEMPOTENCY_KEY.matcher(value).matches();
    }
}
