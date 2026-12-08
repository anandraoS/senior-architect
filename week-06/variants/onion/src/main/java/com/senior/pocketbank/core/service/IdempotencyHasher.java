package com.senior.pocketbank.core.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Domain service: the fingerprint of a transfer request. Two requests are "the same request" when their fingerprints are
 * equal, whatever their JSON text looked like (field order, whitespace). Used to tell a replay from a reuse of a key.
 */
public final class IdempotencyHasher {

    private IdempotencyHasher() {
    }

    /**
     * Fingerprints a request.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @return lowercase hex SHA-256 of {@code from|to|amount} in UTF-8 (64 characters)
     */
    public static String fingerprint(String fromAccount, String toAccount, long amountMinor) {
        String canonical = fromAccount + "|" + toAccount + "|" + amountMinor;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required of every Java platform; this cannot happen on a conforming JDK.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
