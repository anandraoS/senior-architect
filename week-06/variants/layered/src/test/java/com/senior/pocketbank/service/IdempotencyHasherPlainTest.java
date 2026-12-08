package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of {@link IdempotencyHasher}: no Spring context, no database, no framework import in this file.
 *
 * <p>Honest scope for the layered variant: this is one of the few business pieces that can be tested this way. The
 * transfer rules live in {@code TransferService}, which cannot be created without a {@code JdbcClient}; they are tested
 * against a real database in {@code TransferServiceJdbcAdapterTest} (skipped without {@code PB_DB_PASSWORD}) and by the
 * shared contract suite.
 */
class IdempotencyHasherPlainTest {

    @Test
    void sha256OfAbcMatchesTheKnownVector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                IdempotencyHasher.sha256Hex("abc"));
    }

    @Test
    void sha256OfTheEmptyTextMatchesTheKnownVector() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                IdempotencyHasher.sha256Hex(""));
    }

    @Test
    void requestHashIsTheSha256OfFromToAmountJoinedByPipes() throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String expected = HexFormat.of().formatHex(digest.digest("ACC-A|ACC-B|10000".getBytes(StandardCharsets.UTF_8)));
        assertEquals(expected, IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L));
    }

    @Test
    void requestHashIs64LowerCaseHexCharactersAndStable() {
        String first = IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L);
        assertTrue(first.matches("[0-9a-f]{64}"), "64 lower-case hex characters but was " + first);
        assertEquals(first, IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L), "the same request gives the same hash");
    }

    @Test
    void anyDifferenceInTheRequestChangesTheHash() {
        String base = IdempotencyHasher.hash("ACC-A", "ACC-B", 10000L);
        assertNotEquals(base, IdempotencyHasher.hash("ACC-A", "ACC-B", 10001L), "amount");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-B", "ACC-A", 10000L), "direction");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-A", "ACC-C", 10000L), "destination");
        assertNotEquals(base, IdempotencyHasher.hash("ACC-C", "ACC-B", 10000L), "source");
    }
}
