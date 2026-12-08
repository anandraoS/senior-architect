package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;

/**
 * The correct checkout: one conditional UPDATE inside one transaction. Concurrency tests call the {@code CheckoutStrategy}
 * bean directly (the admission lane is covered elsewhere) from threads released together by a latch. These tests share the
 * schema {@code phonerush_test} with all other classes and must not run in parallel.
 */
@Timeout(120)
class AtomicCheckoutTest extends AbstractPhoneRushTest {

    /** Ten (or {@code shoppers}) shoppers with unique keys reserve at the same instant. */
    private List<Outcome<ReserveOutcome>> rush(int shoppers, int qty) {
        fillCarts(shoppers, qty);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 1; i <= shoppers; i++) {
            String shopperId = shopper(i);
            tasks.add(() -> strategy.reserve(new ReserveCommand(shopperId, "rush-key-" + shopperId)));
        }
        return Concurrent.runTogether(tasks);
    }

    private static long newReservations(List<Outcome<ReserveOutcome>> outcomes) {
        return outcomes.stream().filter(o -> o.ok() && !o.value().replayed()).count();
    }

    private static long outOfStock(List<Outcome<ReserveOutcome>> outcomes) {
        return outcomes.stream()
                .filter(o -> !o.ok() && o.apiStatus() == 409 && "out_of_stock".equals(o.apiCode()))
                .count();
    }

    @Test
    void tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        assertEquals(3, newReservations(outcomes), outcomes.toString());
        assertEquals(7, outOfStock(outcomes), outcomes.toString());
        assertEquals(10, outcomes.size());
    }

    @Test
    void afterTheRushStockReconcilesAndStockEventsSumToMinusThree() {
        rush(10, 1);
        StockView view = stock();
        assertEquals(0, view.available());
        assertEquals(3, view.reserved());
        assertEquals(0, view.confirmed());
        assertEquals(3, view.total());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-3L, eventsRepo.netDelta(SKU));
        assertEquals(3L, countEvents("RESERVE"));
    }

    @Test
    void theThreeWinnersAreThreeDifferentShoppersEachHoldingOneReservedRow() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        Set<String> winners = new HashSet<>();
        for (Outcome<ReserveOutcome> outcome : outcomes) {
            if (outcome.ok()) {
                winners.add(outcome.value().reservation().shopperId());
                assertEquals("RESERVED", outcome.value().reservation().status().name());
            }
        }
        assertEquals(3, winners.size());
        assertEquals(3, reservationRepo.count());
    }

    @Test
    void sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce() {
        putCart("S001", 1);
        ReserveCommand command = new ReserveCommand("S001", "replay-key-0001");
        ReserveOutcome first = checkoutService.reserve(command);
        ReserveOutcome second = checkoutService.reserve(command);
        assertFalse(first.replayed());
        assertTrue(second.replayed());
        assertEquals(first.reservation().id(), second.reservation().id());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(1L, countEvents("RESERVE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays() {
        putCart("S001", 1);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            tasks.add(() -> strategy.reserve(new ReserveCommand("S001", "dup-key-0001")));
        }
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        for (Outcome<ReserveOutcome> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(1, newReservations(outcomes), outcomes.toString());
        assertEquals(5, outcomes.stream().filter(o -> o.value().replayed()).count());
        Set<UUID> ids = new HashSet<>();
        outcomes.forEach(o -> ids.add(o.value().reservation().id()));
        assertEquals(1, ids.size());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
        assertEquals(1L, countEvents("RESERVE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock() {
        putCart("S001", 1);
        putCart("S002", 1);
        checkoutService.reserve(new ReserveCommand("S001", "shared-key-0001"));
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S002", "shared-key-0001")));
        assertEquals(422, e.status());
        assertEquals("idempotency_key_reused", e.code());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422() {
        putCart("S001", 1);
        putCart("S002", 1);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> strategy.reserve(new ReserveCommand("S001", "race-key-0001")));
        tasks.add(() -> strategy.reserve(new ReserveCommand("S002", "race-key-0001")));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        assertEquals(1, outcomes.stream().filter(Outcome::ok).count(), outcomes.toString());
        assertEquals(1, outcomes.stream()
                .filter(o -> o.apiStatus() == 422 && "idempotency_key_reused".equals(o.apiCode())).count(),
                outcomes.toString());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertTrue(stock().reconciled());
    }

    @Test
    void secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged() {
        putCart("S001", 1);
        checkoutService.reserve(new ReserveCommand("S001", "first-key-0001"));
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S001", "second-key-0001")));
        assertEquals(409, e.status());
        assertEquals("already_reserved", e.code());
        // The failed attempt decremented inside its transaction; the rollback must have returned that unit.
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(1L, countEvents("RESERVE"));
        assertEquals(-1L, eventsRepo.netDelta(SKU));
        assertTrue(stock().reconciled());
    }

    @Test
    void anEmptyCartGives404CartEmptyAndTouchesNothing() {
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S009", "empty-key-0001")));
        assertEquals(404, e.status());
        assertEquals("cart_empty", e.code());
        assertEquals(3, stock().available());
        assertEquals(0, reservationRepo.count());
        assertEquals(0L, countEvents("RESERVE"));
    }

    @Test
    void aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne() {
        fixture.reset(1);
        putCart("S001", 2);
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S001", "big-key-0001")));
        assertEquals(409, e.status());
        assertEquals("out_of_stock", e.code());
        StockView view = stock();
        assertEquals(1, view.available());
        assertEquals(1, view.total());
        assertTrue(view.reconciled());
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void tenShoppersWithQuantityTwoCartsShareStockThreeAsOneReservationOfTwoUnits() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 2);
        assertEquals(1, newReservations(outcomes), outcomes.toString());
        assertEquals(9, outOfStock(outcomes), outcomes.toString());
        StockView view = stock();
        assertEquals(1, view.available());
        assertEquals(2, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-2L, eventsRepo.netDelta(SKU));
    }

    @Test
    void stockResetToZeroGivesOutOfStockToEveryone() {
        fixture.reset(0);
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        assertEquals(10, outOfStock(outcomes), outcomes.toString());
        assertEquals(0, newReservations(outcomes));
        StockView view = stock();
        assertEquals(0, view.available());
        assertEquals(0, view.total());
        assertTrue(view.reconciled());
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void invalidStockValuesAreRejectedByTheFixtureResetWith400() {
        for (int invalid : new int[] {-1, 1001, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            ApiException e = assertThrows(ApiException.class, () -> fixture.reset(invalid), "stock " + invalid);
            assertEquals(400, e.status());
            assertEquals("invalid_request", e.code());
        }
        assertEquals(3, stock().total());
    }

    @Test
    void stockBoundariesZeroAndOneThousandAreAccepted() {
        assertEquals(1000, fixture.reset(1000));
        assertEquals(1000, stock().total());
        assertEquals(1000, stock().available());
        assertEquals(0, fixture.reset(0));
        assertEquals(0, stock().total());
        assertTrue(stock().reconciled());
    }
}
