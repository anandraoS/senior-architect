package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.port.ProviderRefund;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Refunds: partial, full, over-refund, wrong state, replay, provider decline and an unavailable provider. */
class RefundTest {

    private static final String PAY = "PAY-000001";

    private final PayFixture f = PayFixture.standard();

    private RefundResult refund(String key, long amount) {
        return f.service.refund(new RefundCommand(key, PAY, amount, "customer request"));
    }

    private void paid() {
        assertEquals("SUCCEEDED", f.paidCard("key-pay-0000001").payment().status());
    }

    @Test
    void aPartialRefundMovesThePaymentToPartiallyRefunded() {
        paid();
        RefundResult r = refund("key-rfd-0000001", 30_000);
        assertFalse(r.replayed());
        assertEquals("RFD-000001", r.refund().refundId());
        assertEquals(PAY, r.refund().paymentId());
        assertEquals(30_000L, r.refund().amount());
        assertEquals("customer request", r.refund().reason());
        assertEquals("PARTIALLY_REFUNDED", r.refund().paymentStatus());
        assertEquals(30_000L, r.refund().refundedAmount());
        assertEquals("2026-01-05T10:00:00Z", r.refund().createdAt());
        ProviderRefund sent = f.card.refunds().get(0);
        assertEquals(PAY, sent.merchantRef());
        assertEquals("RFD-000001", sent.refundRef());
        assertEquals(30_000L, sent.amount());
    }

    @Test
    void partialThenRemainderEndsRefundedAndFurtherRefundsAreRejected() {
        paid();
        refund("key-rfd-0000001", 30_000);
        RefundResult rest = refund("key-rfd-0000002", 69_900);
        assertEquals("REFUNDED", rest.refund().paymentStatus());
        assertEquals(99_900L, rest.refund().refundedAmount());
        assertEquals("RFD-000002", rest.refund().refundId());
        assertError(409, "invalid_refund_state", () -> refund("key-rfd-0000003", 1));
        assertEquals(2, f.card.refundCalls());
    }

    @Test
    void aFullRefundInOneStepEndsRefunded() {
        paid();
        assertEquals("REFUNDED", refund("key-rfd-0000001", 99_900).refund().paymentStatus());
    }

    @Test
    void refundingMoreThanTheCapturedAmountIsRejectedWithoutCallingTheProvider() {
        paid();
        assertError(422, "refund_exceeds_captured", () -> refund("key-rfd-0000001", 99_901));
        refund("key-rfd-0000002", 30_000);
        assertError(422, "refund_exceeds_captured", () -> refund("key-rfd-0000003", 69_901));
        assertEquals(1, f.card.refundCalls());
        assertEquals(30_000L, f.service.get(PAY).refundedAmount());
    }

