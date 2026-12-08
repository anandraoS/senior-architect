package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.SameAccountException;

/**
 * Plain tests of the static request rules {@link TransferService#validate} and of the id formats in {@link Ids}: no Spring
 * context, no database, no framework import in this file.
 *
 * <p>Honest scope for the layered variant: only the STATIC part of {@code TransferService} is plain. The class itself
 * needs a {@code JdbcClient} behind its repositories (no interfaces, no in-memory fake is possible without changing the
 * architecture), so the lock order, funds check, idempotency lookup and rollback are tested in
 * {@code TransferServiceJdbcAdapterTest} against a real database and by the shared contract suite.
 */
class TransferValidationPlainTest {

    @Test
    void amountBoundariesAreInclusive() {
        assertDoesNotThrow(() -> TransferService.validate("ACC-A", "ACC-B", 1L));
        assertDoesNotThrow(() -> TransferService.validate("ACC-A", "ACC-B", 100_000_000L));
    }

    @Test
    void amountOutsideTheRangeIsInvalid() {
        for (long amount : new long[] {0L, -1L, 100_000_001L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertThrows(InvalidAmountException.class, () -> TransferService.validate("ACC-A", "ACC-B", amount),
                    "amount " + amount);
        }
    }

    @Test
    void sameAccountIsRejected() {
        assertThrows(SameAccountException.class, () -> TransferService.validate("ACC-A", "ACC-A", 100L));
    }

    @Test
    void theAmountIsJudgedBeforeTheSameAccountRule() {
        assertThrows(InvalidAmountException.class, () -> TransferService.validate("ACC-A", "ACC-A", 0L));
    }

    @Test
    void accountIdFormat() {
        assertTrue(Ids.isAccountId("ACC-A"));
        assertTrue(Ids.isAccountId("a"));
        assertTrue(Ids.isAccountId("A".repeat(32)));
        assertFalse(Ids.isAccountId("A".repeat(33)));
        assertFalse(Ids.isAccountId(""));
        assertFalse(Ids.isAccountId("bad_id"));
        assertFalse(Ids.isAccountId("ACC A"));
        assertFalse(Ids.isAccountId("ACC-A\n"));
        assertFalse(Ids.isAccountId(null));
    }

    @Test
    void transferIdFormat() {
        assertTrue(Ids.isTransferId("TRF-000001"));
        assertTrue(Ids.isTransferId("TRF-999999"));
        assertFalse(Ids.isTransferId("TRF-12345"));
        assertFalse(Ids.isTransferId("TRF-1234567"));
        assertFalse(Ids.isTransferId("trf-000001"));
        assertFalse(Ids.isTransferId("TRF-00000a"));
        assertFalse(Ids.isTransferId(null));
    }

    @Test
    void idempotencyKeyFormat() {
        assertTrue(Ids.isIdempotencyKey("exactly8"));
        assertTrue(Ids.isIdempotencyKey("k".repeat(64)));
        assertTrue(Ids.isIdempotencyKey("A.b_c-1d"));
        assertFalse(Ids.isIdempotencyKey("short77"));
        assertFalse(Ids.isIdempotencyKey("k".repeat(65)));
        assertFalse(Ids.isIdempotencyKey("has space key"));
        assertFalse(Ids.isIdempotencyKey("bad/slash/key1"));
        assertFalse(Ids.isIdempotencyKey("semi;colon;key1"));
        assertFalse(Ids.isIdempotencyKey(null));
    }
}
