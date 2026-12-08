package com.senior.pocketbank.api;

import java.util.regex.Pattern;

import com.senior.pocketbank.domain.TransferCommand;

/** Strict validation of every value that arrives from a client, before it reaches SQL or a log line. */
public final class Ids {

    public static final long MIN_AMOUNT_MINOR = 1L;
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private static final Pattern ACCOUNT = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    private Ids() {
    }

    public static String account(String value, String field) {
        if (value == null || !ACCOUNT.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", field + " must be 1-32 characters of A-Z a-z 0-9 -");
        }
        return value;
    }

    public static String idempotencyKey(String value) {
        if (value == null) {
            throw new ApiException(400, "invalid_request", "the Idempotency-Key header is required");
        }
        if (!KEY.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", "Idempotency-Key must be 8-64 characters of A-Z a-z 0-9 _ -");
        }
        return value;
    }

    /**
     * Validates header and body fields of a transfer request (shared by /transfers and /lab/transfers).
     * {@code amountMinor} arrives as the untyped JSON value (the request records declare it as {@code Object}) so that the JSON
     * mapper cannot silently coerce 500.9 to 500 or "50000" to 50000: only an Integer or a Long (a JSON integer number that fits
     * a long) is accepted; Double, BigDecimal, BigInteger, String, Boolean and anything else is a 400.
     */
    public static TransferCommand transferCommand(String idempotencyKey, String from, String to, Object amountMinor) {
        String key = idempotencyKey(idempotencyKey);
        if (from == null || to == null || amountMinor == null) {
            throw new ApiException(400, "invalid_request", "from, to and amountMinor are required");
        }
        String fromId = account(from, "from");
        String toId = account(to, "to");
        if (fromId.equals(toId)) {
            throw new ApiException(400, "invalid_request", "from and to must be different accounts");
        }
        long amount;
        if (amountMinor instanceof Integer i) {
            amount = i.longValue();
        } else if (amountMinor instanceof Long l) {
            amount = l.longValue();
        } else {
            throw new ApiException(400, "invalid_request", "amountMinor must be an integer number of minor units");
        }
        if (amount < MIN_AMOUNT_MINOR || amount > MAX_AMOUNT_MINOR) {
            throw new ApiException(400, "invalid_request",
                    "amountMinor must be " + MIN_AMOUNT_MINOR + ".." + MAX_AMOUNT_MINOR);
        }
        return new TransferCommand(key, fromId, toId, amount);
    }

    /**
     * Parses an optional integer query parameter: absent (null) gives the default; an empty, non-numeric or out-of-range value is a
     * 400 {@code invalid_request} (Spring's {@code defaultValue} would treat an empty string as absent).
     */
    public static int optionalInt(String raw, int defaultValue, int min, int max, String field) {
        if (raw == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request", field + " must be an integer " + min + ".." + max);
        }
        if (value < min || value > max) {
            throw new ApiException(400, "invalid_request", field + " must be " + min + ".." + max + " (default " + defaultValue + ")");
        }
        return value;
    }
}
