package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Failover only on NOT_PROCESSED; never after UNKNOWN or DECLINED (a second provider could charge twice). */
class FailoverTest {

    private final PayFixture failover = new PayFixture(true, true, 3000, 0);
    private final PayFixture single = new PayFixture(true, false, 3000, 0);

    @Test
    void notProcessedFailsOverToTheNextCandidate() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000001").payment();
        assertEquals("SUCCEEDED", p.status());
        assertEquals("zenpay", p.provider());
        assertEquals(1, failover.card.chargeCalls());
        assertEquals(1, failover.card2.chargeCalls());
        // documented simplification: the fee is the FIRST candidate's, not updated after the failover
        assertEquals(1998L, p.fee());
        assertEquals(1L, failover.eventsOfType(p.paymentId(), "payment.failover"));
        PaymentDomainEvent event = failover.audit.trail(p.paymentId()).stream()
                .filter(e -> e.type().equals("payment.failover")).findFirst().orElseThrow();
        assertTrue(event.detail().contains("cardco") && event.detail().contains("zenpay"), event.detail());
    }

    @Test
    void sentIsAppliedOnlyOnceEvenAfterAFailover() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000002").payment();
        List<PaymentEventView> events = failover.service.events(p.paymentId());
        assertEquals(List.of("SENT", "PROVIDER_SUCCESS"), events.stream().map(PaymentEventView::trigger).toList());
        assertEquals(2L, failover.eventsOfType(p.paymentId(), "payment.state_changed"));
    }

    @Test
    void notProcessedOnTheLastCandidateFailsThePaymentWithThatCode() {
        failover.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        failover.card2.thenCharge(ProviderResult.notProcessed("zen_down", "down"));
        PaymentView p = failover.paidCard("key-fo-0000003").payment();
        assertEquals("FAILED", p.status());
        assertEquals("zen_down", p.failureCode());
        assertEquals("zenpay", p.provider());
        assertEquals(1L, failover.eventsOfType(p.paymentId(), "payment.failover"));
    }

    @Test
    void anUnknownOutcomeNeverFailsOver() {
        failover.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        PaymentView p = failover.paidCard("key-fo-0000004").payment();
        assertEquals("UNKNOWN", p.status());
        assertEquals("cardco", p.provider());
        assertEquals(0, failover.card2.chargeCalls());
        assertEquals(0L, failover.eventsOfType(p.paymentId(), "payment.failover"));
    }

    @Test
    void aDeclineNeverFailsOver() {
        failover.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        PaymentView p = failover.paidCard("key-fo-0000005").payment();
        assertEquals("DECLINED", p.status());
        assertEquals("insufficient_funds", p.failureCode());
        assertEquals(0, failover.card2.chargeCalls());
    }

    @Test
    void withoutFailoverRoutingOnlyTheFirstProviderIsTried() {
        single.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = single.paidCard("key-fo-0000006").payment();
        assertEquals("FAILED", p.status());
        assertEquals("card_down", p.failureCode());
        assertEquals(0, single.card2.chargeCalls());
    }

    @Test
    void aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown() {
        failover.card2.thenCharge(ProviderResult.notProcessed("zen_down", "down"));
        PaymentView p = failover.pay("key-fo-0000007", "O1", "CARD", "tok_card_ok_001", "zenpay", 0).payment();
        assertEquals("FAILED", p.status());
        assertEquals("zenpay", p.provider());
        assertEquals(0, failover.card.chargeCalls());
    }
}
