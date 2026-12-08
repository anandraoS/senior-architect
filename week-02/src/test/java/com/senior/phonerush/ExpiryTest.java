package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;
import com.senior.phonerush.support.TestClockConfig;

/**
 * Expiry with a controllable clock: the {@code MutableClock} bean replaces the production clock, so deadlines are crossed by
 * moving the clock, never by waiting. The background worker is disabled; sweeps are explicit calls. These tests share the
 * schema {@code phonerush_test} and must not run in parallel.
 */
@Timeout(120)
class ExpiryTest extends AbstractPhoneRushTest {

    private static final int BATCH = 50;

    /** Reserves one unit for the shopper at the current clock instant. */
    private Reservation reserve(String shopperId, String key) {
        putCart(shopperId, 1);
        ReserveOutcome outcome = strategy.reserve(new ReserveCommand(shopperId, key));
        assertFalse(outcome.replayed());
        return outcome.reservation();
    }

    private static Duration ttlOf(Reservation reservation) {
        return Duration.between(reservation.createdAt(), reservation.expiresAt());
    }

    private ReservationStatus statusOf(UUID id) {
        return reservationRepo.findById(id).orElseThrow().status();
    }

    private int sweep() {
        return expiry.expireDue(clock.instant(), BATCH);
    }

    @Test
    void afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        assertEquals(2, stock().available());
        clock.advance(ttlOf(reservation).plusSeconds(1));

        assertEquals(1, sweep());

        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        StockView view = stock();
        assertEquals(3, view.available());
        assertEquals(0, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(1L, countEvents("EXPIRE"));
        assertEquals(1L, countEvents("RESERVE"));
        assertEquals(0L, eventsRepo.netDelta(SKU));
    }

