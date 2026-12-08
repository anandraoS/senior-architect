package com.senior.payplay.provider.decorator;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.FakeProvider;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.fee.FlatFee;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class TimeoutGuardProviderTest {

    /** Hand-written fake: every call blocks (like a hung vendor) and records that it was interrupted. */
    private static final class BlockingProvider implements PaymentProvider {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch interrupted = new CountDownLatch(1);

        @Override
        public String name() {
            return "blocking";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return block();
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return block();
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return block();
        }

        private ProviderResult block() {
            entered.countDown();
            try {
                Thread.sleep(10_000); // the delay IS the thing under test: it must be cut short by the interrupt
                return ProviderResult.approved("too-late");
            } catch (InterruptedException e) {
                interrupted.countDown();
                Thread.currentThread().interrupt();
                return ProviderResult.notProcessed("aborted", "aborted");
            }
        }
    }

    /** A provider with a bug: it throws instead of translating. */
    private static final class BuggyProvider implements PaymentProvider {
        @Override
        public String name() {
            return "buggy";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            throw new IllegalStateException("boom");
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            throw new IllegalStateException("boom");
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            throw new IllegalStateException("boom");
        }
    }

    private static final ProviderCharge CHARGE =
            ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void aFastCallPassesThroughUnchangedAndNameAndCapabilitiesAreDelegated() {
        FakeProvider fake = new FakeProvider("fake", Set.of(PaymentMethod.CARD), new FlatFee(7));
        TimeoutGuardProvider guard = new TimeoutGuardProvider(fake, executor, 2000);

        ProviderResult r = guard.charge(CHARGE);

        assertEquals(ProviderResult.Outcome.APPROVED, r.outcome());
        assertEquals("fake-PAY-000001", r.vendorRef());
        assertEquals("fake", guard.name());
        assertEquals(fake.capabilities(), guard.capabilities());
        assertEquals(1, fake.charges());
    }

    @Test
    void aHangingChargeIsUnknownProviderTimeoutNearTheBound() throws InterruptedException {
        BlockingProvider blocking = new BlockingProvider();
        TimeoutGuardProvider guard = new TimeoutGuardProvider(blocking, executor, 200);

        long start = System.nanoTime();
        ProviderResult r = guard.charge(CHARGE);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertTrue(blocking.entered.await(2, TimeUnit.SECONDS), "the vendor call must have started");
        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs >= 150, "must wait for the bound, took " + elapsedMs + " ms"); // lower bound
        assertTrue(elapsedMs < 3000, "must not wait for the vendor, took " + elapsedMs + " ms");
    }

    @Test
    void theTimeoutInterruptsTheVendorThread() throws InterruptedException {
        BlockingProvider blocking = new BlockingProvider();
        TimeoutGuardProvider guard = new TimeoutGuardProvider(blocking, executor, 200);

        guard.charge(CHARGE);

        assertTrue(blocking.interrupted.await(3, TimeUnit.SECONDS), "cancel(true) must interrupt the vendor's sleep");
    }

    @Test
    void refundAndStatusQueryAreGuardedToo() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BlockingProvider(), executor, 200);

        ProviderResult refund = guard.refund(new ProviderRefund("PAY-000001", "RFD-000001", 100));
        ProviderResult query = guard.queryStatus("PAY-000001");

        assertEquals(ProviderResult.Outcome.UNKNOWN, refund.outcome());
        assertEquals("provider_timeout", refund.code());
        assertEquals(ProviderResult.Outcome.UNKNOWN, query.outcome());
        assertEquals("provider_timeout", query.code());
    }

    @Test
    void aBugInTheDelegateIsRethrownNotTurnedIntoAResult() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BuggyProvider(), executor, 2000);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> guard.charge(CHARGE));
        assertEquals("boom", e.getMessage());
    }

    @Test
    void aClosedExecutorGivesNotProcessed() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(
                new FakeProvider("fake", Set.of(PaymentMethod.CARD), new FlatFee(0)), executor, 2000);
        executor.shutdown();

        ProviderResult r = guard.charge(CHARGE);

        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_closed", r.code());
    }

    @Test
    void aCallersInterruptIsRestoredAndAnswersUnknownInterrupted() {
        TimeoutGuardProvider guard = new TimeoutGuardProvider(new BlockingProvider(), executor, 5000);

        Thread.currentThread().interrupt();
        ProviderResult r;
        boolean flagStillSet;
        try {
            r = guard.charge(CHARGE);
        } finally {
            flagStillSet = Thread.interrupted(); // reads and clears, so the test thread stays clean for later tests
        }

        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_interrupted", r.code());
        assertTrue(flagStillSet, "the guard must restore the interrupt flag, not swallow it");
    }
}
