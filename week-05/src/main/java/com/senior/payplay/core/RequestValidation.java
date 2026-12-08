package com.senior.payplay.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Side-effect-free checks of the raw string inputs of the facade: identifiers, keys and limits, plus the
 * request fingerprint.
 *
 * <p>Principle: validate at the boundary, before anything is claimed, created or sent to a provider;
 * every failure carries the stable code of brief 3.1 (texts live in {@link Errors}).
 */
public final class RequestValidation {

    public static final Pattern PAYMENT_ID = Pattern.compile("^PAY-[0-9]{6}$");
    public static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");
    public static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    public static final Pattern EVENT_ID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    public static final long MIN_AMOUNT = 1L;
    public static final long MAX_AMOUNT = 10_000_000L;
    public static final long MAX_WAIT_MS = 5000L;
    public static final int MAX_REASON_LENGTH = 100;

    private RequestValidation() {
    }

    public static boolean matches(Pattern p, String value) {
        return value != null && p.matcher(value).matches();
    }

    public static void requireKey(String key) {
        if (!matches(IDEMPOTENCY_KEY, key)) {
            throw Errors.invalidIdempotencyKey();
        }
    }

    public static void requirePaymentId(String id) {
        if (!matches(PAYMENT_ID, id)) {
            throw Errors.invalidPaymentId();
        }
    }

    public static void requireOrderId(String id) {
        if (!matches(ORDER_ID, id)) {
            throw Errors.invalidOrderId();
        }
    }

    public static void requireWait(long waitMs) {
        if (waitMs < 0 || waitMs > MAX_WAIT_MS) {
            throw Errors.invalidWait();
        }
    }

    /** Amount range of a payment request (400 invalid_request); equality with the order total is checked later. */
    public static void requireAmountInRange(long amount) {
        if (amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
            // Same text as PaymentRequest.Builder.build(); the range check must come before the method check here.
            throw Errors.invalidRequest("amount must be between " + MIN_AMOUNT + " and " + MAX_AMOUNT);
        }
    }

    public static void requireRefundAmount(Long amount) {
        if (amount == null || amount < MIN_AMOUNT) {
            throw Errors.invalidRefundAmount();
        }
    }

    public static void requireReason(String reason) {
        if (reason == null || reason.isEmpty() || reason.length() > MAX_REASON_LENGTH) {
            throw Errors.invalidRequest("reason must be 1 to " + MAX_REASON_LENGTH + " characters");
        }
    }

    /** SHA-256 hex of the parts joined with '|': equal requests give equal fingerprints (null counts as empty). */
    public static String fingerprint(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(parts[i] == null ? "" : parts[i]);
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
