package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * The correct reservation. One transaction does everything that must be all-or-nothing:
 * <ol>
 *   <li>look up the idempotency key (a known key replays the original reservation);</li>
 *   <li>read the cart line;</li>
 *   <li>{@code UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty}: the database checks
 *       and changes the stock under the row lock, so concurrent buyers serialise on that row; zero rows changed means
 *       409 {@code out_of_stock};</li>
 *   <li>insert the reservation; a duplicate key (a concurrent request with the same key) rolls the whole transaction back,
 *       which returns the unit, and the winner's row is then replayed;</li>
 *   <li>append a stock event.</li>
 * </ol>
 * No connection is held while anything slow happens: payment is simulated elsewhere, outside any transaction.
 */
public class AtomicCheckoutStrategy implements CheckoutStrategy {

    private final InventoryRepository inventory;
    private final CartRepository carts;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final Duration ttl;

    public AtomicCheckoutStrategy(
            InventoryRepository inventory, CartRepository carts, ReservationRepository reservations,
            StockEventRepository events, PlatformTransactionManager txManager, Clock clock, Duration ttl) {
        this.inventory = inventory;
        this.carts = carts;
        this.reservations = reservations;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(5);
        this.clock = clock;
        this.ttl = ttl;
    }

    @Override
    public ReserveOutcome reserve(ReserveCommand command) {
        try {
            return tx.execute(status -> doReserve(command));
        } catch (DuplicateKeyException e) {
            // The failed statement aborted the transaction and the template rolled it back (the unit is returned).
            // Which unique constraint fired? If the key now exists, a concurrent request with this key won.
            Optional<Reservation> winner = reservations.findByKey(command.idempotencyKey());
            if (winner.isPresent()) {
                return replayOrConflict(winner.get(), command);
            }
            throw new ApiException(409, "already_reserved", "shopper already holds a reservation for this product");
        }
    }

    private ReserveOutcome doReserve(ReserveCommand command) {
        Optional<Reservation> known = reservations.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return replayOrConflict(known.get(), command);
        }
        CartLine line = CartLines.single(carts.lines(command.shopperId()));
        if (!inventory.tryDecrement(line.sku(), line.qty())) {
            // The conditional UPDATE waited for the row lock, so a concurrent request with the same key may have just taken
            // the last unit and committed. Under READ COMMITTED this new statement sees that commit: replay, do not reject.
            Optional<Reservation> concurrentWinner = reservations.findByKey(command.idempotencyKey());
            if (concurrentWinner.isPresent()) {
                return replayOrConflict(concurrentWinner.get(), command);
            }
            throw new ApiException(409, "out_of_stock", "not enough stock for " + line.sku());
        }
        Instant now = clock.instant();
        Reservation reservation = new Reservation(
                UUID.randomUUID(), command.idempotencyKey(), command.shopperId(), line.sku(), line.qty(),
                ReservationStatus.RESERVED, null, now, now.plus(ttl), now);
        reservations.insert(reservation);
        events.append(line.sku(), -line.qty(), "RESERVE", reservation.id(), now);
        return new ReserveOutcome(reservation, false);
    }

    /** Same key and same shopper: replay. Same key but another shopper: the key was reused, which is a client error. */
    static ReserveOutcome replayOrConflict(Reservation existing, ReserveCommand command) {
        if (!existing.shopperId().equals(command.shopperId())) {
            throw new ApiException(422, "idempotency_key_reused", "the idempotency key belongs to a different shopper");
        }
        return new ReserveOutcome(existing, true);
    }

    /** Small helper shared with the unsafe strategy. */
    static final class CartLines {

        private CartLines() {
        }

        static CartLine single(List<CartLine> lines) {
            if (lines.isEmpty()) {
                throw new ApiException(404, "cart_empty", "the cart has no lines");
            }
            if (lines.size() > 1) {
                throw new ApiException(400, "invalid_request", "this lab reserves exactly one cart line per shopper");
            }
            return lines.get(0);
        }
    }
}
