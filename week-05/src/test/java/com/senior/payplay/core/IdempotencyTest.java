package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Idempotent replay: sequential, concurrent, key reuse, abandoned claims and a duplicate waiting for the original. */
class IdempotencyTest {

    private static final String KEY = "key-idem-00001";

    private final PayFixture f = PayFixture.standard();

    @Test
    void sequentialReplayReturnsTheSamePaymentAndChargesOnce() {
        PayResult first = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        PayResult second = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(first.created());
        assertFalse(first.replayed());
        assertFalse(second.created());
        assertTrue(second.replayed());
        assertEquals(first.payment().paymentId(), second.payment().paymentId());
        assertEquals("SUCCEEDED", second.payment().status());
        assertEquals(1, f.card.chargeCalls());
        assertEquals(1, f.service.paymentCount());
    }

    @Test
    @Timeout(60)
    void thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce() throws Exception {
        int n = 32;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
                }));
            }
            start.countDown();
            int created = 0;
            int replayed = 0;
            Set<String> ids = new HashSet<>();
            for (Future<PayResult> future : futures) {
                PayResult r = future.get(30, TimeUnit.SECONDS);
                if (r.created()) {
                    created++;
                }
                if (r.replayed()) {
                    replayed++;
                }
                ids.add(r.payment().paymentId());
            }
            assertEquals(1, created);
            assertEquals(n - 1, replayed);
            assertEquals(1, ids.size());
            assertEquals(1, f.card.chargeCalls());
            assertEquals(1, f.service.paymentCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void reusingAKeyWithAnotherRequestIsUnprocessableAndChargesNothingMore() {
        f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_002"));
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "UPI", "ok001@payplay"));
        assertError(422, "idempotency_key_reused", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001", "cardco", 0));
        assertEquals(1, f.card.chargeCalls());
        assertEquals(0, f.upi.chargeCalls());
    }

    @Test
    void errorsAreNotStoredSoTheSameKeyCanBeRetried() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView blocker = f.pay("key-blocker-01", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", blocker.status());

        assertError(409, "payment_in_progress", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
        assertEquals(1, f.idempotency.size(), "only the blocker's key remains registered; the failed claim was abandoned");
        assertEquals("applied", f.webhook("upinet", "evt-decline-01", blocker.paymentId(), "payment.declined").result());

        PayResult retry = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(retry.created());
        assertFalse(retry.replayed());
        assertEquals("SUCCEEDED", retry.payment().status());
        assertNotEquals(blocker.paymentId(), retry.payment().paymentId());
    }

    @Test
    void anInternalProviderErrorFailsThePaymentAnswers500AndFreesTheKey() {
        f.card.failCharges(new IllegalStateException("simulated bug"));
        assertError(500, "internal_error", () -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
        PaymentView broken = f.service.get("PAY-000001");
        assertEquals("FAILED", broken.status());
        assertEquals("internal_error", broken.failureCode());

        f.card.failCharges(null);
        PayResult retry = f.pay(KEY, "O1", "CARD", "tok_card_ok_001");
        assertTrue(retry.created());
        assertEquals("SUCCEEDED", retry.payment().status());
        assertEquals("PAY-000002", retry.payment().paymentId());
    }

    @Test
    @Timeout(60)
    void aDuplicateWaitsForTheOriginalAndAnswersAsReplay() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        f.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<PayResult> original = pool.submit(() -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            Future<PayResult> duplicate = pool.submit(() -> f.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            // A delay IS the thing under test: the duplicate must still be waiting while the provider is blocked.
            assertThrows(TimeoutException.class, () -> duplicate.get(200, TimeUnit.MILLISECONDS));
            gate.countDown();
            PayResult a = original.get(20, TimeUnit.SECONDS);
            PayResult b = duplicate.get(20, TimeUnit.SECONDS);
            assertTrue(a.created());
            assertTrue(b.replayed());
            assertEquals(a.payment().paymentId(), b.payment().paymentId());
            assertEquals(1, f.card.chargeCalls());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void aDuplicateGivesUpWith503WhenTheOriginalTakesTooLong() throws Exception {
        PayFixture slow = new PayFixture(false, false, 150, 0);
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        slow.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<PayResult> original = pool.submit(() -> slow.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            assertError(503, "request_in_progress", () -> slow.pay(KEY, "O1", "CARD", "tok_card_ok_001"));
            gate.countDown();
            assertEquals("SUCCEEDED", original.get(20, TimeUnit.SECONDS).payment().status());
            // the original completed, so the same key now replays
            assertTrue(slow.pay(KEY, "O1", "CARD", "tok_card_ok_001").replayed());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void aReplayShowsTheCurrentStateOfThePayment() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        assertEquals("PENDING", f.pay(KEY, "O1", "UPI", "ok001@payplay").payment().status());
        f.webhook("upinet", "evt-confirm-01", "PAY-000001", "payment.succeeded");
        PayResult replay = f.pay(KEY, "O1", "UPI", "ok001@payplay");
        assertTrue(replay.replayed());
        assertEquals("SUCCEEDED", replay.payment().status());
        assertEquals(1, f.upi.chargeCalls());
    }
}
