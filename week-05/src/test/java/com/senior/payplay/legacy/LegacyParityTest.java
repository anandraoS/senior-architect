package com.senior.payplay.legacy;

import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parity between the coupled baseline and a minimal hand-written fake that encodes the EXPECTATIONS of the nine
 * happy-path cases (3 methods x ok, decline, invalid instrument), both driven only through {@link PaymentFacade}. The
 * expectations are written in this test, not taken from {@code PaymentService}, so the test also runs while the
 * refactored engine is being changed. A second test shows where the two engines must differ: idempotency.
 * GENERATED / NOT EXECUTED.
 */
class LegacyParityTest {

    /** One case of the table: the request and the expected outcome ("status:X" or "error:code"). */
    private record Case(String name, String method, String instrument, String expected) {
    }

    private static final List<Case> NINE = List.of(
            new Case("card ok", "CARD", "tok_card_ok_001", "status:SUCCEEDED"),
            new Case("card decline", "CARD", "tok_card_decline_001", "status:DECLINED"),
            new Case("card invalid", "CARD", "4111111111111111", "error:invalid_instrument"),
            new Case("upi ok", "UPI", "ok001@payplay", "status:SUCCEEDED"),
            new Case("upi fail", "UPI", "fail001@payplay", "status:DECLINED"),
            new Case("upi invalid", "UPI", "ok001@bank", "error:invalid_instrument"),
            new Case("wallet ok", "WALLET", "wal_ok_001", "status:SUCCEEDED"),
            new Case("wallet low", "WALLET", "wal_low_001", "status:DECLINED"),
            new Case("wallet invalid", "WALLET", "wal_ok_1", "error:invalid_instrument"));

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

    /** Runs one case through the interface only and reduces the answer to its status class. */
    private static String outcome(PaymentFacade facade, Case c, String key) {
        try {
            PayResult r = facade.pay(new PayCommand(key, "O1", 99900L, "INR", c.method(), c.instrument(), null, 0L));
            return "status:" + r.payment().status();
        } catch (PayPlayException e) {
            return "error:" + e.code();
        }
    }

    @Test
    @Timeout(60)
    void legacyAndTheExpectationFakeAgreeOnAllNineHappyPathCases() {
        PaymentFacade fake = new ExpectationFacade();
        int n = 0;
        for (Case c : NINE) {
            // a fresh order state per case is not needed: the baseline has no order guard (itself a defect)
            String key = "parity-key-" + (++n);
            String fromLegacy = outcome(legacy, c, key);
            String fromFake = outcome(fake, c, key);
            assertEquals(c.expected(), fromFake, "the fake encodes the expectation: " + c.name());
            assertEquals(c.expected(), fromLegacy, "legacy: " + c.name());
            assertEquals(fromFake, fromLegacy, c.name());
        }
        assertEquals(9, n);
        // only the three ok cases moved money: declines and invalid instruments never charge
        long charges = vendors.snapshots().stream().mapToLong(VendorSnapshot::charges).sum();
        assertEquals(3L, charges);
    }

    @Test
    @Timeout(60)
    void theEnginesMustDifferOnIdempotencyAndLegacyShowsIt() {
        PaymentFacade fake = new ExpectationFacade();
        PayCommand same = new PayCommand("parity-same-key", "O1", 99900L, "INR", "CARD", "tok_card_ok_001", null, 0L);

        PayResult fakeFirst = fake.pay(same);
        PayResult fakeSecond = fake.pay(same);
        assertTrue(fakeFirst.created());
        assertTrue(fakeSecond.replayed(), "expectation: a duplicate is a replay of the first payment");
        assertEquals(fakeFirst.payment().paymentId(), fakeSecond.payment().paymentId());

        PayResult legacyFirst = legacy.pay(same);
        PayResult legacySecond = legacy.pay(same);
        assertTrue(legacySecond.created());
        assertFalse(legacySecond.replayed(), "the baseline has no replay");
        assertNotEquals(legacyFirst.payment().paymentId(), legacySecond.payment().paymentId());
        assertEquals("SUCCEEDED", legacyFirst.payment().status(), "same status class, different payment count");
        assertEquals("SUCCEEDED", legacySecond.payment().status());
        VendorSnapshot cardco = vendors.snapshots().stream().filter(s -> s.name().equals("cardco")).findFirst().orElseThrow();
        assertEquals(2, cardco.charges());
    }

    /**
     * Minimal fake of the expectations: no vendors, no state machine; it answers from the table of the grammar of each
     * method and replays by idempotency key. Everything else is not part of the nine cases.
     */
    private static final class ExpectationFacade implements PaymentFacade {
        private final Map<String, PayResult> byKey = new ConcurrentHashMap<>();
        private final AtomicInteger seq = new AtomicInteger();

        @Override
        public PayResult pay(PayCommand c) {
            PayResult known = byKey.get(c.idempotencyKey());
            if (known != null) {
                return new PayResult(known.payment(), false, true);
            }
            String status = statusFor(c.method(), c.instrument());
            PaymentView view = new PaymentView(String.format("PAY-%06d", seq.incrementAndGet()), c.orderId(), c.amount(),
                    c.currency(), c.method(), "***", "fake", 0L, status, 0L, null, "1970-01-01T00:00:00Z",
                    "1970-01-01T00:00:00Z");
            PayResult result = new PayResult(view, true, false);
            byKey.put(c.idempotencyKey(), result);
            return result;
        }

        private static String statusFor(String method, String instrument) {
            boolean valid = switch (method) {
                case "CARD" -> instrument.matches("^tok_card_(ok|decline)_[0-9]{3}$");
                case "UPI" -> instrument.matches("^(ok|fail)[0-9]{3}@payplay$");
                default -> instrument.matches("^wal_(ok|low)_[0-9]{3}$");
            };
            if (!valid) {
                throw new PayPlayException(400, "invalid_instrument", "the instrument is not valid for this payment method");
            }
            boolean approved = instrument.contains("_ok_") || instrument.startsWith("ok");
            return approved ? "SUCCEEDED" : "DECLINED";
        }

        @Override
        public PaymentView get(String paymentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PaymentView> forOrder(String orderId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PaymentEventView> events(String paymentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public RefundResult refund(RefundCommand c) {
            throw new UnsupportedOperationException();
        }

        @Override
        public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ReconcileReport reconcile() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ProviderView> providers() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void reset() {
            byKey.clear();
            seq.set(0);
        }
    }
}
