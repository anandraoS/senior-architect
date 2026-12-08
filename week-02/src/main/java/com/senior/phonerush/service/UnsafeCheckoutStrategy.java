package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * INTENTIONALLY FLAWED BASELINE (lab only, never the default). It reads the stock, decides in Java, then writes an absolute
 * value, each statement in its own auto-commit transaction:
 * <pre>
 *   available = SELECT available ...        -- two buyers can both read 3
 *   (optional gap, amplifies the race)
 *   UPDATE inventory SET available = :available - :qty   -- lost update: both write 2
 *   INSERT reservation ...                  -- no constraint stops the sale of units that do not exist
 * </pre>
 * Consequences: more reservations than stock (oversell); {@code available} no longer matches the reservations (INV-STOCK
 * broken); and because nothing is transactional, a duplicate idempotency key fails at the INSERT AFTER the stock was already
 * written. Whether that shows up as a double decrement depends on the interleaving: two requests that both read 3 both write
 * the same absolute value 2, which hides the second decrement, whereas a request that reads after the first write but looked
 * up the key before the first insert writes 1 for a single reservation. The CHECK constraints on {@code inventory} cannot
 * detect any of this: that is the point of the demonstration. The race exists without the gap; the gap only makes it
 * reliable to observe.
 */
public class UnsafeCheckoutStrategy implements CheckoutStrategy {

    private final InventoryRepository inventory;
    private final CartRepository carts;
    private final ReservationRepository reservations;
    private final StockEventRepository events;
    private final Clock clock;
    private final Duration ttl;
    private final long gapMs;

    public UnsafeCheckoutStrategy(
            InventoryRepository inventory, CartRepository carts, ReservationRepository reservations,
            StockEventRepository events, Clock clock, Duration ttl, long gapMs) {
        this.inventory = inventory;
        this.carts = carts;
        this.reservations = reservations;
        this.events = events;
        this.clock = clock;
        this.ttl = ttl;
        this.gapMs = gapMs;
    }

    @Override
    public ReserveOutcome reserve(ReserveCommand command) {
        Optional<Reservation> known = reservations.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return AtomicCheckoutStrategy.replayOrConflict(known.get(), command);
        }
        CartLine line = AtomicCheckoutStrategy.CartLines.single(carts.lines(command.shopperId()));
        int available = inventory.readAvailable(line.sku())
                .orElseThrow(() -> new ApiException(404, "unknown_sku", "unknown product"));
        if (available < line.qty()) {
            throw new ApiException(409, "out_of_stock", "not enough stock for " + line.sku());
        }
        pauseForGap();
        inventory.writeAvailable(line.sku(), available - line.qty());
        Instant now = clock.instant();
        Reservation reservation = new Reservation(
                UUID.randomUUID(), command.idempotencyKey(), command.shopperId(), line.sku(), line.qty(),
                ReservationStatus.RESERVED, null, now, now.plus(ttl), now);
        try {
            reservations.insert(reservation);
        } catch (DuplicateKeyException e) {
            // Flaw: the stock was already decremented above and nothing rolls it back.
            Optional<Reservation> winner = reservations.findByKey(command.idempotencyKey());
            if (winner.isPresent()) {
                return AtomicCheckoutStrategy.replayOrConflict(winner.get(), command);
            }
            throw new ApiException(409, "already_reserved", "shopper already holds a reservation for this product");
        }
        events.append(line.sku(), -line.qty(), "UNSAFE_RESERVE", reservation.id(), now);
        return new ReserveOutcome(reservation, false);
    }

    private void pauseForGap() {
        if (gapMs <= 0) {
            return;
        }
        try {
            Thread.sleep(gapMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "interrupted", "interrupted during the unsafe gap");
        }
    }
}
