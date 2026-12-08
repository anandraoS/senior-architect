package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.CapturingEmitter;
import com.senior.payplay.provider.ProviderTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VendorSimulatorsTest {

    private final CapturingEmitter emitter = new CapturingEmitter();
    private VendorSimulators sims;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(emitter);
    }

    @AfterEach
    void tearDown() {
        sims.close();
    }

    @Test
    void snapshotsAreAscendingByVendorNameAndStartIdle() {
        List<VendorSnapshot> snapshots = sims.snapshots();
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"),
                snapshots.stream().map(VendorSnapshot::name).toList());
        for (VendorSnapshot s : snapshots) {
            assertEquals("UP", s.mode());
            assertEquals(0, s.delayMs());
            assertEquals(0, s.charges());
            assertEquals(0, s.uniqueMerchantRefs());
            assertEquals(0, s.refunds());
        }
    }

    @Test
    void downModeMakesEveryVendorThrowItsOwnExceptionType() {
        for (String vendor : List.of("cardco", "upinet", "walletly", "zenpay")) {
            sims.setMode(vendor, VendorMode.DOWN, 0);
            assertEquals("DOWN", ProviderTestSupport.snapshot(sims, vendor).mode());
        }
        assertThrows(CardCoUnavailableException.class,
                () -> sims.cardCo().authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001")));
        assertThrows(CardCoUnavailableException.class, () -> sims.cardCo().lookup("PAY-000001"));
        assertThrows(UpiNetUnreachableException.class,
                () -> sims.upiNet().collect(new UpiCollectRequest("PAY-000001", 99900, "ok001@payplay")));
        assertThrows(UpiNetUnreachableException.class, () -> sims.upiNet().status("PAY-000001"));
        assertThrows(WalletlyDownException.class,
                () -> sims.walletly().debit(new WalletDebit("PAY-000001", 99900, "wal_ok_001")));
        assertThrows(ZenPayConnectionException.class,
                () -> sims.zenPay().pay(new ZenPayOrder("PAY-000001", 99900, "tok_card_ok_001")));
        // a DOWN vendor recorded nothing
        for (VendorSnapshot s : sims.snapshots()) {
            assertEquals(0, s.charges());
        }
    }

    @Test
    void slowModeDelaysEveryCallByTheConfiguredTime() {
        sims.setMode("cardco", VendorMode.SLOW, 250);
        VendorSnapshot slow = ProviderTestSupport.snapshot(sims, "cardco");
        assertEquals("SLOW", slow.mode());
        assertEquals(250, slow.delayMs());

        long start = System.nanoTime();
        CardCoResponse response = sims.cardCo()
                .authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(CardCoResponse.APPROVED, response.code());
        assertTrue(elapsedMs >= 240, "a SLOW call must take about the delay, took " + elapsedMs + " ms"); // lower bound only

        sims.setMode("cardco", VendorMode.UP, 250);
        assertEquals(0, ProviderTestSupport.snapshot(sims, "cardco").delayMs());
    }

    @Test
    void anUnknownVendorOrANegativeDelayIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> sims.setMode("nopay", VendorMode.DOWN, 0));
        assertThrows(IllegalArgumentException.class, () -> sims.setMode(null, VendorMode.DOWN, 0));
        assertThrows(IllegalArgumentException.class, () -> sims.setMode("cardco", VendorMode.SLOW, -1));
    }

    @Test
    void resetAllClearsLedgersAndModes() {
        sims.cardCo().authorizeAndCapture(new CardCoRequest("PAY-000001", 99900, "INR", "tok_card_ok_001"));
        sims.walletly().debit(new WalletDebit("PAY-000002", 99900, "wal_ok_001"));
        sims.setMode("zenpay", VendorMode.DOWN, 0);

        sims.resetAll();

        for (VendorSnapshot s : sims.snapshots()) {
            assertEquals("UP", s.mode());
            assertEquals(0, s.charges());
            assertEquals(0, s.chargedTotal());
        }
        assertEquals(CardCoResponse.UNKNOWN_TRANSACTION, sims.cardCo().lookup("PAY-000001").code());
    }

    @Test
    void closeStopsTheSchedulerAndIsIdempotent() {
        sims.close();
        sims.close();
        ProviderTestSupport.awaitTrue("scheduler terminated", sims::schedulerTerminated, 3000);
        assertThrows(UpiNetUnreachableException.class,
                () -> sims.upiNet().collect(new UpiCollectRequest("PAY-000001", 99900, "ok001@payplay")));
        assertEquals(0, ProviderTestSupport.snapshot(sims, "upinet").charges());
    }
}