    @Test
    void onlyASucceededOrPartiallyRefundedPaymentCanBeRefunded() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.paidCard("key-decl-0000001"); // PAY-000001 DECLINED
        assertError(409, "invalid_refund_state", () -> refund("key-rfd-0000001", 100));

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay("key-upi-0000001", "O1", "UPI", "ok001@payplay").payment();
        assertError(409, "invalid_refund_state",
                () -> f.service.refund(new RefundCommand("key-rfd-0000002", pending.paymentId(), 100L, "x")));
        assertEquals(0, f.card.refundCalls());
        assertEquals(0, f.upi.refundCalls());
    }

    @Test
    void theRefundInputsAreValidatedInTheDocumentedOrder() {
        paid();
        assertError(400, "invalid_idempotency_key", () -> f.service.refund(new RefundCommand("bad", PAY, 100L, "x")));
        assertError(400, "invalid_payment_id", () -> f.service.refund(new RefundCommand("key-rfd-0000001", "PAY-1", 0L, "")));
        assertError(404, "payment_not_found", () -> f.service.refund(new RefundCommand("key-rfd-0000001", "PAY-000099", 0L, "")));
        for (Long bad : new Long[] {0L, -5L, null}) {
            assertError(400, "invalid_refund_amount", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, bad, "")));
        }
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "")));
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, null)));
        assertError(400, "invalid_request", () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "x".repeat(101))));
        assertEquals("RFD-000001",
                f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 100L, "x".repeat(100))).refund().refundId());
    }

    @Test
    void replayingARefundReturnsTheSameRefundAndRefundsOnce() {
        paid();
        RefundResult first = refund("key-rfd-0000001", 30_000);
        RefundResult replay = refund("key-rfd-0000001", 30_000);
        assertTrue(replay.replayed());
        assertEquals(first.refund().refundId(), replay.refund().refundId());
        assertEquals(30_000L, replay.refund().refundedAmount());
        assertEquals(1, f.card.refundCalls());
        assertEquals(30_000L, f.service.get(PAY).refundedAmount());
    }

    @Test
    void reusingARefundKeyForAnotherRequestIsUnprocessable() {
        paid();
        refund("key-rfd-0000001", 30_000);
        assertError(422, "idempotency_key_reused", () -> refund("key-rfd-0000001", 30_001));
        assertError(422, "idempotency_key_reused",
                () -> f.service.refund(new RefundCommand("key-rfd-0000001", PAY, 30_000L, "another reason")));
        assertEquals(1, f.card.refundCalls());
    }

    @Test
    void aProviderDeclineIs422RecordsNothingAndFreesTheKey() {
        paid();
        f.card.thenRefund(ProviderResult.declined("refund_denied", "no"));
        assertError(422, "refund_declined", () -> refund("key-rfd-0000001", 30_000));
        assertEquals(0L, f.service.get(PAY).refundedAmount());
        assertEquals("SUCCEEDED", f.service.get(PAY).status());

        RefundResult retry = refund("key-rfd-0000001", 30_000);
        assertFalse(retry.replayed());
        assertEquals(30_000L, retry.refund().refundedAmount());
    }

    @Test
    void anUnavailableProviderIs502AbandonsTheClaimAndTheRetryReusesTheRefundReference() {
        paid();
        f.card.thenRefund(ProviderResult.unknown("provider_timeout", "timeout"));
        assertError(502, "provider_unavailable", () -> refund("key-rfd-0000001", 30_000));
        f.card.thenRefund(ProviderResult.notProcessed("card_down", "down"));
        assertError(502, "provider_unavailable", () -> refund("key-rfd-0000001", 30_000));
        assertEquals(0L, f.service.get(PAY).refundedAmount());
        assertEquals("SUCCEEDED", f.service.get(PAY).status());

        RefundResult retry = refund("key-rfd-0000001", 30_000);
        assertFalse(retry.replayed());
        // A vendor that deduplicates by refundRef relies on the retry sending the SAME reference (defect 9).
        List<String> refs = f.card.refunds().stream().map(ProviderRefund::refundRef).toList();
        assertEquals(List.of("RFD-000001", "RFD-000001", "RFD-000001"), refs);
        assertEquals("RFD-000001", retry.refund().refundId());
    }

    @Test
    @Timeout(60)
    void refundsOfOnePaymentAreSerializedSoTheTotalNeverExceedsTheCapture() throws Exception {
        paid();
        int n = 8; // 8 x 20000 requested against 99900 captured: exactly 4 fit
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<RefundResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String key = "key-rfd-race-" + i + "-xx";
                futures.add(pool.submit(() -> {
                    start.await();
                    return refund(key, 20_000);
                }));
            }
            start.countDown();
            int approved = 0;
            int rejected = 0;
            for (Future<RefundResult> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                    approved++;
                } catch (ExecutionException e) {
                    PayPlayException pe = assertInstanceOf(PayPlayException.class, e.getCause());
                    assertEquals("refund_exceeds_captured", pe.code());
                    rejected++;
                }
            }
            assertEquals(4, approved);
            assertEquals(4, rejected);
            assertEquals(80_000L, f.service.get(PAY).refundedAmount());
            // the provider was never asked for a refund that the gateway then had to refuse
            assertEquals(4, f.card.refundCalls());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void aRefundPublishesTheStateChangeAndTheCompletionEvent() {
        paid();
        refund("key-rfd-0000001", 30_000);
        refund("key-rfd-0000002", 69_900);
        List<PaymentDomainEvent> trail = f.audit.trail(PAY);
        List<String> details = trail.stream().filter(e -> e.type().equals("payment.state_changed")).map(PaymentDomainEvent::detail).toList();
        assertEquals(List.of("CREATED->PENDING via SENT", "PENDING->SUCCEEDED via PROVIDER_SUCCESS",
                "SUCCEEDED->PARTIALLY_REFUNDED via REFUND_PARTIAL", "PARTIALLY_REFUNDED->REFUNDED via REFUND_FULL"), details);
        assertEquals(2L, f.eventsOfType(PAY, "refund.completed"));
        assertEquals(1, f.receipts.issued());
    }
}
