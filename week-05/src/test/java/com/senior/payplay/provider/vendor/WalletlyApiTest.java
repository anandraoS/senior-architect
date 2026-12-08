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

class WalletlyApiTest {

    private VendorSimulators sims;
    private WalletlyApi api;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        api = sims.walletly();
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    private static WalletDebit debit(String ref, String keyword) {
        return new WalletDebit(ref, 99900, "wal_" + keyword + "_001");
    }

    private VendorSnapshot snap() {
        return ProviderTestSupport.snapshot(sims, "walletly");
    }

    @Test
    void okDebitsAndLowIsRefusedWithInsufficientBalance() {
        WalletDebitResult ok = api.debit(debit("PAY-000001", "ok"));
        assertTrue(ok.ok());
        assertFalse(ok.txnId().isEmpty());
        assertEquals("DEBITED", api.txnState("PAY-000001"));

        WalletDebitResult low = api.debit(debit("PAY-000002", "low"));
        assertFalse(low.ok());
        assertEquals("insufficient_balance", low.errorCode());
        assertEquals("REFUSED", api.txnState("PAY-000002"));
        assertEquals("NONE", api.txnState("PAY-000003"));
        assertEquals(1, snap().charges());
    }

    @Test
    void errorThrowsItsOwnExceptionBeforeRecording() {
        assertThrows(WalletlyDownException.class, () -> api.debit(debit("PAY-000001", "error")));
        assertEquals(0, snap().charges());
        assertEquals("NONE", api.txnState("PAY-000001"));
    }

    @Test
    void walletlyIsNotIdempotentSoACallTwiceChargesTwice() {
        api.debit(debit("PAY-000001", "ok"));
        api.debit(debit("PAY-000001", "ok"));
        VendorSnapshot s = snap();
        assertEquals(2, s.charges());
        assertEquals(1, s.uniqueMerchantRefs()); // charges > uniqueMerchantRefs proves the double charge
        assertEquals(2 * 99900L, s.chargedTotal());
    }

    @Test
    @Timeout(20)
    void timeoutSleepsRecordsNothingAndAbortsOnInterrupt() {
        Call<WalletDebitResult> call = Call.start(() -> api.debit(debit("PAY-000001", "timeout")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        call.interrupt();
        assertTrue(call.awaitDone(3000));
        assertTrue(call.error() instanceof WalletlyDownException);
        assertTrue(call.interruptedAtEnd());
        assertEquals(0, snap().charges());
    }

    @Test
    @Timeout(20)
    void lateRecordsTheDebitBeforeSleeping() {
        Call<WalletDebitResult> call = Call.start(() -> api.debit(debit("PAY-000001", "late")));
        assertTrue(call.awaitSleeping(3000), "the vendor must be sleeping");
        assertEquals(1, snap().charges());
        assertEquals("DEBITED", api.txnState("PAY-000001"));
        call.interrupt();
        assertTrue(call.awaitDone(3000));
        assertNull(call.error());
        assertTrue(call.result().ok());
    }

    @Test
    void refundIsIdempotentByRefundRefAndUnknownChargesAreDeclined() {
        assertEquals("unknown_charge", api.refund("PAY-000009", "RFD-000001", 100).errorCode());

        api.debit(debit("PAY-000001", "ok"));
        assertTrue(api.refund("PAY-000001", "RFD-000001", 30000).done());
        assertTrue(api.refund("PAY-000001", "RFD-000001", 30000).done());
        assertEquals(1, snap().refunds());
        assertEquals(30000, snap().refundedTotal());
    }
}
