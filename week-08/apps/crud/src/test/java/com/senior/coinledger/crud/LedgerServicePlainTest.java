package com.senior.coinledger.crud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.function.Executable;

/**
 * Plain test (no Spring context, no socket) of {@link LedgerService} over the in-memory repository with a fixed clock. It
 * pins the order of checks and, deliberately, the BASELINE FLAWS at the service level (no idempotency, no version check,
 * mutable history). GENERATED / NOT EXECUTED.
 */
class LedgerServicePlainTest {

    private LedgerService service;

    @BeforeEach
    void freshService() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:05.678Z"), ZoneOffset.UTC);
        service = new LedgerService(new LedgerRepository(), clock);
    }

    private static LedgerException failure(Executable action) {
        return assertThrows(LedgerException.class, action);
    }

    private static void assertFailure(int status, String code, Executable action) {
        LedgerException e = failure(action);
        assertEquals(status, e.status());
        assertEquals(code, e.code());
    }

    @Test
    void earnCreatesTheMemberAndAnswersTheReceipt() {
        LedgerService.Receipt receipt = service.earn("M1", "c-0001", 100, null, null);

        assertEquals("M1", receipt.memberId());
        assertEquals("TX-000001", receipt.transactionId());
        assertEquals(1, receipt.version());
        assertEquals("PointsEarned", receipt.type());
        assertEquals(100, receipt.points());
        assertEquals(100, receipt.balance());
        assertEquals(List.of("M1"), service.members());
    }

    @Test
    void redeemSubtractsAndNumbersVersionsContiguously() {
        service.earn("M1", "c-0001", 100, null, null);

        LedgerService.Receipt receipt = service.redeem("M1", "c-0002", 30, null, null);

        assertEquals("TX-000002", receipt.transactionId());
        assertEquals(2, receipt.version());
        assertEquals("PointsRedeemed", receipt.type());
        assertEquals(70, receipt.balance());
        LedgerService.WalletView wallet = service.wallet("M1");
        assertEquals(70, wallet.balance());
        assertEquals(2, wallet.version());
    }

    @Test
    void pointsOutsideTheRangeAre422InvalidPointsAtTheBoundaries() {
        for (long bad : new long[] {0, -1, 1_000_001, Long.MAX_VALUE, Long.MIN_VALUE}) {
            assertFailure(422, "invalid_points", () -> service.earn("M1", "c", bad, null, null));
        }
        assertTrue(service.members().isEmpty(), "a refused earn must not create the member");
        assertEquals(1, service.earn("M1", "c", 1, null, null).balance());
        assertEquals(1_000_001, service.earn("M1", "c", 1_000_000, null, null).balance());
        assertFailure(422, "invalid_points", () -> service.redeem("M1", "c", 0, null, null));
        assertFailure(422, "invalid_points", () -> service.redeem("M1", "c", 1_000_001, null, null));
    }

    @Test
    void redeemForAMemberWithoutTransactionsIs404AndThePointsCheckComesFirst() {
        assertFailure(422, "invalid_points", () -> service.redeem("M9", "c", 0, null, null));
        assertFailure(404, "member_not_found", () -> service.redeem("M9", "c", 10, null, null));
        assertTrue(service.members().isEmpty());
    }

    @Test
    void redeemLargerThanTheBalanceIs422AndChangesNothing() {
        service.earn("M1", "c-1", 100, null, null);

        assertFailure(422, "insufficient_points", () -> service.redeem("M1", "c-2", 101, null, null));

        assertEquals(100, service.wallet("M1").balance());
        assertEquals(1, service.wallet("M1").version());
        assertEquals(0, service.redeem("M1", "c-3", 100, null, null).balance());
    }

    @Test
    void theSameCommandIdTwiceEarnsTwiceBecauseTheBaselineHasNoIdempotency() {
        // BASELINE FLAW pinned: commandId is ignored.
        LedgerService.Receipt first = service.earn("M1", "c-dup", 100, null, null);
        LedgerService.Receipt second = service.earn("M1", "c-dup", 100, null, null);

        assertEquals(100, first.balance());
        assertEquals(200, second.balance());
        assertEquals(2, second.version());
        assertNotEquals(first.transactionId(), second.transactionId());
        // even the same command id with other points is not a conflict
        assertEquals(250, service.earn("M1", "c-dup", 50, null, null).balance());
    }

    @Test
    void aStaleOrFutureExpectedVersionIsAcceptedBecauseTheBaselineHasNoVersionCheck() {
        // BASELINE FLAW pinned: expectedVersion is ignored.
        assertEquals(100, service.earn("M1", "c-1", 100, null, 99).balance());
        assertEquals(70, service.redeem("M1", "c-2", 30, null, 0).balance());
        assertEquals(2, service.wallet("M1").version());
    }

    @Test
    void walletOfAnUnknownMemberOrAMalformedIdIs404() {
        assertFailure(404, "member_not_found", () -> service.wallet("M1"));
        service.earn("M1", "c", 5, null, null);
        for (String id : new String[] {"", "bad", "m1", "M", "M1234567", "M1\n", null}) {
            assertFailure(404, "member_not_found", () -> service.wallet(id));
            assertFailure(404, "member_not_found", () -> service.history(id));
        }
    }

    @Test
    void historyKeepsTheDefaultReasonTheGivenReasonAndBalanceAfter() {
        service.earn("M1", "c-1", 100, null, null);
        service.redeem("M1", "c-2", 30, "Coffee voucher-1", null);

        List<LedgerService.HistoryRow> rows = service.history("M1");

        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).version());
        assertEquals("TX-000001", rows.get(0).transactionId());
        assertEquals("PointsEarned", rows.get(0).type());
        assertEquals("UNSPECIFIED", rows.get(0).reason());
        assertEquals(100, rows.get(0).balanceAfter());
        assertEquals(2, rows.get(1).version());
        assertEquals("PointsRedeemed", rows.get(1).type());
        assertEquals(30, rows.get(1).points());
        assertEquals("Coffee voucher-1", rows.get(1).reason());
        assertEquals(70, rows.get(1).balanceAfter());
    }

    @Test
    void recordedAtIsUtcIsoTruncatedToSeconds() {
        service.earn("M1", "c-1", 1, null, null);

        assertEquals("2026-01-01T00:00:05Z", service.history("M1").get(0).recordedAt());
    }

    @Test
    void membersAreListedByNumericIdThenText() {
        for (String id : new String[] {"M10", "M2", "M1", "M100000", "M01"}) {
            service.earn(id, "c", 1, null, null);
        }

        assertEquals(List.of("M01", "M1", "M2", "M10", "M100000"), service.members());
    }

    @Test
    void editTransactionRewritesTheRowButNotTheBalanceAndConsistencyExposesTheDrift() {
        // BASELINE FLAW pinned: mutable history, nothing says which of row and balance is right.
        service.earn("M1", "c-1", 100, null, null);
        service.redeem("M1", "c-2", 30, null, null);
        assertTrue(service.consistency().consistent());
        assertTrue(service.consistency().violations().isEmpty());

        LedgerService.EditResult edit = service.editTransaction("M1", 1, 500);

        assertEquals(new LedgerService.EditResult("M1", 1, 500), edit);
        assertEquals(500, service.history("M1").get(0).points());
        assertEquals(100, service.history("M1").get(0).balanceAfter(), "the stored copy is not recomputed either");
        assertEquals(70, service.wallet("M1").balance());
        LedgerService.Consistency report = service.consistency();
        assertFalse(report.consistent());
        assertEquals(1, report.violations().size());
        assertTrue(report.violations().get(0).contains("M1"));
        assertTrue(report.violations().get(0).contains("70"));
        assertTrue(report.violations().get(0).contains("470"));
    }

    @Test
    void editTransactionErrorsFollowMemberThenVersionThenPoints() {
        assertFailure(404, "member_not_found", () -> service.editTransaction("M1", 1, 0));
        service.earn("M1", "c-1", 100, null, null);
        assertFailure(404, "member_not_found", () -> service.editTransaction("bad", 1, 5));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 0, 0));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 2, 5));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 2, 0));
        assertFailure(422, "invalid_points", () -> service.editTransaction("M1", 1, 0));
        assertFailure(422, "invalid_points", () -> service.editTransaction("M1", 1, 1_000_001));
        assertEquals(100, service.history("M1").get(0).points());
    }

    @Test
    void resetClearsEveryMemberAndRestartsTheTransactionCounter() {
        assertEquals("TX-000001", service.earn("M1", "c", 10, null, null).transactionId());
        assertEquals("TX-000002", service.earn("M2", "c", 10, null, null).transactionId());

        service.reset();

        assertTrue(service.members().isEmpty());
        assertFailure(404, "member_not_found", () -> service.wallet("M1"));
        assertEquals("TX-000001", service.earn("M2", "c", 10, null, null).transactionId());
        assertTrue(service.consistency().consistent());
    }

    @Test
    @Timeout(30)
    void parallelEarnsLoseNoUpdateBecauseTheBalanceIsUpdatedUnderAPerMemberLock() throws Exception {
        int threads = 8;
        int perThread = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        service.earn("M1", "c-parallel", 1, null, null);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        LedgerService.WalletView wallet = service.wallet("M1");
        assertEquals(threads * perThread, wallet.balance());
        assertEquals(threads * perThread, wallet.version());
        Set<String> ids = new HashSet<>();
        for (LedgerService.HistoryRow row : service.history("M1")) {
            ids.add(row.transactionId());
        }
        assertEquals(threads * perThread, ids.size());
        assertTrue(service.consistency().consistent());
    }

    @Test
    void validatorsFollowTheContractPatterns() {
        assertTrue(LedgerService.validMemberId("M1"));
        assertTrue(LedgerService.validMemberId("M123456"));
        assertTrue(LedgerService.validMemberId("M000001"));
        for (String bad : new String[] {null, "", "M", "m1", "M1234567", "M-1", "M1 ", "X1", "M1\n"}) {
            assertFalse(LedgerService.validMemberId(bad), String.valueOf(bad));
        }
        assertTrue(LedgerService.validCommandId("c-0001"));
        assertTrue(LedgerService.validCommandId("A_b-9"));
        assertTrue(LedgerService.validCommandId("x".repeat(64)));
        for (String bad : new String[] {null, "", "x".repeat(65), "a b", "a.b", "a/b", "c\n"}) {
            assertFalse(LedgerService.validCommandId(bad), String.valueOf(bad));
        }
        assertTrue(LedgerService.validReason("Welcome bonus-2.0_x"));
        assertTrue(LedgerService.validReason("x".repeat(40)));
        for (String bad : new String[] {null, "", "x".repeat(41), "a;b", "a\"b", "a\n"}) {
            assertFalse(LedgerService.validReason(bad), String.valueOf(bad));
        }
    }
}
