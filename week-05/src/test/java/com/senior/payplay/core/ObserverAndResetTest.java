package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.Receipt;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the orchestration publishes to listeners (and what listeners may not break), and reset(). */
class ObserverAndResetTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void aCardPaymentPublishesCreatedAndTwoStateChangesInOrder() {
        PaymentView p = f.paidCard("key-obs-0000001").payment();
        List<PaymentDomainEvent> trail = f.audit.trail(p.paymentId());
        assertEquals(List.of("payment.created", "payment.state_changed", "payment.state_changed"),
                trail.stream().map(PaymentDomainEvent::type).toList());
        assertEquals("CREATED->PENDING via SENT", trail.get(1).detail());
        assertEquals("PENDING->SUCCEEDED via PROVIDER_SUCCESS", trail.get(2).detail());
        assertEquals("O1", trail.get(0).orderId());
        assertEquals(p.paymentId(), trail.get(0).paymentId());
        assertEquals(2L, f.counter.counts().get("payment.state_changed"));
        assertEquals(1L, f.counter.counts().get("payment.created"));
    }

    @Test
    void exactlyOneReceiptIsIssuedEvenWhenDuplicateAndRepeatedConfirmationsArrive() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-obs-0000002", "O1", "UPI", "ok001@payplay").payment();
        assertEquals(0, f.receipts.issued());
        f.webhook("upinet", "evt-rcpt-0000001", p.paymentId(), "payment.succeeded");
        f.webhook("upinet", "evt-rcpt-0000001", p.paymentId(), "payment.succeeded");
        f.webhook("upinet", "evt-rcpt-0000002", p.paymentId(), "payment.succeeded");
        assertEquals(1, f.receipts.issued());
        Receipt receipt = f.receipts.receipt(p.paymentId()).orElseThrow();
        assertEquals("RCT-000001", receipt.receiptNumber());
        assertEquals(99_900L, receipt.amount());
        assertEquals("upinet", receipt.provider());
        assertEquals("INR", receipt.currency());
    }

    @Test
    void webhookEventsAreCountedByKind() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-obs-0000003", "O1", "UPI", "ok001@payplay").payment();
        f.webhook("cardco", "evt-kind-0000001", p.paymentId(), "payment.succeeded");   // ignored
        f.webhook("upinet", "evt-kind-0000002", p.paymentId(), "payment.succeeded");   // applied
        f.webhook("upinet", "evt-kind-0000002", p.paymentId(), "payment.succeeded");   // duplicate
        assertEquals(1L, f.bus.countsByType().get("webhook.ignored"));
        assertEquals(1L, f.bus.countsByType().get("webhook.applied"));
        assertEquals(1L, f.bus.countsByType().get("webhook.duplicate"));
    }

    @Test
    void aFailingListenerNeverBreaksThePaymentAndOthersStillObserve() {
        FaultyListener faulty = new FaultyListener();
        faulty.setEnabled(true);
        f.bus.subscribe(faulty);
        PayResult r = f.paidCard("key-obs-0000004");
        assertEquals("SUCCEEDED", r.payment().status());
        assertTrue(f.bus.listenerFailures() > 0);
        assertEquals(3, f.audit.trail(r.payment().paymentId()).size());
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        f.pay("key-reset-000001", "O1", "UPI", "ok001@payplay");
        assertEquals("applied", f.webhook("upinet", "evt-reset-000001", "PAY-000001", "payment.succeeded").result());
        assertEquals("RFD-000001", f.service.refund(new RefundCommand("key-reset-rfd01", "PAY-000001", 100L, "x")).refund().refundId());
        assertTrue(f.idempotency.size() > 0);

        f.service.reset();

        assertEquals(0, f.idempotency.size());
        assertEquals(0, f.service.paymentCount());
        assertError(404, "payment_not_found", () -> f.service.get("PAY-000001"));
        assertEquals(List.of(), f.service.forOrder("O1"));

        // the same key is usable again, ids restart at 1, the event id is no longer a duplicate,
        // and the order is not considered paid any more
        f.upi.thenCharge(ProviderResult.pending("up-2"));
        PayResult again = f.pay("key-reset-000001", "O1", "UPI", "ok001@payplay");
        assertTrue(again.created());
        assertEquals("PAY-000001", again.payment().paymentId());
        assertEquals("applied", f.webhook("upinet", "evt-reset-000001", "PAY-000001", "payment.succeeded").result());
        assertEquals("RFD-000001", f.service.refund(new RefundCommand("key-reset-rfd01", "PAY-000001", 100L, "x")).refund().refundId());
        assertEquals(2, f.upi.chargeCalls());
    }
}
