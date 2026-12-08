package com.senior.pocketbank.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Fingerprint of a transfer request (architectural role: plain static helper of the service layer, no framework, no
 * database: the one business piece here that is trivially unit-testable). Two requests are "the same" for the
 * idempotency check when the SHA-256 of {@code from|to|amount} is equal, so the key's meaning does not depend on the
 * JSON text (field order, whitespace).
 */
public final class IdempotencyHasher {

    private IdempotencyHasher() {
    }

    /**
     * The request fingerprint.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @return 64 lower-case hexadecimal characters
     */
    public static String hash(String fromAccount, String toAccount, long amountMinor) {
        return sha256Hex(fromAccount + "|" + toAccount + "|" + amountMinor);
    }

    /**
     * SHA-256 of the UTF-8 bytes of a text, as lower-case hexadecimal.
     *
     * @param text the text
     * @return 64 hexadecimal characters
     */
    public static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory in every Java platform implementation.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
