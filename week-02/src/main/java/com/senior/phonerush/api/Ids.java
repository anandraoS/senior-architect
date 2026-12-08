package com.senior.phonerush.api;

import java.util.UUID;
import java.util.regex.Pattern;

/** Strict validation of every identifier that arrives from a client, before it reaches SQL or a log line. */
public final class Ids {

    private static final Pattern SHOPPER = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    private Ids() {
    }

    public static String shopper(String value) {
        return require(SHOPPER, value, "shopperId must be 1-32 characters of A-Z a-z 0-9 _ -");
    }

    public static String sku(String value) {
        return require(SKU, value, "sku must be 1-32 characters of A-Z a-z 0-9 -");
    }

    public static String idempotencyKey(String value) {
        if (value == null) {
            throw new ApiException(400, "invalid_request", "the Idempotency-Key header is required");
        }
        return require(KEY, value, "Idempotency-Key must be 8-64 characters of A-Z a-z 0-9 _ -");
    }

    public static UUID reservationId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_request", "reservation id must be a UUID");
        }
    }

    private static String require(Pattern pattern, String value, String message) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw new ApiException(400, "invalid_request", message);
        }
        return value;
    }
}
