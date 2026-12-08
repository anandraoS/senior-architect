package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The order-level duplicate guard: who blocks a new attempt, who does not, and that it holds under concurrency. */
class OrderGuardTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void aSucceededOrPartiallyOrFullyRefundedPaymentBlocksTheOrder() {
        f.paidCard("key-paid-00001");
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0001"));

        f.service.refund(new RefundCommand("key-rfd-000001", "PAY-000001", 100L, "partial"));
        assertEquals("PARTIALLY_REFUNDED", f.service.get("PAY-000001").status());
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0002"));

        f.service.refund(new RefundCommand("key-rfd-000002", "PAY-000001", 99_800L, "rest"));
        assertEquals("REFUNDED", f.service.get("PAY-000001").status());
        assertError(409, "order_already_paid", () -> f.paidCard("key-again-0003"));
        assertEquals(1, f.card.chargeCalls());
    }

    @Test
    void pendingUnknownAndCreatedPaymentsBlockWithPaymentInProgress() {
        f.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        assertEquals("UNKNOWN", f.paidCard("key-unknown-001").payment().status());
        assertError(409, "payment_in_progress", () -> f.paidCard("key-retry-00001"));

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        assertEquals("PENDING", f.pay("key-pending-001", "O2", "UPI", "ok001@payplay").payment().status());
        assertError(409, "payment_in_progress", () -> f.pay("key-retry-00002", "O2", "UPI", "ok001@payplay"));
        assertEquals(1, f.card.chargeCalls());
        assertEquals(1, f.upi.chargeCalls());
    }

    @Test
    void declinedAndFailedPaymentsDoNotBlockANewAttempt() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        assertEquals("DECLINED", f.paidCard("key-decl-000001").payment().status());

        f.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        assertEquals("FAILED", f.paidCard("key-fail-000001").payment().status());

        PayResult third = f.paidCard("key-good-000001");
        assertEquals("SUCCEEDED", third.payment().status());
        assertEquals("PAY-000003", third.payment().paymentId());
    }

    @Test
    void ordersAreIndependentOfEachOther() {
        f.paidCard("key-o1-00000001");
        assertEquals("SUCCEEDED", f.pay("key-o2-00000001", "O2", "CARD", "tok_card_ok_001").payment().status());
        assertEquals("SUCCEEDED", f.pay("key-o3-00000001", "O3", "WALLET", "wal_ok_001").payment().status());
    }

    @Test
    @Timeout(60)
    void concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed() throws Exception {
        int n = 16;
        f.card.delayMs(30); // widens the overlap window: the guard, not luck, must serialize them
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String key = "key-race-" + String.format("%04d", i);
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.pay(key, "O1", "CARD", "tok_card_ok_001");
                }));
            }
            start.countDown();
            int proceeded = 0;
            int blocked = 0;
            for (Future<PayResult> future : futures) {
                try {
                    PayResult r = future.get(30, TimeUnit.SECONDS);
                    assertEquals("SUCCEEDED", r.payment().status());
                    proceeded++;
                } catch (ExecutionException e) {
                    PayPlayException pe = assertInstanceOf(PayPlayException.class, e.getCause());
                    assertEquals(409, pe.httpStatus());
                    assertTrue(pe.code().equals("payment_in_progress") || pe.code().equals("order_already_paid"), pe.code());
                    blocked++;
                }
            }
            assertEquals(1, proceeded);
            assertEquals(n - 1, blocked);
            assertEquals(1, f.card.chargeCalls());
            assertEquals(1, f.service.paymentCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void theOrderLockIsNotHeldWhileTheProviderIsCalled() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch gate = new CountDownLatch(1);
        f.card.notifyEntered(entered).gate(gate);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<PayResult> slow = pool.submit(() -> f.paidCard("key-slow-000001"));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            // The card provider is blocked inside charge(). If the order lock were held, this call would hang.
            assertError(409, "payment_in_progress", () -> f.paidCard("key-other-00001"));
            // A different order on a different provider is not slowed down either.
            assertEquals("SUCCEEDED", f.pay("key-wallet-0001", "O3", "WALLET", "wal_ok_001").payment().status());
            gate.countDown();
            assertEquals("SUCCEEDED", slow.get(20, TimeUnit.SECONDS).payment().status());
        } finally {
            gate.countDown();
            pool.shutdownNow();
        }
    }
}
