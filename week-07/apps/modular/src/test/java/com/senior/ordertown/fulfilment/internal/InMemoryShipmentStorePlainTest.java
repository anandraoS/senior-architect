package com.senior.ordertown.fulfilment.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests (no Spring) of the fulfilment module's private store: idempotency keys, remembered lines (copied),
 * cancelled orders, shipments, ordering, the counter and the reset.
 */
class InMemoryShipmentStorePlainTest {

    private static ShipmentView view(String shipmentId, String orderId) {
        return new ShipmentView(shipmentId, orderId, "SIMPOST", "TRK-" + shipmentId.substring(4), "SHIPPED",
                "2026-01-15T10:00:00Z");
    }

    @Test
    void processedEventIdsAreRememberedOnce() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        assertFalse(store.isProcessed("EVT-000001"));
        assertTrue(store.markProcessed("EVT-000001"));
        assertTrue(store.isProcessed("EVT-000001"));
        assertFalse(store.markProcessed("EVT-000001"));
    }

    @Test
    void rememberedLinesAreACopyOfTheEventLines() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        List<StockLine> original = new ArrayList<>(List.of(new StockLine("P1", 2)));
        store.rememberLines("ORD-000001", original);
        original.add(new StockLine("P2", 1));

        List<StockLine> remembered = store.linesOf("ORD-000001").orElseThrow();
        assertEquals(List.of(new StockLine("P1", 2)), remembered);
        assertThrows(UnsupportedOperationException.class, () -> remembered.add(new StockLine("P2", 1)));
    }

    @Test
    void linesOfAnUnknownOrderAreEmpty() {
        assertTrue(new InMemoryShipmentStore().linesOf("ORD-000001").isEmpty());
    }

    @Test
    void cancelledFlagIsPerOrder() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.markCancelled("ORD-000001");
        assertTrue(store.isCancelled("ORD-000001"));
        assertFalse(store.isCancelled("ORD-000002"));
    }

    @Test
    void savedShipmentIsFoundAndMarksTheOrderShipped() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        assertFalse(store.isShipped("ORD-000001"));
        ShipmentView saved = view("SHP-000001", "ORD-000001");
        store.save(saved);
        assertTrue(store.isShipped("ORD-000001"));
        assertEquals(saved, store.findByOrder("ORD-000001").orElseThrow());
        assertTrue(store.findByOrder("ORD-000002").isEmpty());
    }

    @Test
    void listIsOrderedByShipmentIdAndIsAnImmutableSnapshot() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.save(view("SHP-000002", "ORD-000002"));
        store.save(view("SHP-000001", "ORD-000001"));

        List<ShipmentView> all = store.list();
        assertEquals("SHP-000001", all.get(0).shipmentId());
        assertEquals("SHP-000002", all.get(1).shipmentId());
        assertThrows(UnsupportedOperationException.class, () -> all.add(view("SHP-000009", "ORD-000009")));
    }

    @Test
    void ignoredCounterCounts() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.countIgnored();
        store.countIgnored();
        assertEquals(2, store.ignoredCount());
    }

    @Test
    void resetClearsEverythingATestCouldObserve() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.markProcessed("EVT-000001");
        store.rememberLines("ORD-000001", List.of(new StockLine("P1", 2)));
        store.markCancelled("ORD-000002");
        store.save(view("SHP-000001", "ORD-000001"));
        store.countIgnored();

        store.reset();

        assertFalse(store.isProcessed("EVT-000001"));
        assertTrue(store.linesOf("ORD-000001").isEmpty());
        assertFalse(store.isCancelled("ORD-000002"));
        assertTrue(store.list().isEmpty());
        assertEquals(0, store.ignoredCount());
    }
}
