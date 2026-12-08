package com.senior.ordertown.inventory.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of the inventory store: fixture, all-or-nothing reservation, idempotence per order id,
 * commit and release, the "never negative" invariant, and a latch-synchronised race.
 */
class InMemoryInventoryPlainTest {

    private static StockView stock(InMemoryInventory inventory, String productId) {
        return inventory.stock(productId).orElseThrow();
    }

    private static void assertStock(InMemoryInventory inventory, String productId, int onHand, int reserved) {
        assertEquals(new StockView(productId, onHand, reserved, onHand - reserved), stock(inventory, productId));
    }

    private static List<StockLine> lines(Object... pairs) {
        List<StockLine> result = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            result.add(new StockLine((String) pairs[i], (Integer) pairs[i + 1]));
        }
        return result;
    }

    @Test
    void startsWithTheFixtureOrderedByProductId() {
        InMemoryInventory inventory = new InMemoryInventory();
        assertEquals(List.of(new StockView("P1", 5, 0, 5), new StockView("P2", 1, 0, 1)), inventory.stockAll());
        assertEquals(0, inventory.duplicateEventsIgnored());
    }

    @Test
    void reserveMovesUnitsFromAvailableToReserved() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2));
        assertStock(inventory, "P1", 5, 2);
        assertEquals(3, stock(inventory, "P1").available());
        assertStock(inventory, "P2", 1, 0);
    }

    @Test
    void insufficientStockThrowsUnprocessableAndNamesTheLine() {
        InMemoryInventory inventory = new InMemoryInventory();
        DomainException e = assertThrows(DomainException.class, () -> inventory.reserve("ORD-000001", lines("P2", 2)));
        assertEquals("insufficient_stock", e.code());
        assertEquals(ErrorKind.UNPROCESSABLE, e.kind());
        assertTrue(e.getMessage().contains("P2"), e.getMessage());
    }

    @Test
    void reserveIsAllOrNothingAcrossLines() {
        InMemoryInventory inventory = new InMemoryInventory();
        DomainException e = assertThrows(DomainException.class,
                () -> inventory.reserve("ORD-000001", lines("P1", 3, "P2", 2)));
        assertEquals("insufficient_stock", e.code());
        assertTrue(e.getMessage().contains("P2"), "the FIRST failing line is named: " + e.getMessage());
        assertStock(inventory, "P1", 5, 0);
        assertStock(inventory, "P2", 1, 0);
    }

    @Test
    void firstFailingLineInLineOrderDecides() {
        InMemoryInventory inventory = new InMemoryInventory();
        DomainException e = assertThrows(DomainException.class,
                () -> inventory.reserve("ORD-000001", lines("P2", 5, "P1", 50)));
        assertTrue(e.getMessage().contains("P2"), e.getMessage());
        DomainException unknownFirst = assertThrows(DomainException.class,
                () -> inventory.reserve("ORD-000002", lines("P9", 1, "P2", 5)));
        assertEquals("product_not_found", unknownFirst.code());
        assertEquals(ErrorKind.NOT_FOUND, unknownFirst.kind());
    }

    @Test
    void sameProductTwiceInOneCallIsCountedCumulatively() {
        InMemoryInventory inventory = new InMemoryInventory();
        assertThrows(DomainException.class, () -> inventory.reserve("ORD-000001", lines("P1", 3, "P1", 3)));
        assertStock(inventory, "P1", 5, 0);
        inventory.reserve("ORD-000002", lines("P1", 2, "P1", 3));
        assertStock(inventory, "P1", 5, 5);
    }

    @Test
    void reserveIsIdempotentPerOrderId() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2));
        inventory.reserve("ORD-000001", lines("P1", 2));
        inventory.reserve("ORD-000001", lines("P1", 5));
        assertStock(inventory, "P1", 5, 2);
    }

    @Test
    void reserveForAnOrderThatWasReleasedChangesNothing() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2));
        assertTrue(inventory.release("ORD-000001"));
        inventory.reserve("ORD-000001", lines("P1", 2));
        assertStock(inventory, "P1", 5, 0);
    }

    @Test
    void commitReducesOnHandAndReservedAndIsIdempotent() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2));
        assertTrue(inventory.commit("ORD-000001"));
        assertStock(inventory, "P1", 3, 0);
        assertFalse(inventory.commit("ORD-000001"), "the second commit changes nothing");
        assertStock(inventory, "P1", 3, 0);
    }

    @Test
    void releaseFreesReservedUnitsKeepsOnHandAndIsIdempotent() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2, "P2", 1));
        assertTrue(inventory.release("ORD-000001"));
        assertStock(inventory, "P1", 5, 0);
        assertStock(inventory, "P2", 1, 0);
        assertFalse(inventory.release("ORD-000001"));
        assertStock(inventory, "P1", 5, 0);
    }

    @Test
    void commitAfterReleaseAndReleaseAfterCommitAndUnknownOrdersChangeNothing() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 1));
        inventory.reserve("ORD-000002", lines("P1", 1));
        assertTrue(inventory.release("ORD-000001"));
        assertFalse(inventory.commit("ORD-000001"));
        assertTrue(inventory.commit("ORD-000002"));
        assertFalse(inventory.release("ORD-000002"));
        assertFalse(inventory.commit("ORD-000404"));
        assertFalse(inventory.release("ORD-000404"));
        assertStock(inventory, "P1", 4, 0);
    }

    @Test
    void defensiveChecksRejectEmptyLinesAndQuantitiesBelowOne() {
        InMemoryInventory inventory = new InMemoryInventory();
        assertEquals("invalid_lines",
                assertThrows(DomainException.class, () -> inventory.reserve("ORD-000001", List.of())).code());
        assertEquals("invalid_quantity",
                assertThrows(DomainException.class, () -> inventory.reserve("ORD-000001", lines("P1", 0))).code());
        assertStock(inventory, "P1", 5, 0);
    }

    @Test
    void resetRestoresTheFixtureForgetsReservationsAndZeroesTheCounter() {
        InMemoryInventory inventory = new InMemoryInventory();
        inventory.reserve("ORD-000001", lines("P1", 2));
        inventory.commit("ORD-000001");
        inventory.recordDuplicateIgnored();
        assertEquals(1, inventory.duplicateEventsIgnored());
        inventory.reset();
        assertEquals(List.of(new StockView("P1", 5, 0, 5), new StockView("P2", 1, 0, 1)), inventory.stockAll());
        assertEquals(0, inventory.duplicateEventsIgnored());
        inventory.reserve("ORD-000001", lines("P1", 2));
        assertStock(inventory, "P1", 5, 2);
    }

    @Test
    @Timeout(30)
    void raceForTheLastUnitHasExactlyOneWinnerAndStockNeverGoesNegative() throws Exception {
        InMemoryInventory inventory = new InMemoryInventory();
        int threads = 10;
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger losers = new AtomicInteger();
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            String orderId = String.format("ORD-%06d", t + 1);
            Thread worker = new Thread(() -> {
                ready.countDown();
                try {
                    go.await();
                    inventory.reserve(orderId, lines("P2", 1));
                    winners.incrementAndGet();
                } catch (DomainException e) {
                    if ("insufficient_stock".equals(e.code())) {
                        losers.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
            worker.start();
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        go.countDown();
        assertTrue(done.await(20, TimeUnit.SECONDS));
        assertEquals(1, winners.get());
        assertEquals(threads - 1, losers.get());
        assertStock(inventory, "P2", 1, 1);
        assertEquals(0, stock(inventory, "P2").available());
    }
}
