package com.senior.payplay.legacy;

import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behaviour of the coupled baseline against a REAL {@link VendorSimulators} (with a no-op webhook emitter, as the
 * baseline has no webhook support). Each test that shows a deliberate defect says which one. GENERATED / NOT EXECUTED.
 */
class LegacyPaymentProcessorTest {

    private static final String CARD_OK = "tok_card_ok_001";

    private VendorSimulators vendors;
    private LegacyPaymentProcessor legacy;

    @BeforeEach
    void setUp() {
        vendors = new VendorSimulators((provider, body) -> { });
        legacy = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 2000);
    }

    @AfterEach
    void tearDown() {
        legacy.close();
        vendors.close();
    }

    private static PayCommand pay(String key, String order, long amount, String method, String instrument) {
        return new PayCommand(key, order, amount, "INR", method, instrument, null, 0L);
    }

    private PayResult payCard(String key) {
        return legacy.pay(pay(key, "O1", 99900, "CARD", CARD_OK));
    }

    private VendorSnapshot snapshot(String name) {
        for (VendorSnapshot s : vendors.snapshots()) {
            if (s.name().equals(name)) {
                return s;
            }
        }
        throw new AssertionError("no vendor " + name);
    }

    private static PayPlayException failure(Runnable action) {
        return assertThrows(PayPlayException.class, action::run);
    }

    // ------------------------------------------------------------------------------------------ happy paths

    @Test
    void cardHappyPathSucceedsWithPlausibleView() {
        PayResult result = payCard("legacy-key-0001");
        assertTrue(result.created());
        assertFalse(result.replayed());
        PaymentView v = result.payment();
        assertEquals("PAY-000001", v.paymentId());
        assertEquals("O1", v.orderId());
        assertEquals(99900L, v.amount());
        assertEquals("INR", v.currency());
        assertEquals("CARD", v.method());
        assertEquals("***001", v.instrumentMask());
        assertEquals("cardco", v.provider());
        assertEquals(1998L, v.fee());
        assertEquals("SUCCEEDED", v.status());
        assertEquals(0L, v.refundedAmount());
        assertNull(v.failureCode());
        assertTrue(v.createdAt().matches("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$"), v.createdAt());
        assertEquals(1, snapshot("cardco").charges());
        assertEquals(v, legacy.get("PAY-000001"));
    }

    @Test
    void walletHappyPathSucceedsWithOnePercentFee() {
        PaymentView v = legacy.pay(pay("legacy-key-0002", "O1", 99900, "WALLET", "wal_ok_001")).payment();
        assertEquals("SUCCEEDED", v.status());
        assertEquals("walletly", v.provider());
        assertEquals(999L, v.fee());
        assertEquals("***001", v.instrumentMask());
        assertEquals(1, snapshot("walletly").charges());
    }

    @Test
    @Timeout(20)
    void upiBlockingPollSucceedsWithinItsBoundForAFastConfirmation() {
        long begin = System.nanoTime();
        PaymentView v = legacy.pay(pay("legacy-key-0003", "O1", 99900, "UPI", "ok001@payplay")).payment();
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        assertEquals("SUCCEEDED", v.status());
        assertEquals("upinet", v.provider());
        assertEquals(0L, v.fee());
        assertEquals("***001@payplay", v.instrumentMask());
        assertEquals(1, snapshot("upinet").charges());
        // the request thread was blocked until the vendor confirmed (about 200 ms), but never past the 2500 ms bound
        assertTrue(elapsedMs < 2900, "elapsed " + elapsedMs);
    }

    @Test
    @Timeout(20)
    void upiSlowConfirmationStillFitsTheBoundButBlocksForAboutASecondAndAHalf() {
        long begin = System.nanoTime();
        PaymentView v = legacy.pay(pay("legacy-key-0004", "O1", 99900, "UPI", "slow001@payplay")).payment();
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        assertEquals("SUCCEEDED", v.status());
        // the vendor confirms after 1500 ms; the lower bound is generous (defect: the thread was held that long)
        assertTrue(elapsedMs >= 1000, "elapsed " + elapsedMs);
        assertTrue(elapsedMs < 2900, "elapsed " + elapsedMs);
    }

    // --------------------------------------------------------------------------------------- declines and errors

    @Test
    void cardAndWalletDeclinesAreDeclinedWithTheVendorReason() {
        PaymentView card = legacy.pay(pay("legacy-key-0005", "O1", 99900, "CARD", "tok_card_decline_001")).payment();
        assertEquals("DECLINED", card.status());
        assertEquals("insufficient_funds", card.failureCode());
        PaymentView wallet = legacy.pay(pay("legacy-key-0006", "O1", 99900, "WALLET", "wal_low_001")).payment();
        assertEquals("DECLINED", wallet.status());
        assertEquals("insufficient_balance", wallet.failureCode());
        assertEquals(0, snapshot("cardco").charges());
        assertEquals(0, snapshot("walletly").charges());
    }

    @Test
    @Timeout(20)
    void upiDeclineIsDeclinedAfterThePoll() {
        PaymentView v = legacy.pay(pay("legacy-key-0007", "O1", 99900, "UPI", "fail001@payplay")).payment();
        assertEquals("DECLINED", v.status());
        assertEquals(0, snapshot("upinet").charges());
    }

    @Test
    void invalidInstrumentIsRejectedWithTheSameCodeAndNeverReachesAVendor() {
        String[][] cases = {
                {"CARD", "4111111111111111"},
                {"CARD", "tok_card_nope_001"},
                {"CARD", null},
                {"UPI", "ok001@bank"},
                {"UPI", "tok_card_ok_001"},
                {"WALLET", "wal_ok_01"},
                {"WALLET", "tok_card_ok_001"},
        };
        for (String[] c : cases) {
            PayPlayException e = failure(() -> legacy.pay(pay("legacy-key-0008", "O1", 99900, c[0], c[1])));
            assertEquals(400, e.httpStatus(), c[0] + " " + c[1]);
            assertEquals("invalid_instrument", e.code());
            assertFalse(e.getMessage().contains("4111"), "the instrument is never echoed");
        }
        for (VendorSnapshot s : vendors.snapshots()) {
            assertEquals(0, s.charges(), s.name());
        }
    }

    @Test
    void unsupportedMethodAndInvalidRequestUseTheSameCodesAsTheRefactoredEngine() {
        assertEquals("unsupported_method",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 99900, "BITCOIN", CARD_OK))).code());
        assertEquals("unsupported_method",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 99900, null, CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 0, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "O1", 10000001, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(pay("legacy-key-0009", "ORDER-1", 99900, "CARD", CARD_OK))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.pay(new PayCommand("legacy-key-0009", "O1", null, "INR", "CARD", CARD_OK, null, 0L)))
                        .code());
    }

    @Test
    void vendorOutageIsFailedWithoutAnyFailover() {
        vendors.setMode("cardco", VendorMode.DOWN, 0);
        PaymentView v = payCard("legacy-key-0010").payment();
        assertEquals("FAILED", v.status());
        assertEquals("provider_down", v.failureCode());
        assertEquals(0, snapshot("cardco").charges());
        assertEquals(0, snapshot("zenpay").charges(), "no routing choice, no failover");
    }

    // -------------------------------------------------------------------------------- defect 1: no idempotency

    @Test
    void twentyRequestsWithTheSameKeyChargeTwentyTimes() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            PayResult r = payCard("same-key-for-all");
            assertTrue(r.created());
            assertFalse(r.replayed());
            ids.add(r.payment().paymentId());
        }
        assertEquals(20, ids.size());
        VendorSnapshot cardco = snapshot("cardco");
        assertEquals(20, cardco.charges(), "the vendor charged once per request: the defect");
        assertEquals(20, cardco.uniqueMerchantRefs(), "a fresh LEG-n reference per request defeats vendor-side dedupe");
        assertEquals(20 * 99900L, cardco.chargedTotal());
    }

    @Test
    @Timeout(60)
    void concurrentDuplicatesAreAllChargedAndGetDistinctIds() throws Exception {
        int n = 12;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<PayResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return payCard("concurrent-same-key");
                }));
            }
            start.countDown();
            Set<String> ids = new HashSet<>();
            for (Future<PayResult> f : futures) {
                ids.add(f.get(30, TimeUnit.SECONDS).payment().paymentId());
            }
            assertEquals(n, ids.size(), "the id sequence is thread safe even though nothing else is");
        } finally {
            start.countDown();
            pool.shutdownNow();
        }
        assertEquals(n, snapshot("cardco").charges());
    }

    // ----------------------------------------------------------------------- defect 3: timeout treated as FAILED

    @Test
    @Timeout(30)
    void timeoutIsFailedAndTheCustomersRetryChargesAgain() {
        LegacyPaymentProcessor fast = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 300);
        try {
            long begin = System.nanoTime();
            PaymentView first = fast.pay(pay("retry-key-0001", "O1", 99900, "CARD", "tok_card_late_001")).payment();
            long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
            assertEquals("FAILED", first.status(), "no UNKNOWN state: the timeout is a failure");
            assertEquals("provider_timeout", first.failureCode());
            assertTrue(elapsedMs < 1400, "the wait is bounded by its own timeout, elapsed " + elapsedMs);
            // 'late' records the charge BEFORE it sleeps: the vendor holds a real charge for a FAILED payment
            assertEquals(1, snapshot("cardco").charges());

            PaymentView retry = fast.pay(pay("retry-key-0002", "O1", 99900, "CARD", "tok_card_late_001")).payment();
            assertEquals("FAILED", retry.status());
            VendorSnapshot cardco = snapshot("cardco");
            assertEquals(2, cardco.charges(), "the retry charged again");
            assertEquals(2, cardco.uniqueMerchantRefs(), "two different LEG references for one order");
        } finally {
            fast.close();
        }
    }

    @Test
    @Timeout(30)
    void walletTimeoutIsFailedAndRecordsNoCharge() {
        LegacyPaymentProcessor fast = new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 300);
        try {
            PaymentView v = fast.pay(pay("retry-key-0003", "O1", 99900, "WALLET", "wal_timeout_001")).payment();
            assertEquals("FAILED", v.status());
            assertEquals("provider_timeout", v.failureCode());
            assertEquals(0, snapshot("walletly").charges(), "the interrupted vendor call recorded nothing");
        } finally {
            fast.close();
        }
    }

    // ---------------------------------------------------------------------------- defect 2: no order guard

    @Test
    void noOrderGuardTwoPaymentsForTheSameOrderBothSucceed() {
        PaymentView a = payCard("order-key-0001").payment();
        PaymentView b = legacy.pay(pay("order-key-0002", "O1", 99900, "WALLET", "wal_ok_001")).payment();
        assertEquals("SUCCEEDED", a.status());
        assertEquals("SUCCEEDED", b.status());
        List<PaymentView> forOrder = legacy.forOrder("O1");
        assertEquals(2, forOrder.size());
        assertEquals("PAY-000001", forOrder.get(0).paymentId());
        assertEquals("PAY-000002", forOrder.get(1).paymentId());
    }

    @Test
    void noOrderAmountCheckAnyAmountInRangeIsCharged() {
        PaymentView v = legacy.pay(pay("order-key-0003", "O1", 5, "CARD", CARD_OK)).payment();
        assertEquals("SUCCEEDED", v.status());
        assertEquals(5L, v.amount());
        assertEquals(0L, v.fee(), "inline fee arithmetic rounds down: 5 * 200 / 10000");
        assertEquals(1, snapshot("cardco").charges());
    }

    // ---------------------------------------------------------------------------------- defect 6: over-refund

    @Test
    void overRefundAcrossCallsIsPossible() {
        PaymentView paid = payCard("refund-key-0001").payment();
        RefundResult first = legacy.refund(new RefundCommand("refund-key-0002", paid.paymentId(), 99900L, "first"));
        assertEquals("REFUNDED", first.refund().paymentStatus());
        assertEquals(99900L, first.refund().refundedAmount());
        assertFalse(first.replayed());

        // a second full refund is accepted: the check is per call, never cumulative
        RefundResult second = legacy.refund(new RefundCommand("refund-key-0003", paid.paymentId(), 99900L, "second"));
        assertEquals(199800L, second.refund().refundedAmount());
        assertEquals(199800L, legacy.get(paid.paymentId()).refundedAmount());
        assertTrue(second.refund().refundedAmount() > paid.amount());
        assertFalse(first.refund().refundId().equals(second.refund().refundId()));

        VendorSnapshot cardco = snapshot("cardco");
        assertEquals(2, cardco.refunds());
        assertEquals(199800L, cardco.refundedTotal(), "the vendor paid out twice the captured amount");
    }

    @Test
    void partialRefundsAccumulateWithOverwrittenStatusStrings() {
        PaymentView paid = payCard("refund-key-0004").payment();
        RefundResult part = legacy.refund(new RefundCommand("refund-key-0005", paid.paymentId(), 30000L, "partial"));
        assertEquals("PARTIALLY_REFUNDED", part.refund().paymentStatus());
        RefundResult rest = legacy.refund(new RefundCommand("refund-key-0006", paid.paymentId(), 69900L, "rest"));
        assertEquals("REFUNDED", rest.refund().paymentStatus());
        assertEquals("REFUNDED", legacy.get(paid.paymentId()).status());
    }

    @Test
    void refundValidationIsOnlyPerCall() {
        PaymentView paid = payCard("refund-key-0007").payment();
        String id = paid.paymentId();
        assertEquals("refund_exceeds_captured",
                failure(() -> legacy.refund(new RefundCommand("k", id, 99901L, "too much"))).code());
        assertEquals("invalid_refund_amount",
                failure(() -> legacy.refund(new RefundCommand("k", id, 0L, "zero"))).code());
        assertEquals("invalid_refund_amount",
                failure(() -> legacy.refund(new RefundCommand("k", id, null, "none"))).code());
        assertEquals("invalid_request",
                failure(() -> legacy.refund(new RefundCommand("k", id, 100L, ""))).code());
        assertEquals("payment_not_found",
                failure(() -> legacy.refund(new RefundCommand("k", "PAY-000099", 100L, "x"))).code());
        assertEquals("invalid_payment_id",
                failure(() -> legacy.refund(new RefundCommand("k", "PAY-9", 100L, "x"))).code());
        assertEquals(0, snapshot("cardco").refunds());
    }

    @Test
    void refundOfADeclinedPaymentIsOnlyStoppedByTheVendorNotByAStateCheck() {
        PaymentView declined = legacy.pay(pay("refund-key-0008", "O1", 99900, "CARD", "tok_card_decline_001")).payment();
        PayPlayException e = failure(() ->
                legacy.refund(new RefundCommand("refund-key-0009", declined.paymentId(), 100L, "why")));
        assertEquals(422, e.httpStatus());
        assertEquals("refund_declined", e.code());
    }

    // ------------------------------------------------------------------------------------------------- stubs

    @Test
    void webhookIsNotSupportedAndAnswersNotFound() {
        PayPlayException e = assertThrows(PayPlayException.class,
                () -> legacy.webhook("upinet", "0".repeat(64), "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertEquals(404, e.httpStatus());
        assertEquals("not_found", e.code());
    }

    @Test
    void reconcileEventsAndProvidersAreStubs() {
        PaymentView v = payCard("stub-key-0001").payment();
        ReconcileReport report = legacy.reconcile();
        assertEquals(0, report.examined());
        assertEquals(0, report.resolved());
        assertEquals(0, report.stillUnknown());
        assertTrue(report.items().isEmpty());
        assertTrue(report.ledgerMismatches().isEmpty());

        assertTrue(legacy.events(v.paymentId()).isEmpty(), "no history is kept");
        assertEquals("payment_not_found", failure(() -> legacy.events("PAY-000099")).code());

        List<ProviderView> providers = legacy.providers();
        assertEquals(3, providers.size());
        assertEquals("cardco", providers.get(0).name());
        assertEquals(List.of("CARD"), providers.get(0).methods());
        assertFalse(providers.get(0).asynchronous());
        assertEquals("upinet", providers.get(1).name());
        assertTrue(providers.get(1).asynchronous());
        assertEquals("walletly", providers.get(2).name());
        assertEquals(List.of("WALLET"), providers.get(2).methods());
    }

    // --------------------------------------------------------------------------------------- ids, reset, lookups

    @Test
    void paymentIdsRestartAfterReset() {
        assertEquals("PAY-000001", payCard("reset-key-0001").payment().paymentId());
        assertEquals("PAY-000002", payCard("reset-key-0002").payment().paymentId());
        legacy.reset();
        assertEquals("payment_not_found", failure(() -> legacy.get("PAY-000001")).code());
        assertTrue(legacy.forOrder("O1").isEmpty());
        assertEquals("PAY-000001", payCard("reset-key-0003").payment().paymentId());
    }

    @Test
    void lookupsValidateIdsAndReportUnknownPayments() {
        assertEquals("invalid_payment_id", failure(() -> legacy.get("PAY-1")).code());
        assertEquals("invalid_payment_id", failure(() -> legacy.get(null)).code());
        assertEquals("payment_not_found", failure(() -> legacy.get("PAY-000001")).code());
        assertEquals("invalid_order_id", failure(() -> legacy.forOrder("order-1")).code());
        assertTrue(legacy.forOrder("O3").isEmpty());
    }

    @Test
    void constructorRejectsANonPositiveTimeout() {
        assertThrows(IllegalArgumentException.class, () -> new LegacyPaymentProcessor(Clock.systemUTC(), vendors, 0));
    }
}
