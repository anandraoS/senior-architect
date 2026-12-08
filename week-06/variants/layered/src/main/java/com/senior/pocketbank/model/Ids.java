package com.senior.pocketbank.model;

import java.util.regex.Pattern;

/**
 * The id formats of the contract (architectural role: passive helper of the model package, free of any framework).
 * Every check uses {@code matches()}, so the anchors in the patterns are belt and braces and a trailing newline can
 * never slip through.
 */
public final class Ids {

    private static final Pattern ACCOUNT = Pattern.compile("^[A-Za-z0-9-]{1,32}$");
    private static final Pattern TRANSFER = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    private Ids() {
    }

    /** True when the text is a well-formed account id. */
    public static boolean isAccountId(String text) {
        return text != null && ACCOUNT.matcher(text).matches();
    }

    /** True when the text is a well-formed transfer id. */
    public static boolean isTransferId(String text) {
        return text != null && TRANSFER.matcher(text).matches();
    }

    /** True when the text is a well-formed idempotency key. */
    public static boolean isIdempotencyKey(String text) {
        return text != null && IDEMPOTENCY_KEY.matcher(text).matches();
    }
}
