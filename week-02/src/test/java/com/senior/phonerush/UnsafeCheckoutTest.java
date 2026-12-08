package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;
import com.senior.phonerush.support.Waits;

/**
 * Demonstrates the flaw of the read-modify-write baseline. The strategy is built by hand (it is not a bean in the default
 * configuration) on the real repositories with a 150 ms gap. The interleavings are forced with barriers placed in thin
 * subclasses of the repositories, so the outcome does not depend on timing. These tests share the schema
 * {@code phonerush_test} and must not run in parallel.
 */
@Timeout(120)
class UnsafeCheckoutTest extends AbstractPhoneRushTest {

    private static final Duration TTL = Duration.ofSeconds(120);
    private static final long GAP_MS = 150;

    @Autowired
    private PlatformTransactionManager txManager;

    /** After its (real) read, every caller waits until all callers have read, so every one of them sees the same value. */
    private static final class AllHaveReadInventory extends InventoryRepository {

        private final CyclicBarrier allRead;

        AllHaveReadInventory(JdbcClient jdbc, CyclicBarrier allRead) {
            super(jdbc);
            this.allRead = allRead;
        }

        @Override
        public Optional<Integer> readAvailable(String sku) {
            Optional<Integer> value = super.readAvailable(sku);
            try {
                allRead.await(15, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted at the read barrier", e);
            } catch (BrokenBarrierException | TimeoutException e) {
                throw new IllegalStateException("read barrier broken: " + e, e);
            }
            return value;
        }
    }

    /** Can wait for a latch before reading and can open a latch after writing. */
    private static final class GatedInventory extends InventoryRepository {

        private final CountDownLatch awaitBeforeRead;
        private final CountDownLatch signalAfterWrite;

        GatedInventory(JdbcClient jdbc, CountDownLatch awaitBeforeRead, CountDownLatch signalAfterWrite) {
            super(jdbc);
            this.awaitBeforeRead = awaitBeforeRead;
            this.signalAfterWrite = signalAfterWrite;
        }

        @Override
        public Optional<Integer> readAvailable(String sku) {
            if (awaitBeforeRead != null) {
                Waits.await(awaitBeforeRead);
            }
            return super.readAvailable(sku);
        }

        @Override
        public void writeAvailable(String sku, int value) {
            super.writeAvailable(sku, value);
            if (signalAfterWrite != null) {
                signalAfterWrite.countDown();
            }
        }
    }

    /** Can open a latch after the key lookup, wait for a latch before the insert and open a latch after the insert. */
    private static final class GatedReservations extends ReservationRepository {

        private final CountDownLatch signalAfterLookup;
        private final CountDownLatch awaitBeforeInsert;
        private final CountDownLatch signalAfterInsert;

        GatedReservations(JdbcClient jdbc, CountDownLatch signalAfterLookup, CountDownLatch awaitBeforeInsert,
                CountDownLatch signalAfterInsert) {
            super(jdbc);
            this.signalAfterLookup = signalAfterLookup;
            this.awaitBeforeInsert = awaitBeforeInsert;
            this.signalAfterInsert = signalAfterInsert;
        }

        @Override
        public Optional<Reservation> findByKey(String idempotencyKey) {
            Optional<Reservation> found = super.findByKey(idempotencyKey);
            if (signalAfterLookup != null) {
                signalAfterLookup.countDown();
            }
            return found;
        }

        @Override
        public void insert(Reservation reservation) {
            if (awaitBeforeInsert != null) {
                Waits.await(awaitBeforeInsert);
            }
            super.insert(reservation);
            if (signalAfterInsert != null) {
                signalAfterInsert.countDown();
            }
        }
    }

    private record Rush(List<Outcome<ReserveOutcome>> outcomes, StockView view) {
    }

    /** Ten shoppers, stock 3, every thread reads available=3 before any thread writes. */
    private Rush rushUnsafe() {
        fillCarts(10, 1);
        CyclicBarrier allRead = new CyclicBarrier(10);
        UnsafeCheckoutStrategy unsafe = new UnsafeCheckoutStrategy(
                new AllHaveReadInventory(jdbc, allRead), carts, reservationRepo, eventsRepo, clock, TTL, GAP_MS);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            String shopperId = shopper(i);
            tasks.add(() -> unsafe.reserve(new ReserveCommand(shopperId, "unsafe-key-" + shopperId)));
        }
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        return new Rush(outcomes, stock());
    }

    @Test
    void theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation() {
        Rush rush = rushUnsafe();
        long reservations = reservationRepo.count();
        assertTrue(reservations > 3, "reservations=" + reservations);
        assertFalse(rush.view().reconciled(), rush.view().toString());
        // Every thread read 3 before any wrote, so with the barrier all ten succeed.
        assertEquals(10L, reservations);
        assertEquals(10, rush.view().reserved());
        assertEquals(3, rush.view().total());
    }

