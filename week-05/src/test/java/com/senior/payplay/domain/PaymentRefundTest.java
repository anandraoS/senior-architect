package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The refund rules of {@link Payment#addRefund}: status check, amount check, partial and full. */
class PaymentRefundTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:01:00Z");

    private static Payment succeeded() {
        Payment p = PaymentTest.newPayment();
        p.apply(PaymentTrigger.SENT, NOW, "sent");
        p.apply(PaymentTrigger.PROVIDER_SUCCESS, NOW, "ok");
        return p;
    }

    private static PayPlayException refundFails(Payment p, long amount) {
        return assertThrows(PayPlayException.class, () -> p.addRefund("RFD-000009", "rkey-000009", amount, "r", NOW));
    }

    @Test
    void refundableEqualsTheAmountWhileSucceeded() {
        Payment p = succeeded();
        assertEquals(99_900L, p.refundable());
        assertEquals(0L, p.refundedAmount());
    }

    @Test
    void partialRefundMovesToPartiallyRefundedAndRecordsTheRefund() {
        Payment p = succeeded();
        Refund r = p.addRefund("RFD-000001", "rkey-000001", 30_000L, "damaged", NOW);
        assertEquals(new Refund("RFD-000001", "rkey-000001", 30_000L, "damaged", NOW), r);
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
        assertEquals(30_000L, p.refundedAmount());
        assertEquals(69_900L, p.refundable());
        assertEquals(1, p.refunds().size());
        PaymentEvent last = p.events().get(p.events().size() - 1);
        assertEquals(PaymentTrigger.REFUND_PARTIAL, last.trigger());
        assertEquals(3, last.seq());
    }

    @Test
    void partialThenRemainderEndsRefundedAndRefundableIsZero() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 30_000L, "a", NOW);
        p.addRefund("RFD-000002", "rkey-000002", 69_900L, "b", NOW);
        assertEquals(PaymentStatus.REFUNDED, p.status());
        assertEquals(99_900L, p.refundedAmount());
        assertEquals(0L, p.refundable());
        assertEquals(2, p.refunds().size());
        assertEquals(PaymentTrigger.REFUND_FULL, p.events().get(p.events().size() - 1).trigger());
    }

    @Test
    void fullRefundInOneStepEndsRefunded() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 99_900L, "cancelled", NOW);
        assertEquals(PaymentStatus.REFUNDED, p.status());
        assertEquals(0L, p.refundable());
    }

    @Test
    void severalPartialRefundsStayPartiallyRefunded() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 100L, "a", NOW);
        p.addRefund("RFD-000002", "rkey-000002", 200L, "b", NOW);
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
        assertEquals(300L, p.refundedAmount());
    }

    @Test
    void overRefundIsRejectedWith422AndChangesNothing() {
        Payment p = succeeded();
        PayPlayException ex = refundFails(p, 99_901L);
        assertEquals(422, ex.httpStatus());
        assertEquals("refund_exceeds_captured", ex.code());
        assertEquals(PaymentStatus.SUCCEEDED, p.status());
        assertEquals(0L, p.refundedAmount());
        assertTrue(p.refunds().isEmpty());
        assertEquals(2, p.events().size());
    }

    @Test
    void cumulativeOverRefundIsRejected() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 90_000L, "a", NOW);
        PayPlayException ex = refundFails(p, 10_000L);
        assertEquals("refund_exceeds_captured", ex.code());
        assertEquals(90_000L, p.refundedAmount());
    }

    @Test
    void amountBelowOneIsRejectedWith400() {
        Payment p = succeeded();
        assertEquals("invalid_refund_amount", refundFails(p, 0L).code());
        PayPlayException negative = refundFails(p, -1L);
        assertEquals(400, negative.httpStatus());
        assertEquals("invalid_refund_amount", negative.code());
    }

    @Test
    void refundInAnyStatusExceptSucceededOrPartiallyRefundedIsRejectedWith409() {
        Payment created = PaymentTest.newPayment();
        assertEquals("invalid_refund_state", refundFails(created, 100L).code());

        Payment pending = PaymentTest.newPayment();
        pending.apply(PaymentTrigger.SENT, NOW, "sent");
        assertEquals("invalid_refund_state", refundFails(pending, 100L).code());

        Payment unknown = PaymentTest.newPayment();
        unknown.apply(PaymentTrigger.SENT, NOW, "sent");
        unknown.apply(PaymentTrigger.PROVIDER_TIMEOUT, NOW, "t");
        assertEquals("invalid_refund_state", refundFails(unknown, 100L).code());

        Payment declined = PaymentTest.newPayment();
        declined.apply(PaymentTrigger.SENT, NOW, "sent");
        declined.apply(PaymentTrigger.PROVIDER_DECLINE, NOW, "d");
        PayPlayException ex = refundFails(declined, 100L);
        assertEquals(409, ex.httpStatus());
        assertEquals("invalid_refund_state", ex.code());
    }

    @Test
    void refundOfAnAlreadyFullyRefundedPaymentIsRejectedAs409() {
        Payment p = succeeded();
        p.addRefund("RFD-000001", "rkey-000001", 99_900L, "all", NOW);
        PayPlayException ex = refundFails(p, 1L);
        assertEquals(409, ex.httpStatus());
        assertEquals("invalid_refund_state", ex.code());
    }

    @Test
    @Timeout(20)
    void concurrentRefundsNeverExceedTheCapturedAmount() throws Exception {
        Payment p = succeeded();
        int threads = 20; // 20 x 10 000 > 99 900: at most nine can succeed
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger ok = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            int n = i;
            Thread.ofPlatform().start(() -> {
                try {
                    start.await();
                    p.addRefund("RFD-" + n, "rkey-" + n, 10_000L, "r", NOW);
                    ok.incrementAndGet();
                } catch (PayPlayException e) {
                    // expected for the losers
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(9, ok.get());
        assertEquals(90_000L, p.refundedAmount());
        assertEquals(9_900L, p.refundable());
        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, p.status());
    }
}
