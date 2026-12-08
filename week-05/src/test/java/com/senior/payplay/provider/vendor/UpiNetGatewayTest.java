package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UpiNet is asynchronous: confirmations arrive through the emitter after 200 ms (ok, fail) or 1500 ms (slow). Tests wait
 * with a bounded poll; the only fixed sleeps are the ones that assert an ABSENCE (nothing may arrive), each commented.
 */
@Timeout(30)
class UpiNetGatewayTest {

    private final CapturingEmitter emitter = new CapturingEmitter();
    private VendorSimulators sims;
    private UpiNetGateway gateway;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(emitter);
        gateway = sims.upiNet();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static UpiCollectRequest request(String ref, String keyword) {
        return new UpiCollectRequest(ref, 99900, keyword + "001@payplay");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "upinet");
    }

    /** Absence assertions need a wait: nothing may arrive during it. Bounded and short. */
    private static void sleepToProveAbsence(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    @Test
    void collectAnswersAcceptedAndStatusIsPendingUntilTheConfirmation() {
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "slow")));
        assertEquals("PENDING", gateway.status("PAY-000001"));
        assertEquals(0, snap().charges()); // not charged before it is confirmed
        assertEquals(0, emitter.size());
    }

    @Test
    void okConfirmationIsRecordedThenEmittedOnTheDaemonSchedulerThread() {
        gateway.collect(request("PAY-000001", "ok"));
        ProviderTestSupport.awaitTrue("ok confirmation", () -> emitter.size() == 1, 5000);

        assertEquals("{\"eventId\":\"evt-1-PAY-000001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                emitter.bodies().get(0));
        assertEquals("upinet", emitter.providers().get(0));
        assertFalse(emitter.everCalledFromNonDaemonThread());
        assertEquals("SUCCESS", gateway.status("PAY-000001"));
        assertEquals(1, snap().charges());
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000999"));
    }

    @Test
    void failConfirmsDeclinedAndChargesNothing() {
        gateway.collect(request("PAY-000001", "fail"));
        ProviderTestSupport.awaitTrue("fail confirmation", () -> emitter.size() == 1, 5000);

        assertTrue(emitter.bodies().get(0).contains("\"event\":\"payment.declined\""));
        assertEquals("FAILED", gateway.status("PAY-000001"));
        assertEquals(0, snap().charges());
    }

    @Test
    void slowConfirmsAfterAboutAnAndAHalfSeconds() {
        long start = System.nanoTime();
        gateway.collect(request("PAY-000001", "slow"));
        ProviderTestSupport.awaitTrue("slow confirmation", () -> emitter.size() == 1, 6000);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertTrue(elapsedMs >= 1000, "slow must not confirm early, took " + elapsedMs + " ms"); // lower bound only
        assertTrue(emitter.bodies().get(0).contains("\"event\":\"payment.succeeded\""));
    }

    @Test
    void neverRecordsTheSuccessButNeverEmitsTheCallback() throws InterruptedException {
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "never")));
        assertEquals("SUCCESS", gateway.status("PAY-000001")); // a status query still finds the money
        assertEquals(1, snap().charges());

        sleepToProveAbsence(500); // far beyond the 200 ms of the fast confirmations
        assertEquals(0, emitter.size());
    }

    @Test
    void aDuplicateCollectIsAcceptedWithoutASecondConfirmationOrCharge() throws InterruptedException {
        gateway.collect(request("PAY-000001", "ok"));
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "ok"))); // while still pending
        ProviderTestSupport.awaitTrue("confirmation", () -> emitter.size() == 1, 5000);
        assertEquals("ACCEPTED", gateway.collect(request("PAY-000001", "ok"))); // after it was confirmed

        sleepToProveAbsence(400); // a second confirmation would be due after about 200 ms
        assertEquals(1, emitter.size());
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    void reversalIsIdempotentByRefundRefAndUnknownReferencesAreReported() {
        assertEquals("UNKNOWN_REF", gateway.reverse("PAY-000009", "RFD-000001", 100));

        gateway.collect(request("PAY-000001", "never")); // success recorded at once
        assertEquals("REVERSED", gateway.reverse("PAY-000001", "RFD-000001", 30000));
        assertEquals("REVERSED", gateway.reverse("PAY-000001", "RFD-000001", 30000));
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }

    @Test
    void resetCancelsConfirmationsScheduledBeforeIt() throws InterruptedException {
        gateway.collect(request("PAY-000001", "slow"));
        sims.resetAll();

        sleepToProveAbsence(1800); // the cancelled confirmation would have been due after 1500 ms
        assertEquals(0, emitter.size());
        assertEquals(0, snap().charges());
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000001"));
    }

    @Test
    void aMalformedAddressIsRejectedAndNothingIsScheduled() {
        assertEquals("REJECTED", gateway.collect(new UpiCollectRequest("PAY-000001", 99900, "someone@bank")));
        assertEquals("UNKNOWN_REF", gateway.status("PAY-000001"));
    }

    @Test
    void eventIdsCountUpPerVendorInConfirmationOrder() {
        gateway.collect(request("PAY-000001", "ok"));
        gateway.collect(request("PAY-000002", "ok"));
        ProviderTestSupport.awaitTrue("two confirmations", () -> emitter.size() == 2, 5000);

        assertTrue(emitter.bodies().get(0).contains("\"eventId\":\"evt-1-PAY-000001\""));
        assertTrue(emitter.bodies().get(1).contains("\"eventId\":\"evt-2-PAY-000002\""));
    }
}