    @Test
    void theCheckConstraintsDidNotStopTheOversell() {
        Rush rush = rushUnsafe();
        // No database error reached any caller: every statement satisfied the CHECK constraints.
        for (Outcome<ReserveOutcome> outcome : rush.outcomes()) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
            assertFalse(outcome.value().replayed());
        }
        StockView view = rush.view();
        assertTrue(view.available() >= 0 && view.available() <= view.total(), "the row constraints still hold: " + view);
        assertFalse(view.reconciled(), "yet INV-STOCK is broken: " + view);
        assertTrue(view.reserved() > view.total(), "more units reserved than exist: " + view);
    }

    @Test
    void theBaselineLosesUpdatesAndTheAuditTrailDisagreesWithTheStockRow() {
        Rush rush = rushUnsafe();
        // Ten absolute writes of 3 - 1 leave 2: nine decrements were lost.
        assertEquals(2, rush.view().available());
        assertEquals(1, rush.view().total() - rush.view().available());
        assertEquals(-10L, eventsRepo.netDelta(SKU));
        assertEquals(10L, countEvents("UNSAFE_RESERVE"));
    }

    @Test
    void withoutConcurrencyTheBaselineLooksCorrectSoTheFlawIsARace() {
        fillCarts(4, 1);
        UnsafeCheckoutStrategy unsafe = new UnsafeCheckoutStrategy(
                inventoryRepo, carts, reservationRepo, eventsRepo, clock, TTL, 0);
        for (int i = 1; i <= 3; i++) {
            assertFalse(unsafe.reserve(new ReserveCommand(shopper(i), "seq-key-" + shopper(i))).replayed());
        }
        ApiException e = assertThrows(ApiException.class,
                () -> unsafe.reserve(new ReserveCommand(shopper(4), "seq-key-" + shopper(4))));
        assertEquals("out_of_stock", e.code());
        StockView view = stock();
        assertEquals(0, view.available());
        assertTrue(view.reconciled(), view.toString());
    }

    @Test
    void aDuplicateKeyDecrementsTheStockTwiceInTheBaselineButOnlyOnceInTheAtomicStrategy() {
        putCart("S001", 1);
        ReserveCommand command = new ReserveCommand("S001", "dup-key-0001");

        // Forced order: B looks the key up (finds nothing) -> A reads, writes and inserts -> B reads AFTER A's write,
        // writes again and only then meets the duplicate key at its INSERT (B's insert waits for A's insert).
        CountDownLatch bLookedUp = new CountDownLatch(1);
        CountDownLatch aWrote = new CountDownLatch(1);
        CountDownLatch aInserted = new CountDownLatch(1);
        UnsafeCheckoutStrategy a = new UnsafeCheckoutStrategy(
                new GatedInventory(jdbc, null, aWrote), carts,
                new GatedReservations(jdbc, null, bLookedUp, aInserted), eventsRepo, clock, TTL, 0);
        UnsafeCheckoutStrategy b = new UnsafeCheckoutStrategy(
                new GatedInventory(jdbc, aWrote, null), carts,
                new GatedReservations(jdbc, bLookedUp, aInserted, null), eventsRepo, clock, TTL, 0);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> a.reserve(command));
        tasks.add(() -> b.reserve(command));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);

        assertTrue(outcomes.get(0).ok(), String.valueOf(outcomes.get(0).error()));
        assertTrue(outcomes.get(1).ok(), String.valueOf(outcomes.get(1).error()));
        assertFalse(outcomes.get(0).value().replayed());
        assertTrue(outcomes.get(1).value().replayed(), "the second caller is told it is a replay");
        assertEquals(1, reservationRepo.count());
        StockView view = stock();
        assertEquals(1, view.available(), "one reservation but two units are gone: " + view);
        assertEquals(3 - 2, view.available());
        assertEquals(1, view.reserved());
        assertFalse(view.reconciled(), view.toString());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
    }

    @Test
    void theAtomicStrategyLeavesTwoUnitsWhenTheSameKeyArrivesTwiceAtOnce() {
        putCart("S001", 1);
        AtomicCheckoutStrategy atomic = new AtomicCheckoutStrategy(
                inventoryRepo, carts, reservationRepo, eventsRepo, txManager, clock, TTL);
        ReserveCommand command = new ReserveCommand("S001", "dup-key-0001");
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> atomic.reserve(command));
        tasks.add(() -> atomic.reserve(command));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);

        for (Outcome<ReserveOutcome> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(1, outcomes.stream().filter(o -> o.value().replayed()).count());
        assertEquals(1, reservationRepo.count());
        StockView view = stock();
        assertEquals(2, view.available());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
    }
}
