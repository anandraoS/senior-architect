package com.senior.pocketbank.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring) of the request fingerprint used for idempotency. */
class IdempotencyHasherPlainTest {

    @Test
    void fingerprintIsSha256OfFromBarToBarAmount() throws Exception {
        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest("ACC-A|ACC-B|10000".getBytes(StandardCharsets.UTF_8)));
        assertEquals(expected, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 10000));
    }

    @Test
    void fingerprintIsSixtyFourLowercaseHexCharacters() {
        String hash = IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 1);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"), hash);
    }

    @Test
    void sameRequestGivesTheSameFingerprint() {
        assertEquals(IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500),
                IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500));
    }

    @Test
    void anyChangeOfTheRequestChangesTheFingerprint() {
        String base = IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 500);
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 501));
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-B", "ACC-A", 500), "direction matters");
        assertNotEquals(base, IdempotencyHasher.fingerprint("ACC-A", "ACC-C", 500));
    }
}
