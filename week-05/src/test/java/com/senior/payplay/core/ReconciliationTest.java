package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ReconcileItem;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Timeout -> UNKNOWN, reconciliation resolving it, and the ledger comparison. */
class ReconciliationTest {

    private final PayFixture f = PayFixture.standard();

    private PaymentView timeoutPayment() {
        f.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        PaymentView p = f.paidCard("key-timeout-001").payment();
        assertEquals("UNKNOWN", p.status());
        return p;
    }

    @Test
    void aTimeoutLeavesTheExplicitUnknownStateWithoutAFailureCode() {
        PaymentView p = timeoutPayment();
        assertEquals("cardco", p.provider());
        assertNull(p.failureCode());
        assertEquals(1, f.service.events(p.paymentId()).stream().filter(e -> e.to().equals("UNKNOWN")).count());
    }

    @Test
    void reconciliationResolvesAnUnknownPaymentToSuccessWhenTheVendorCharged() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.approved("v-1"));

        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(1, report.resolved());
        assertEquals(0, report.stillUnknown());
        ReconcileItem item = report.items().get(0);
        assertEquals(p.paymentId(), item.paymentId());
        assertEquals("cardco", item.provider());
        assertEquals("UNKNOWN", item.before());
        assertEquals("SUCCEEDED", item.after());
        assertEquals(List.of(), report.ledgerMismatches());
        assertEquals("SUCCEEDED", f.service.get(p.paymentId()).status());
        assertEquals(1, f.receipts.issued());
        assertEquals(1L, f.eventsOfType(p.paymentId(), "reconcile.resolved"));
    }

    @Test
    void reconciliationResolvesToFailureWhenTheVendorHasNoRecord() {
        PaymentView p = timeoutPayment(); // the fake has no ledger entry: queryStatus answers NOT_PROCESSED
        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.resolved());
        PaymentView after = f.service.get(p.paymentId());
        assertEquals("FAILED", after.status());
        assertEquals("not_found_at_provider", after.failureCode());
        assertEquals(List.of(), report.ledgerMismatches());
        // the order is free again
        assertEquals("SUCCEEDED", f.paidCard("key-retry-00001").payment().status());
    }

    @Test
    void reconciliationResolvesToDeclineWhenTheVendorDeclined() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.declined("insufficient_funds", "no"));
        f.service.reconcile();
        PaymentView after = f.service.get(p.paymentId());
        assertEquals("DECLINED", after.status());
        assertEquals("insufficient_funds", after.failureCode());
    }

    @Test
    void anAmbiguousVendorAnswerLeavesThePaymentUnchangedAndCountsItStillUnknown() {
        PaymentView p = timeoutPayment();
        f.card.answerStatus(p.paymentId(), ProviderResult.unknown("provider_timeout", "still slow"));
        ReconcileReport report = f.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(1, report.stillUnknown());
        assertEquals("UNKNOWN", f.service.get(p.paymentId()).status());

        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay("key-pending-001", "O2", "UPI", "ok001@payplay").payment();
        f.upi.answerStatus(pending.paymentId(), ProviderResult.pending("up-1"));
        ReconcileReport second = f.service.reconcile();
        assertEquals(2, second.examined());
        assertEquals(2, second.stillUnknown());
        assertEquals("PENDING", f.service.get(pending.paymentId()).status());
    }

    @Test
    void aLostCallbackIsResolvedByReconciliation() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-never-00001", "O1", "UPI", "never001@payplay").payment();
        f.upi.answerStatus(p.paymentId(), ProviderResult.approved("up-1"));
        f.service.reconcile();
        assertEquals("SUCCEEDED", f.service.get(p.paymentId()).status());
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void onlyPaymentsOldEnoughAreExamined() {
        PayFixture aged = new PayFixture(false, false, 3000, 1000);
        aged.card.thenCharge(ProviderResult.unknown("provider_timeout", "timeout"));
        aged.paidCard("key-aged-000001");
        assertEquals(0, aged.service.reconcile().examined());
        aged.clock.advanceMillis(999);
        assertEquals(0, aged.service.reconcile().examined());
        aged.clock.advanceMillis(1);
        ReconcileReport report = aged.service.reconcile();
        assertEquals(1, report.examined());
        assertEquals(1, report.resolved());
    }

    @Test
    void settledPaymentsAreNotExamined() {
        f.paidCard("key-settled-001");
        ReconcileReport report = f.service.reconcile();
        assertEquals(0, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(List.of(), report.items());
    }

    @Test
    void ledgerMismatchIsReportedWhenTheGatewayFailedButTheVendorCharged() {
        // The gateway believes nothing happened (NOT_PROCESSED) while the vendor's ledger says APPROVED.
        f.card.thenCharge(ProviderResult.notProcessed("card_down", "down"));
        PaymentView p = f.paidCard("key-mismatch-01").payment();
        assertEquals("FAILED", p.status());
        f.card.answerStatus(p.paymentId(), ProviderResult.approved("v-1"));
        assertEquals(List.of("paymentId=PAY-000001 gateway=FAILED vendor=APPROVED"), f.service.reconcile().ledgerMismatches());
    }

    @Test
    void ledgerMismatchIsReportedWhenTheGatewaySucceededButTheVendorHasNoCharge() {
        PaymentView p = f.paidCard("key-mismatch-02").payment();
        f.card.answerStatus(p.paymentId(), ProviderResult.notProcessed("no_record", "none"));
        assertEquals(List.of("paymentId=PAY-000001 gateway=SUCCEEDED vendor=NOT_PROCESSED"),
                f.service.reconcile().ledgerMismatches());
    }

    @Test
    void agreeingLedgersGiveAnEmptyMismatchList() {
        f.card.thenCharge(ProviderResult.declined("insufficient_funds", "no"));
        f.paidCard("key-agree-000001"); // DECLINED, the vendor ledger records the decline
        f.paidCard("key-agree-000002"); // SUCCEEDED
        f.service.refund(new RefundCommand("key-agree-rfd01", "PAY-000002", 100L, "partial"));
        ReconcileReport report = f.service.reconcile();
        assertTrue(report.ledgerMismatches().isEmpty(), report.ledgerMismatches().toString());
    }
}
