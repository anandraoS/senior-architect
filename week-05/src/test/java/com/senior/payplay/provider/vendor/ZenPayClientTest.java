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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZenPayClientTest {

    private VendorSimulators sims;
    private ZenPayClient client;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        client = sims.zenPay();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static ZenPayOrder order(String ref, String keyword) {
        return new ZenPayOrder(ref, 99900, "tok_card_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "zenpay");
    }

    @Test
    void okIsPaidAndDeclineIsRejectedWithInsufficientFunds() {
        ZenPayResult paid = client.pay(order("PAY-000001", "ok"));
        assertEquals("PAID", paid.status());
        assertFalse(paid.receiptId().isEmpty());

        ZenPayResult rejected = client.pay(order("PAY-000002", "decline"));
        assertEquals("REJECTED", rejected.status());
        assertEquals("insufficient_funds", rejected.reason());
        assertEquals("REJECTED", client.find("PAY-000002").status()); // ZenPay records declines
        assertEquals("NOT_FOUND", client.find("PAY-000003").status());
        assertEquals(1, snap().charges());
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(ZenPayConnectionException.class, () -> client.pay(order("PAY-000001", "error")));
        assertEquals(0, snap().charges());
    }

    @Test
    void aSecondCallWithTheSameOrderNumberIsDeduplicated() {
        ZenPayResult first = client.pay(order("PAY-000001", "ok"));
        ZenPayResult second = client.pay(order("PAY-000001", "ok"));
        assertEquals(first, second);
        assertEquals(1, snap().charges());
        assertEquals(1, snap().uniqueMerchantRefs());
    }

    @Test
    @Timeout(20)
    void timeoutRecordsNothingAndLateRecordsFirst() {
        Call<ZenPayResult> timeout = Call.start(() -> client.pay(order("PAY-000001", "timeout")));
        assertTrue(timeout.awaitSleeping(3000));
        timeout.interrupt();
        assertTrue(timeout.awaitDone(3000));
        assertTrue(timeout.error() instanceof ZenPayConnectionException);
        assertTrue(timeout.interruptedAtEnd());
        assertEquals(0, snap().charges());

        Call<ZenPayResult> late = Call.start(() -> client.pay(order("PAY-000002", "late")));
        assertTrue(late.awaitSleeping(3000));
        assertEquals(1, snap().charges()); // recorded before the vendor sleeps
        assertEquals("PAID", client.find("PAY-000002").status());
        late.interrupt();
        assertTrue(late.awaitDone(3000));
        assertNull(late.error());
        assertEquals(1, snap().charges());
    }

    @Test
    void refundIsIdempotentByRefundNumberAndUnknownOrdersAreRejected() {
        assertEquals("unknown_charge",
                client.refund(new ZenPayRefundOrder("PAY-000009", "RFD-000001", 100)).reason());

        client.pay(order("PAY-000001", "ok"));
        assertEquals("REFUNDED", client.refund(new ZenPayRefundOrder("PAY-000001", "RFD-000001", 30000)).status());
        assertEquals("REFUNDED", client.refund(new ZenPayRefundOrder("PAY-000001", "RFD-000001", 30000)).status());
        assertEquals(1, snap().refunds());
    }
}
