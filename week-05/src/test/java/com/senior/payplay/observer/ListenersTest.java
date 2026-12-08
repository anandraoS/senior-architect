package com.senior.payplay.observer;

import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ReceiptListener, AuditTrailListener, CounterListener and FaultyListener, alone and on a bus. */
class ListenersTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static PaymentDomainEvent created(String id) {
        return new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_CREATED, id, "O1", "created", NOW);
    }

    private static PaymentDomainEvent changed(String id, PaymentStatus from, PaymentStatus to, PaymentTrigger t) {
        return new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, id, "O1",
                PaymentDomainEvent.stateChangeDetail(from, to, t), NOW);
    }

    // ---- ReceiptListener ----

    @Test
    void receiptIsIssuedOnTheFirstTransitionToSucceededOnly() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(created("PAY-000001"));
        listener.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt("PAY-000001").isEmpty());
        listener.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        assertEquals(1, listener.issued());
        Receipt r = listener.receipt("PAY-000001").orElseThrow();
        assertEquals("RCT-000001", r.receiptNumber());
        assertEquals("PAY-000001", r.paymentId());
        assertEquals("O1", r.orderId());
        assertEquals(NOW, r.issuedAt());
    }

    @Test
    void repeatedSucceededEventsIssueExactlyOneReceiptAndKeepTheFirst() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(changed("PAY-000002", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        Receipt first = listener.receipt("PAY-000002").orElseThrow();
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000002", "O1",
                "PENDING->SUCCEEDED via RECONCILED_SUCCESS", Instant.parse("2026-02-02T00:00:00Z")));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.WEBHOOK_DUPLICATE, "PAY-000002", "O1", "dup", NOW));
        assertEquals(1, listener.issued());
        assertEquals(first, listener.receipt("PAY-000002").orElseThrow());
    }

    @Test
    void providerSuccessAndReconciledSuccessBothCountAndOtherTargetsDoNot() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        listener.onEvent(changed("PAY-000002", PaymentStatus.UNKNOWN, PaymentStatus.SUCCEEDED,
                PaymentTrigger.RECONCILED_SUCCESS));
        listener.onEvent(changed("PAY-000003", PaymentStatus.PENDING, PaymentStatus.DECLINED,
                PaymentTrigger.PROVIDER_DECLINE));
        listener.onEvent(changed("PAY-000004", PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDED,
                PaymentTrigger.REFUND_FULL));
        listener.onEvent(changed("PAY-000005", PaymentStatus.SUCCEEDED, PaymentStatus.PARTIALLY_REFUNDED,
                PaymentTrigger.REFUND_PARTIAL));
        assertEquals(2, listener.issued());
        assertTrue(listener.receipt("PAY-000001").isPresent());
        assertTrue(listener.receipt("PAY-000002").isPresent());
        assertTrue(listener.receipt("PAY-000003").isEmpty());
        assertTrue(listener.receipt("PAY-000004").isEmpty());
        assertTrue(listener.receipt("PAY-000005").isEmpty());
    }

    @Test
    void receiptTakesAmountCurrencyAndProviderFromTheLookupAndClearForgetsReceipts() {
        Payment p = new Payment("PAY-000007", "key-0000007", "fp", new Order("O2", 250_000L, "INR"),
                PaymentMethod.UPI, "***001@payplay", 0L, NOW);
        p.assignProvider("upinet");
        ReceiptListener listener = new ReceiptListener(id -> id.equals(p.id()) ? Optional.of(p) : Optional.empty());
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000007", "O2",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW));
        Receipt r = listener.receipt("PAY-000007").orElseThrow();
        assertEquals("RCT-000007", r.receiptNumber());
        assertEquals(250_000L, r.amount());
        assertEquals("INR", r.currency());
        assertEquals("upinet", r.provider());
        listener.clear();
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt("PAY-000007").isEmpty());
    }

    @Test
    void receiptListenerIgnoresEventsWithoutPaymentIdAndToleratesGarbageDetails() {
        ReceiptListener listener = new ReceiptListener();
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, null, "O1",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000001", "O1",
                null, NOW));
        listener.onEvent(new PaymentDomainEvent(PaymentDomainEvent.PAYMENT_STATE_CHANGED, "PAY-000001", "O1",
                "garbage", NOW));
        assertEquals(0, listener.issued());
        assertTrue(listener.receipt(null).isEmpty());
    }

    @Test
    void oneReceiptPerPaymentOnABusEvenWhenAnotherListenerFails() {
        PaymentEventBus bus = new PaymentEventBus();
        ReceiptListener receipts = new ReceiptListener();
        FaultyListener faulty = new FaultyListener();
        faulty.setEnabled(true);
        bus.subscribe(faulty); // fails first, the receipt listener behind it must still run
        bus.subscribe(receipts);
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.RECONCILED_SUCCESS));
        assertEquals(1, receipts.issued());
        assertEquals(2, bus.listenerFailures());
    }

    // ---- AuditTrailListener ----

    @Test
    void auditTrailKeepsEventsPerPaymentInArrivalOrder() {
        AuditTrailListener audit = new AuditTrailListener();
        audit.onEvent(created("PAY-000001"));
        audit.onEvent(created("PAY-000002"));
        audit.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        audit.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        List<PaymentDomainEvent> trail = audit.trail("PAY-000001");
        assertEquals(List.of("payment.created", "payment.state_changed", "payment.state_changed"),
                trail.stream().map(PaymentDomainEvent::type).toList());
        assertEquals(1, audit.trail("PAY-000002").size());
        assertTrue(audit.trail("PAY-999999").isEmpty());
        assertTrue(audit.trail(null).isEmpty());
    }

    @Test
    void auditTrailReturnsACopyIgnoresEventsWithoutPaymentIdAndClears() {
        AuditTrailListener audit = new AuditTrailListener();
        audit.onEvent(created("PAY-000001"));
        audit.onEvent(new PaymentDomainEvent("webhook.ignored", null, "O1", "no payment", NOW));
        List<PaymentDomainEvent> trail = audit.trail("PAY-000001");
        assertThrows(UnsupportedOperationException.class, () -> trail.add(created("PAY-000001")));
        audit.onEvent(created("PAY-000001"));
        assertEquals(1, trail.size(), "an earlier copy does not grow");
        assertEquals(2, audit.trail("PAY-000001").size());
        audit.clear();
        assertTrue(audit.trail("PAY-000001").isEmpty());
    }

    // ---- CounterListener ----

    @Test
    void counterListenerCountsPerTypeSortedAndClears() {
        CounterListener counter = new CounterListener();
        counter.onEvent(created("PAY-000001"));
        counter.onEvent(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        counter.onEvent(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.FAILED,
                PaymentTrigger.PROVIDER_FAILURE));
        Map<String, Long> counts = counter.counts();
        assertEquals(List.of("payment.created", "payment.state_changed"), List.copyOf(counts.keySet()));
        assertEquals(1L, counts.get("payment.created"));
        assertEquals(2L, counts.get("payment.state_changed"));
        counter.clear();
        assertTrue(counter.counts().isEmpty());
    }

    // ---- FaultyListener ----

    @Test
    void faultyListenerIsDisabledByDefaultAndThrowsOnlyWhileEnabled() {
        FaultyListener faulty = new FaultyListener();
        assertFalse(faulty.enabled());
        faulty.onEvent(created("PAY-000001")); // no exception while disabled
        faulty.setEnabled(true);
        assertTrue(faulty.enabled());
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> faulty.onEvent(created("PAY-000001")));
        assertNotNull(ex.getMessage());
        faulty.setEnabled(false);
        faulty.onEvent(created("PAY-000001"));
    }

    @Test
    void faultyListenerNeverBreaksTheBusAndTheOtherListenersStillCountEveryEvent() {
        PaymentEventBus bus = new PaymentEventBus();
        FaultyListener faulty = new FaultyListener();
        CounterListener counter = new CounterListener();
        AuditTrailListener audit = new AuditTrailListener();
        bus.subscribe(counter);
        bus.subscribe(faulty);
        bus.subscribe(audit);
        faulty.setEnabled(true);
        bus.publish(created("PAY-000001"));
        bus.publish(changed("PAY-000001", PaymentStatus.CREATED, PaymentStatus.PENDING, PaymentTrigger.SENT));
        bus.publish(changed("PAY-000001", PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                PaymentTrigger.PROVIDER_SUCCESS));
        assertEquals(3, bus.listenerFailures());
        assertEquals(1L, counter.counts().get("payment.created"));
        assertEquals(2L, counter.counts().get("payment.state_changed"));
        assertEquals(3, audit.trail("PAY-000001").size());
        assertEquals(2L, bus.countsByType().get("payment.state_changed"));
    }
}