    @Test
    void aSecondSweepReleasesNothingSoNothingIsRestoredTwice() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));
        assertEquals(1, sweep());
        assertEquals(0, sweep());
        assertEquals(3, stock().available());
        assertEquals(1L, countEvents("EXPIRE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void aReservationBeforeItsDeadlineIsNotExpired() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).minusSeconds(1));
        assertEquals(0, sweep());
        assertEquals(ReservationStatus.RESERVED, statusOf(reservation.id()));
        assertEquals(2, stock().available());
        assertEquals(0L, countEvents("EXPIRE"));
    }

    @Test
    void confirmAfterTheSweepGives409ReservationExpired() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));
        sweep();
        ApiException e = assertThrows(ApiException.class, () -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
        assertEquals(409, e.status());
        assertEquals("reservation_expired", e.code());
        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        assertEquals(3, stock().available());
    }

    @Test
    void confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));

        ApiException e = assertThrows(ApiException.class, () -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
        assertEquals(409, e.status());
        assertEquals("reservation_expired", e.code());
        assertEquals(ReservationStatus.RESERVED, statusOf(reservation.id()), "the failed confirm must not change state");
        assertEquals(2, stock().available());

        assertEquals(1, sweep());
        assertEquals(0, sweep());
        assertEquals(3, stock().available());
        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        assertTrue(stock().reconciled());
    }

    @Test
    void confirmBeforeTheDeadlineSucceedsAndALaterSweepDoesNotReleaseIt() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(Duration.ofSeconds(10));
        ReserveOutcome confirmed = confirmService.confirm(reservation.id(), "SIMULATED_OK");
        assertEquals(ReservationStatus.CONFIRMED, confirmed.reservation().status());
        assertFalse(confirmed.replayed());
        assertTrue(confirmed.reservation().paymentRef().startsWith("SIM-"), confirmed.reservation().paymentRef());

        clock.advance(ttlOf(reservation).plusSeconds(60));
        assertEquals(0, sweep());
        assertEquals(ReservationStatus.CONFIRMED, statusOf(reservation.id()));
        StockView view = stock();
        assertEquals(2, view.available());
        assertEquals(1, view.confirmed());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(0L, countEvents("EXPIRE"));
    }

    @Test
    void anExpiredReservationFreesTheShopperToReserveAgain() {
        Reservation first = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(first).plusSeconds(1));
        assertEquals(1, sweep());

        ReserveOutcome second = strategy.reserve(new ReserveCommand("S001", "exp-key-0002"));
        assertFalse(second.replayed());
        assertEquals(ReservationStatus.RESERVED, second.reservation().status());
        assertEquals(2, stock().available());
        assertTrue(stock().reconciled());
    }

    /**
     * At exactly {@code expires_at} the guards are: confirm needs {@code expires_at > now} (false) and expiry needs
     * {@code expires_at <= now} (true), so expiry always wins deterministically, however the two calls are scheduled.
     * Twenty rounds with both calls released together; every round must end EXPIRED with the unit returned.
     */
    @Test
    void confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired() {
        for (int round = 0; round < 20; round++) {
            fixture.reset(3);
            clock.setInstant(TestClockConfig.START);
            Reservation reservation = reserve("S001", "race-key-" + round);
            clock.setInstant(reservation.expiresAt());

            List<Callable<Object>> tasks = new ArrayList<>();
            tasks.add(() -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
            tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
            List<Outcome<Object>> outcomes = Concurrent.runTogether(tasks);

            ReservationStatus status = statusOf(reservation.id());
            assertTrue(status == ReservationStatus.CONFIRMED || status == ReservationStatus.EXPIRED, "round " + round);
            StockView view = stock();
            assertTrue(view.reconciled(), "round " + round + ": " + view);
            assertEquals(view.total() - view.confirmed(), view.available(), "round " + round + ": " + view);
            assertEquals(ReservationStatus.EXPIRED, status, "round " + round + ": " + outcomes);
            assertEquals(409, outcomes.get(0).apiStatus(), "round " + round + ": " + outcomes);
            assertEquals("reservation_expired", outcomes.get(0).apiCode());
            assertTrue(outcomes.get(1).ok(), "round " + round + ": " + outcomes);
            assertEquals(1, outcomes.get(1).value(), "round " + round);
            assertEquals(3, view.available(), "round " + round);
        }
    }

    /** One millisecond before the deadline the roles flip: confirm is legal, expiry is not, confirm wins every round. */
    @Test
    void confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed() {
        for (int round = 0; round < 20; round++) {
            fixture.reset(3);
            clock.setInstant(TestClockConfig.START);
            Reservation reservation = reserve("S001", "pre-key-" + round);
            clock.setInstant(reservation.expiresAt().minusMillis(1));

            List<Callable<Object>> tasks = new ArrayList<>();
            tasks.add(() -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
            tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
            List<Outcome<Object>> outcomes = Concurrent.runTogether(tasks);

            assertTrue(outcomes.get(0).ok(), "round " + round + ": " + outcomes);
            assertEquals(0, outcomes.get(1).value(), "round " + round + ": " + outcomes);
            assertEquals(ReservationStatus.CONFIRMED, statusOf(reservation.id()), "round " + round);
            StockView view = stock();
            assertTrue(view.reconciled(), "round " + round + ": " + view);
            assertEquals(view.total() - view.confirmed(), view.available(), "round " + round);
            assertEquals(2, view.available(), "round " + round);
        }
    }

    @Test
    void twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce() {
        Instant created = clock.instant();
        Duration ttl = null;
        for (int i = 1; i <= 3; i++) {
            Reservation reservation = reserve(shopper(i), "multi-key-" + i + "-0000");
            ttl = ttlOf(reservation);
        }
        assertEquals(0, stock().available());
        clock.setInstant(created.plus(ttl).plusSeconds(1));

        List<Callable<Integer>> tasks = new ArrayList<>();
        tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
        tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
        List<Outcome<Integer>> outcomes = Concurrent.runTogether(tasks);

        for (Outcome<Integer> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(3, outcomes.get(0).value() + outcomes.get(1).value(), outcomes.toString());
        StockView view = stock();
        assertEquals(3, view.available());
        assertEquals(0, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(3L, countEvents("EXPIRE"));
    }
}
