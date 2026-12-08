package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.port.ProviderResult.Outcome;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Liskov Substitution made executable: ONE behaviour contract, run once per adapter through a subclass. Whatever the
 * vendor's own API looks like, every adapter (here seen through the real {@code Metered(TimeoutGuard(adapter))} chain
 * that {@link ProviderFactory} builds) must answer the same questions the same way: approve, decline, not processed
 * when the vendor is down, unknown on timeout, a status from the vendor ledger, refunds, refund of an unknown reference.
 *
 * <p>What legitimately differs is declared by the subclass: the instruments, whether the vendor is asynchronous (the
 * charge then answers ACCEPTED_PENDING and the final answer is found by status queries) and whether the vendor
 * deduplicates by merchant reference (Walletly does not).</p>
 */
@Timeout(30)
abstract class ProviderContractTest {

    /**
     * The decorator chain's timeout: short, so the timeout cases finish quickly, yet well below the 1500 ms of the
     * {@code late} keyword and the 3000 ms SLOW delay, and well above a normal in-memory call.
     */
    private static final long GUARD_TIMEOUT_MS = 600;

    protected VendorSimulators sims;
    protected CapturingEmitter emitter;
    protected ProviderFactory factory;
    protected PaymentProvider provider;
    private int sequence;

    protected abstract String providerName();

    protected abstract PaymentMethod method();

    protected abstract String okInstrument();

    protected abstract String declineInstrument();

    /** Asynchronous vendors answer ACCEPTED_PENDING to a charge and decide later. */
    protected abstract boolean asynchronous();

    /** True when a second charge with the same merchant reference creates no second charge at the vendor. */
    protected abstract boolean idempotentByMerchantRef();

    protected Optional<String> timeoutInstrument() {
        return Optional.empty();
    }

    protected Optional<String> lateInstrument() {
        return Optional.empty();
    }

    @BeforeEach
    void setUpContract() {
        emitter = new CapturingEmitter();
        sims = new VendorSimulators(emitter);
        factory = new ProviderFactory(
                List.of(new CardCoBlueprint(sims), new UpiNetBlueprint(sims),
                        new WalletlyBlueprint(sims), new ZenPayBlueprint(sims)),
                new ProviderMetrics(), Clock.systemUTC(), GUARD_TIMEOUT_MS);
        provider = factory.build(List.of(providerName())).find(providerName()).orElseThrow();
        sequence = 0;
    }

    @AfterEach
    void tearDownContract() {
        factory.close();
        sims.close();
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    protected String nextRef() {
        return String.format(java.util.Locale.ROOT, "PAY-%06d", ++sequence);
    }

    protected ProviderResult chargeWith(String ref, String instrument) {
        return provider.charge(ProviderTestSupport.charge(ref, method(), instrument));
    }

    protected VendorSnapshot vendor() {
        return ProviderTestSupport.snapshot(sims, providerName());
    }

    /** Asks for the status until the vendor stops answering ACCEPTED_PENDING (bounded poll). */
    protected ProviderResult awaitFinal(String ref) throws InterruptedException {
        ProviderResult last = provider.queryStatus(ref);
        long deadline = System.nanoTime() + 6_000_000_000L;
        while (last.outcome() == Outcome.ACCEPTED_PENDING && System.nanoTime() < deadline) {
            Thread.sleep(20); // polling interval of a bounded wait
            last = provider.queryStatus(ref);
        }
        return last;
    }

    // ---- the contract --------------------------------------------------------------------------------------

    @Test
    void capabilitiesDescribeTheProvider() {
        assertEquals(providerName(), provider.name());
        assertTrue(provider.capabilities().methods().contains(method()));
        assertEquals(asynchronous(), provider.capabilities().asynchronous());
        assertNotNull(provider.capabilities().fee());
    }

    @Test
    void anApprovedChargeIsApprovedOrAcceptedAndEndsApproved() throws InterruptedException {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, okInstrument());
        assertEquals(asynchronous() ? Outcome.ACCEPTED_PENDING : Outcome.APPROVED, r.outcome());
        assertFalse(r.vendorRef().isEmpty());

        assertEquals(Outcome.APPROVED, awaitFinal(ref).outcome());
        assertEquals(1, vendor().charges());
        assertEquals(99900, vendor().chargedTotal());
    }

