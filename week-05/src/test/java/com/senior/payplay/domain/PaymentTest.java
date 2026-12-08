package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lifecycle, history and waiting of the {@link Payment} aggregate. Refund rules: PaymentRefundTest. */
class PaymentTest {

    static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    static final Instant T1 = Instant.parse("2026-01-01T00:00:05Z");
    static final Instant T2 = Instant.parse("2026-01-01T00:00:09Z");

    static Payment newPayment() {
        return new Payment("PAY-000001", "key-0000001", "fp", new Order("O1", 99_900L, "INR"),
                PaymentMethod.CARD, "***001", 1_998L, T0);
    }

    @Test
    void newPaymentIsCreatedWithTheRequestFactsAndNoHistory() {
        Payment p = newPayment();
        assertEquals("PAY-000001", p.id());
        assertEquals("key-0000001", p.idempotencyKey());
        assertEquals("fp", p.fingerprint());
        assertEquals("O1", p.orderId());
        assertEquals(99_900L, p.amount());
        assertEquals("INR", p.currency());
        assertEquals(PaymentMethod.CARD, p.method());
        assertEquals("***001", p.instrumentMask());
        assertEquals(1_998L, p.fee());
        assertEquals(PaymentStatus.CREATED, p.status());
        assertEquals(T0, p.createdAt());
        assertEquals(T0, p.updatedAt());
        assertTrue(p.events().isEmpty());
        assertTrue(p.refunds().isEmpty());
        assertEquals(0L, p.refundedAmount());
        assertEquals(0L, p.refundable());
    }

    @Test
    void providerAndFailureCodeAreNullUntilSet() {
        Payment p = newPayment();
        assertNull(p.provider());
        assertNull(p.failureCode());
        p.assignProvider("cardco");
        p.failureCode("insufficient_funds");
        assertEquals("cardco", p.provider());
        assertEquals("insufficient_funds", p.failureCode());
    }

    @Test
    void successfulLifecycleAppendsEventsWithSequenceNumbersFromOne() {
        Payment p = newPayment();
        assertEquals(PaymentStatus.PENDING, p.apply(PaymentTrigger.SENT, T1, "sent"));
        assertEquals(PaymentStatus.SUCCEEDED, p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "ok"));
        List<PaymentEvent> events = p.events();
        assertEquals(2, events.size());
        assertEquals(new PaymentEvent(1, PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT, "sent", T1),
                events.get(0));
        assertEquals(new PaymentEvent(2, PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS, "ok", T2), events.get(1));
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(T2, p.updatedAt());
        assertEquals(T0, p.createdAt());
    }

    @Test
    void timeoutPathPassesThroughUnknownAndIsResolvedByReconciliation() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_TIMEOUT, T1, "timeout");
        assertEquals(PaymentStatus.UNKNOWN, p.status());
        p.apply(PaymentTrigger.RECONCILED_SUCCESS, T2, "reconciled");
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(List.of(1, 2, 3), p.events().stream().map(PaymentEvent::seq).toList());
    }

    @Test
    void createdPaymentCanFailWhenNoProviderCouldBeTried() {
        Payment p = newPayment();
        assertEquals(PaymentStatus.FAILED, p.apply(PaymentTrigger.PROVIDER_FAILURE, T1, "no provider"));
        assertTrue(p.status().terminal());
    }

    @Test
    void illegalTransitionThrowsAndLeavesStatusAndHistoryUnchanged() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_DECLINE, T1, "declined");
        IllegalTransitionException ex = assertThrows(IllegalTransitionException.class,
                () -> p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "late"));
        assertEquals(409, ex.httpStatus());
        assertEquals(PaymentStatus.DECLINED, p.status());
        assertEquals(2, p.events().size());
        assertEquals(T1, p.updatedAt());
    }

    @Test
    void eventsAndRefundsAreSnapshotsThatCannotBeModified() {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        List<PaymentEvent> snapshot = p.events();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(snapshot.get(0)));
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "ok");
        assertEquals(1, snapshot.size(), "an earlier snapshot does not grow");
        assertThrows(UnsupportedOperationException.class, () -> p.refunds().clear());
    }

    @Test
    void awaitSettledReturnsTrueImmediatelyWhenAlreadySettled() throws InterruptedException {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        p.apply(PaymentTrigger.PROVIDER_DECLINE, T1, "declined");
        assertTrue(p.awaitSettled(0));
    }

    @Test
    @Timeout(10)
    void awaitSettledTimesOutWhilePendingAndWhileUnknown() throws InterruptedException {
        Payment p = newPayment();
        assertFalse(p.awaitSettled(30), "CREATED is not settled");
        p.apply(PaymentTrigger.SENT, T1, "sent");
        assertFalse(p.awaitSettled(30), "PENDING is not settled");
        p.apply(PaymentTrigger.PROVIDER_TIMEOUT, T1, "timeout");
        assertFalse(p.awaitSettled(30), "UNKNOWN is not settled");
    }

    @Test
    @Timeout(10)
    void awaitSettledIsWokenByAnotherThreadApplyingTheOutcome() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        AtomicBoolean result = new AtomicBoolean(false);
        CountDownLatch waiterRunning = new CountDownLatch(1);
        CountDownLatch waiterDone = new CountDownLatch(1);
        Thread waiter = new Thread(() -> {
            try {
                waiterRunning.countDown();
                result.set(p.awaitSettled(8_000)); // generous bound; the wake-up must come long before
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                waiterDone.countDown();
            }
        });
        waiter.start();
        assertTrue(waiterRunning.await(5, TimeUnit.SECONDS));
        // If the waiter has not reached wait() yet it sees the settled status at its first check:
        // both interleavings must end with true, so no sleep is needed for ordering.
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, T2, "webhook");
        assertTrue(waiterDone.await(5, TimeUnit.SECONDS), "waiter must be released");
        assertTrue(result.get());
    }

    @Test
    @Timeout(10)
    void awaitSettledPropagatesInterruption() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        AtomicBoolean interrupted = new AtomicBoolean(false);
        CountDownLatch waiterRunning = new CountDownLatch(1);
        Thread waiter = new Thread(() -> {
            try {
                waiterRunning.countDown();
                p.awaitSettled(8_000);
            } catch (InterruptedException e) {
                interrupted.set(true);
            }
        });
        waiter.start();
        assertTrue(waiterRunning.await(5, TimeUnit.SECONDS));
        waiter.interrupt(); // delivered even if the waiter is not in wait() yet: the flag stays set
        waiter.join(5_000);
        assertFalse(waiter.isAlive());
        assertTrue(interrupted.get());
    }

    @Test
    @Timeout(20)
    void concurrentConflictingTriggersLetExactlyOneWin() throws Exception {
        Payment p = newPayment();
        p.apply(PaymentTrigger.SENT, T1, "sent");
        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            PaymentTrigger t = i % 2 == 0 ? PaymentTrigger.PROVIDER_SUCCESS : PaymentTrigger.PROVIDER_DECLINE;
            Thread.ofPlatform().start(() -> {
                try {
                    start.await();
                    p.apply(t, T2, "race");
                    accepted.incrementAndGet();
                } catch (IllegalTransitionException e) {
                    rejected.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(1, accepted.get());
        assertEquals(threads - 1, rejected.get());
        assertEquals(2, p.events().size());
        assertTrue(p.status() == PaymentStatus.SUCCEEDED || p.status() == PaymentStatus.DECLINED);
    }
}
