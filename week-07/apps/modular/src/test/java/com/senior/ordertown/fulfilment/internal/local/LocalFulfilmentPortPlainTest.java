package com.senior.ordertown.fulfilment.internal.local;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests (no Spring) of the in-process adapter and its resettable ledger: ids, carrier and status, idempotency
 * per order, reset, and one concurrency check with a barrier and bounded waits.
 */
class LocalFulfilmentPortPlainTest {

    private final LocalShipmentLedger ledger = new LocalShipmentLedger();
    private final LocalFulfilmentPort port = new LocalFulfilmentPort(ledger);

    private static ShipmentRequest request(String orderId, StockLine... lines) {
        return new ShipmentRequest(orderId, List.of(lines));
    }

    @Test
    void firstShipmentIsShp000001() {
        ShipmentReceipt receipt = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        assertEquals("SHP-000001", receipt.shipmentId());
        assertEquals("ORD-000001", receipt.orderId());
    }

    @Test
    void trackingCodeCarriesTheSixDigitsOfTheShipmentId() {
        ShipmentReceipt receipt = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        assertEquals("TRK-000001", receipt.trackingCode());
    }

    @Test
    void carrierIsSimpostAndStatusIsShipped() {
        ShipmentReceipt receipt = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        assertEquals("SIMPOST", receipt.carrier());
        assertEquals("SHIPPED", receipt.status());
    }

    @Test
    void sequenceAdvancesForEachNewOrder() {
        port.ship(request("ORD-000001", new StockLine("P1", 2)));
        ShipmentReceipt second = port.ship(request("ORD-000002", new StockLine("P2", 1)));
        assertEquals("SHP-000002", second.shipmentId());
        assertEquals("TRK-000002", second.trackingCode());
    }

    @Test
    void shippingTheSameOrderTwiceReturnsTheSameReceiptAndCreatesNoSecondShipment() {
        ShipmentReceipt first = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        ShipmentReceipt again = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        assertEquals(first, again);
        assertEquals(1, ledger.size());
    }

    @Test
    void idempotencyIsPerOrderIdAndDoesNotCompareLines() {
        ShipmentReceipt first = port.ship(request("ORD-000001", new StockLine("P1", 2)));
        ShipmentReceipt other = port.ship(request("ORD-000001", new StockLine("P2", 1)));
        assertEquals(first, other);
    }

    @Test
    void replayDoesNotConsumeASequenceNumber() {
        port.ship(request("ORD-000001", new StockLine("P1", 2)));
        port.ship(request("ORD-000001", new StockLine("P1", 2)));
        assertEquals("SHP-000002", port.ship(request("ORD-000002", new StockLine("P1", 1))).shipmentId());
    }

    @Test
    void resetRestartsTheSequenceAndForgetsTheOrders() {
        port.ship(request("ORD-000001", new StockLine("P1", 2)));
        port.ship(request("ORD-000002", new StockLine("P1", 2)));

        Resettable resettable = ledger;
        resettable.reset();

        assertEquals(0, ledger.size());
        ShipmentReceipt after = port.ship(request("ORD-000002", new StockLine("P1", 2)));
        assertEquals("SHP-000001", after.shipmentId());
        assertEquals("ORD-000002", after.orderId());
    }

    @Test
    void constructorRejectsANullLedger() {
        assertThrows(NullPointerException.class, () -> new LocalFulfilmentPort(null));
    }

    @Test
    @Timeout(30)
    void concurrentShippingOfOneOrderCreatesExactlyOneShipment() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<ShipmentReceipt>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return port.ship(request("ORD-000001", new StockLine("P1", 2)));
                }));
            }
            start.countDown();
            Set<String> ids = new HashSet<>();
            for (Future<ShipmentReceipt> future : futures) {
                ids.add(future.get(10, TimeUnit.SECONDS).shipmentId());
            }
            assertEquals(Set.of("SHP-000001"), ids);
            assertEquals(1, ledger.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
