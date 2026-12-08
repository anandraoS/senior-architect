package com.senior.pocketbank.entity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Entity ring: the meaning of a transfer request as a SHA-256 fingerprint of {@code from|to|amount}. The idempotency rule
 * compares fingerprints, not request text, so reordered JSON fields or extra whitespace still count as the same request.
 */
public final class RequestFingerprint {

    private RequestFingerprint() {
    }

    /**
     * Computes the fingerprint.
     *
     * @param fromAccount source id
     * @param toAccount   destination id
     * @param amountMinor amount in minor units
     * @return 64 lower-case hexadecimal characters
     */
    public static String of(String fromAccount, String toAccount, long amountMinor) {
        String text = fromAccount + "|" + toAccount + "|" + amountMinor;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory in every Java runtime; reaching this line means a broken installation.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
