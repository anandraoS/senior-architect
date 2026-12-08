package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.ProviderTestSupport.Call;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardCoClientTest {

    private VendorSimulators sims;
    private CardCoClient client;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        client = sims.cardCo();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static CardCoRequest request(String ref, String keyword) {
        return new CardCoRequest(ref, 99900, "INR", "tok_card_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "cardco");
    }

    @Test
    void okApprovesAndRecordsTheCharge() {
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals("00", r.code());
        assertFalse(r.authId().isEmpty());
        assertEquals(1, snap().charges());
        assertEquals(99900, snap().chargedTotal());
        assertEquals("00", client.lookup("PAY-000001").code());
    }

    @Test
    void declineAnswers51WithInsufficientFundsAndChargesNothing() {
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "decline"));
        assertEquals("51", r.code());
        assertEquals("insufficient_funds", r.reason());
        assertEquals(0, snap().charges());
        assertEquals("51", client.lookup("PAY-000001").code()); // CardCo records declines
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(CardCoUnavailableException.class, () -> client.authorizeAndCapture(request("PAY-000001", "error")));
        assertEquals(0, snap().charges());
        assertEquals("25", client.lookup("PAY-000001").code());
    }

    @Test
    void aSecondCallWithTheSameReferenceIsDeduplicated() {
        CardCoResponse first = client.authorizeAndCapture(request("PAY-000001", "ok"));
        CardCoResponse second = client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals(first, second);
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    @Timeout(20)
    void timeoutSleepsRecordsNothingAndAbortsOnInterrupt() {
        Call<CardCoResponse> call = Call.start(() -> client.authorizeAndCapture(request("PAY-000001", "timeout")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        call.interrupt();
        assertTrue(call.awaitDone(3000), "an interrupt must end the vendor call");
        assertTrue(call.error() instanceof CardCoUnavailableException, "an aborted call throws");
        assertTrue(call.interruptedAtEnd(), "the interrupt flag must be restored, not swallowed");
        assertEquals(0, snap().charges());
        assertEquals("25", client.lookup("PAY-000001").code());
    }

    @Test
    @Timeout(20)
    void lateRecordsTheChargeBeforeSleepingSoALaterQueryFindsIt() {
        Call<CardCoResponse> call = Call.start(() -> client.authorizeAndCapture(request("PAY-000001", "late")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        assertEquals(1, snap().charges()); // recorded although the answer has not been given yet
        assertEquals("00", client.lookup("PAY-000001").code());
        call.interrupt(); // the caller gave up
        assertTrue(call.awaitDone(3000));
        assertNull(call.error());
        assertNotNull(call.result());
        assertEquals("00", call.result().code());
        assertEquals(1, snap().charges()); // still exactly one
    }

    @Test
    void slowApprovesAfterAboutThreeHundredMilliseconds() {
        long start = System.nanoTime();
        CardCoResponse r = client.authorizeAndCapture(request("PAY-000001", "slow"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertEquals("00", r.code());
        assertTrue(elapsedMs >= 290, "slow must take about 300 ms, took " + elapsedMs); // lower bound only
    }

    @Test
    void refundIsIdempotentByRefundIdAndUnknownChargesAreDeclined() {
        assertEquals("25", client.refund(new CardCoRefundRequest("PAY-000009", "RFD-000001", 100)).code());

        client.authorizeAndCapture(request("PAY-000001", "ok"));
        assertEquals("00", client.refund(new CardCoRefundRequest("PAY-000001", "RFD-000001", 30000)).code());
        assertEquals("00", client.refund(new CardCoRefundRequest("PAY-000001", "RFD-000001", 30000)).code());
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }

    @Test
    void aMalformedTokenIsRefusedAsInvalidCardAndNotRecorded() {
        CardCoResponse r = client.authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "not-a-token"));
        assertEquals("14", r.code());
        assertEquals(0, snap().charges());
    }
}
