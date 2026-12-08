package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Happy paths of the three methods and the read side (get, forOrder, events, providers). */
class PaymentHappyPathTest {

    private final PayFixture f = PayFixture.standard();

    @Test
    void cardPaymentSucceedsWithFeeMaskAndTimestamps() {
        PayResult r = f.paidCard("key-card-0001");
        PaymentView p = r.payment();
        assertTrue(r.created());
        assertFalse(r.replayed());
        assertEquals("PAY-000001", p.paymentId());
        assertEquals("O1", p.orderId());
        assertEquals(99_900L, p.amount());
        assertEquals("INR", p.currency());
        assertEquals("CARD", p.method());
        assertEquals("***001", p.instrumentMask());
        assertEquals("cardco", p.provider());
        assertEquals(1998L, p.fee());
        assertEquals("SUCCEEDED", p.status());
        assertEquals(0L, p.refundedAmount());
        assertNull(p.failureCode());
        assertEquals("2026-01-05T10:00:00Z", p.createdAt());
        assertEquals("2026-01-05T10:00:00Z", p.updatedAt());
        assertEquals(1, f.card.chargeCalls());
        assertEquals("PAY-000001", f.card.charges().get(0).merchantRef());
    }

    @Test
    void upiPaymentStaysPendingBecauseTheProviderIsAsynchronous() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-upi-0001", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", p.status());
        assertEquals("upinet", p.provider());
        assertEquals(0L, p.fee());
        assertEquals("***001@payplay", p.instrumentMask());
    }

    @Test
    void walletPaymentUsesTheWalletProviderAndItsFee() {
        PaymentView p = f.pay("key-wal-0001", "O3", "WALLET", "wal_ok_007").payment();
        assertEquals("SUCCEEDED", p.status());
        assertEquals("walletly", p.provider());
        assertEquals(4_950L, p.amount());
        assertEquals(999L, p.fee());
        assertEquals("***007", p.instrumentMask());
    }

    @Test
    void declinedPaymentIsAResourceWithAFailureCode() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        PaymentView p = f.pay("key-dec-0001", "O1", "CARD", "tok_card_decline_001").payment();
        assertEquals("DECLINED", p.status());
        assertEquals("insufficient_funds", p.failureCode());
    }

    @Test
    void readSideListsPaymentsAndEventsInOrder() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.pay("key-first-001", "O1", "CARD", "tok_card_decline_001");
        f.paidCard("key-second-01");

        List<PaymentView> forOrder = f.service.forOrder("O1");
        assertEquals(List.of("PAY-000001", "PAY-000002"), forOrder.stream().map(PaymentView::paymentId).toList());
        assertEquals(List.of(), f.service.forOrder("O2"));
        assertEquals("SUCCEEDED", f.service.get("PAY-000002").status());

        List<PaymentEventView> events = f.service.events("PAY-000002");
        assertEquals(2, events.size());
        assertEquals(1, events.get(0).seq());
        assertEquals("CREATED", events.get(0).from());
        assertEquals("PENDING", events.get(0).to());
        assertEquals("SENT", events.get(0).trigger());
        assertEquals(2, events.get(1).seq());
        assertEquals("PENDING", events.get(1).from());
        assertEquals("SUCCEEDED", events.get(1).to());
        assertEquals("PROVIDER_SUCCESS", events.get(1).trigger());
    }

    @Test
    void readSideRejectsBadAndUnknownIds() {
        assertError(400, "invalid_payment_id", () -> f.service.get("PAY-1"));
        assertError(400, "invalid_payment_id", () -> f.service.events("pay-000001"));
        assertError(404, "payment_not_found", () -> f.service.get("PAY-000042"));
        assertError(404, "payment_not_found", () -> f.service.events("PAY-000042"));
        assertError(400, "invalid_order_id", () -> f.service.forOrder("order-1"));
        assertError(404, "unknown_order", () -> f.service.forOrder("O9"));
    }

    @Test
    void providersViewIsAscendingAndDescribesTheRegistry() {
        List<ProviderView> views = f.service.providers();
        assertEquals(List.of("cardco", "upinet", "walletly"), views.stream().map(ProviderView::name).toList());
        assertEquals(List.of("CARD"), views.get(0).methods());
        assertFalse(views.get(0).asynchronous());
        assertTrue(views.get(1).asynchronous());
        assertEquals("test flat 1998", views.get(0).fee());
    }
}