    @Test
    void aDeclinedChargeEndsDeclinedAndMovesNoMoney() throws InterruptedException {
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, declineInstrument());
        if (asynchronous()) {
            assertEquals(Outcome.ACCEPTED_PENDING, r.outcome());
        } else {
            assertEquals(Outcome.DECLINED, r.outcome());
            assertFalse(r.code().isEmpty(), "a decline carries the vendor's code");
        }
        assertEquals(Outcome.DECLINED, awaitFinal(ref).outcome());
        assertEquals(0, vendor().charges());
    }

    @Test
    void aDownVendorIsNotProcessedBecauseNothingHappened() {
        sims.setMode(providerName(), VendorMode.DOWN, 0);
        ProviderResult r = chargeWith(nextRef(), okInstrument());
        assertEquals(Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_down", r.code());
        assertEquals(0, vendor().charges());
    }

    @Test
    void aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord() {
        sims.setMode(providerName(), VendorMode.DOWN, 0);
        ProviderResult r = provider.queryStatus(nextRef());
        assertEquals(Outcome.UNKNOWN, r.outcome()); // NOT_PROCESSED would make reconciliation fail a real payment
        assertEquals("provider_down", r.code());
    }

    @Test
    void aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded() {
        sims.setMode(providerName(), VendorMode.SLOW, 3000);
        long start = System.nanoTime();
        ProviderResult r = chargeWith(nextRef(), okInstrument());
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs < 2500, "the guard must answer near its bound, took " + elapsedMs + " ms");
        assertEquals(0, vendor().charges()); // the delay comes before the vendor records anything
    }

    @Test
    void theTimeoutKeywordIsUnknownAndRecordsNothing() {
        assumeTrue(timeoutInstrument().isPresent(), "this vendor has no timeout keyword");
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, timeoutInstrument().get());
        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertEquals(0, vendor().charges());
        assertEquals(Outcome.NOT_PROCESSED, provider.queryStatus(ref).outcome());
    }

    @Test
    void theLateKeywordIsUnknownButTheVendorHoldsTheCharge() {
        assumeTrue(lateInstrument().isPresent(), "this vendor has no late keyword");
        String ref = nextRef();
        ProviderResult r = chargeWith(ref, lateInstrument().get());
        assertEquals(Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        // the vendor recorded the charge before it slept, so the gateway can find it by reconciliation
        assertEquals(1, vendor().charges());
        assertEquals(Outcome.APPROVED, provider.queryStatus(ref).outcome());
    }

    @Test
    void aStatusQueryAnswersFromTheVendorLedger() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        assertEquals(Outcome.APPROVED, awaitFinal(ref).outcome());

        ProviderResult unknownRef = provider.queryStatus("PAY-000999");
        assertEquals(Outcome.NOT_PROCESSED, unknownRef.outcome()); // the vendor has no record: nothing was charged
    }

    @Test
    void aChargedReferenceCanBeRefunded() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        ProviderResult r = provider.refund(new ProviderRefund(ref, "RFD-000001", 30000));
        assertEquals(Outcome.APPROVED, r.outcome());
        assertEquals(1, vendor().refunds());
        assertEquals(30000, vendor().refundedTotal());
    }

    @Test
    void aRefundIsIdempotentByRefundRef() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        ProviderRefund refund = new ProviderRefund(ref, "RFD-000001", 30000);
        assertEquals(Outcome.APPROVED, provider.refund(refund).outcome());
        assertEquals(Outcome.APPROVED, provider.refund(refund).outcome());
        assertEquals(1, vendor().refunds());
        assertEquals(30000, vendor().refundedTotal());
    }

    @Test
    void aRefundOfAnUnknownReferenceIsDeclinedUnknownCharge() {
        ProviderResult r = provider.refund(new ProviderRefund("PAY-000999", "RFD-000001", 100));
        assertEquals(Outcome.DECLINED, r.outcome());
        assertEquals("unknown_charge", r.code());
        assertEquals(0, vendor().refunds());
    }

    @Test
    void theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency() throws InterruptedException {
        String ref = nextRef();
        chargeWith(ref, okInstrument());
        chargeWith(ref, okInstrument());
        awaitFinal(ref);

        VendorSnapshot s = vendor();
        assertEquals(1, s.uniqueMerchantRefs());
        if (idempotentByMerchantRef()) {
            assertEquals(1, s.charges(), "an idempotent vendor charges once");
        } else {
            assertEquals(2, s.charges(), "a non-idempotent vendor charges twice: the gateway must prevent the second call");
        }
    }

    @Test
    void aPaymentMethodTheAdapterDoesNotServeIsNotProcessed() {
        PaymentMethod other = method() == PaymentMethod.CARD ? PaymentMethod.WALLET : PaymentMethod.CARD;
        ProviderCharge charge = ProviderTestSupport.charge(nextRef(), other, okInstrument());
        ProviderResult r = provider.charge(charge);
        assertEquals(Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("unsupported_method", r.code());
        assertEquals(0, vendor().charges());
    }
}
