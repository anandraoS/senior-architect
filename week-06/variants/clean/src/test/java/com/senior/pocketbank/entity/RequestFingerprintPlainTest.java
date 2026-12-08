package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plain test of {@link RequestFingerprint} and of {@link TransferRecord#isSameRequest}. No Spring. */
class RequestFingerprintPlainTest {

    @Test
    void fingerprintIsSixtyFourLowerCaseHexCharacters() {
        String hash = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("^[0-9a-f]{64}$"), hash);
    }

    @Test
    void sameMeaningGivesTheSameFingerprint() {
        assertEquals(RequestFingerprint.of("ACC-A", "ACC-B", 10_000L), RequestFingerprint.of("ACC-A", "ACC-B", 10_000L));
    }

    @Test
    void anyDifferenceInSourceDestinationOrAmountChangesTheFingerprint() {
        String base = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        assertNotEquals(base, RequestFingerprint.of("ACC-B", "ACC-A", 10_000L));
        assertNotEquals(base, RequestFingerprint.of("ACC-A", "ACC-C", 10_000L));
        assertNotEquals(base, RequestFingerprint.of("ACC-A", "ACC-B", 10_001L));
    }

    @Test
    void storedTransferTellsReplayFromReuse() {
        String hash = RequestFingerprint.of("ACC-A", "ACC-B", 10_000L);
        TransferRecord record = new TransferRecord("TRF-000001", "key-0001-ok", hash, "ACC-A", "ACC-B", 10_000L, 90_000L,
                110_000L, java.time.Instant.parse("2026-01-01T00:00:00Z"));
        assertTrue(record.isSameRequest(RequestFingerprint.of("ACC-A", "ACC-B", 10_000L)));
        assertFalse(record.isSameRequest(RequestFingerprint.of("ACC-A", "ACC-B", 5_000L)));
    }
}
