package com.senior.ordertown.inventory.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (inventory): the module-private stock store and reservation book.
 *
 * <p>Role: implementation of {@link InventoryApi}. ONE lock guards every read and write, so a reservation is atomic:
 * {@link #reserve} first checks every line against the stock (also counting a product that appears twice in the same
 * call) and only then applies all of them, or throws and changes nothing. That is the inventory invariant the lab races
 * 10 parallel orders against: {@code 0 <= reserved <= onHand} at every moment.
 *
 * <p>Reservations are stored by order id with a state ({@code ACTIVE}, {@code COMMITTED}, {@code RELEASED}). The state
 * makes {@link #reserve} idempotent per order id and makes {@link #commit} and {@link #release} idempotent too: the
 * second call of either finds the reservation no longer {@code ACTIVE} and changes nothing (returns {@code false}).
 * Commit and release are NOT on {@link InventoryApi}: only this module's {@link InventorySubscriber} calls them, in
 * reaction to domain events.
 */
@Component
public class InMemoryInventory implements InventoryApi, Resettable {

    private enum State { ACTIVE, COMMITTED, RELEASED }

    private static final class Level {
        private int onHand;
        private int reserved;

        private Level(int onHand) {
            this.onHand = onHand;
        }

        private int available() {
            return onHand - reserved;
        }

        private StockView view(String productId) {
            return new StockView(productId, onHand, reserved, available());
        }
    }

    private static final class Reservation {
        private final List<StockLine> lines;
        private State state = State.ACTIVE;

        private Reservation(List<StockLine> lines) {
            this.lines = lines;
        }
    }

    private final Object lock = new Object();
    private final Map<String, Level> levels = new TreeMap<>();
    private final Map<String, Reservation> reservations = new HashMap<>();
    private long duplicatesIgnored;

    /** Creates the inventory with the fixture stock (P1 5, P2 1). */
    public InMemoryInventory() {
        loadFixture();
    }

    @Override
    public List<StockView> stockAll() {
        synchronized (lock) {
            List<StockView> result = new ArrayList<>();
            for (Map.Entry<String, Level> entry : levels.entrySet()) {
                result.add(entry.getValue().view(entry.getKey()));
            }
            return List.copyOf(result);
        }
    }

    @Override
    public Optional<StockView> stock(String productId) {
        synchronized (lock) {
            Level level = productId == null ? null : levels.get(productId);
            return level == null ? Optional.empty() : Optional.of(level.view(productId));
        }
    }

    @Override
    public void reserve(String orderId, List<StockLine> lines) {
        Objects.requireNonNull(orderId, "orderId");
        List<StockLine> copy = List.copyOf(Objects.requireNonNull(lines, "lines"));
        synchronized (lock) {
            if (reservations.containsKey(orderId)) {
                return; // idempotent: a reservation for this order already exists (in any state)
            }
            if (copy.isEmpty()) {
                throw InventoryErrors.noLines();
            }
            // Phase 1: check every line, in line order, against the stock minus what this call already claims.
            Map<String, Long> claimed = new HashMap<>();
            for (StockLine line : copy) {
                if (line.quantity() < 1) {
                    throw InventoryErrors.badQuantity(line.productId());
                }
                Level level = levels.get(line.productId());
                if (level == null) {
                    throw InventoryErrors.productNotFound();
                }
                long total = claimed.merge(line.productId(), (long) line.quantity(), Long::sum);
                if (total > level.available()) {
                    throw InventoryErrors.insufficientStock(line.productId(), total, level.available());
                }
            }
            // Phase 2: nothing failed, apply everything (still under the same lock).
            for (StockLine line : copy) {
                levels.get(line.productId()).reserved += line.quantity();
            }
            reservations.put(orderId, new Reservation(copy));
        }
    }

    /**
     * Commits the reservation of a shipped order: {@code onHand -= q} and {@code reserved -= q} for each line.
     *
     * @param orderId the shipped order
     * @return {@code true} when an ACTIVE reservation was committed; {@code false} when there is none or it is
     *         already committed or released (nothing changes)
     */
    public boolean commit(String orderId) {
        synchronized (lock) {
            Reservation reservation = reservations.get(orderId);
            if (reservation == null || reservation.state != State.ACTIVE) {
                return false;
            }
            for (StockLine line : reservation.lines) {
                Level level = levels.get(line.productId());
                level.onHand -= line.quantity();
                level.reserved -= line.quantity();
            }
            reservation.state = State.COMMITTED;
            return true;
        }
    }

    /**
     * Releases the reservation of a cancelled order: {@code reserved -= q} for each line, {@code onHand} unchanged.
     *
     * @param orderId the cancelled order
     * @return {@code true} when an ACTIVE reservation was released; {@code false} when there is none or it is already
     *         committed or released (nothing changes)
     */
    public boolean release(String orderId) {
        synchronized (lock) {
            Reservation reservation = reservations.get(orderId);
            if (reservation == null || reservation.state != State.ACTIVE) {
                return false;
            }
            for (StockLine line : reservation.lines) {
                levels.get(line.productId()).reserved -= line.quantity();
            }
            reservation.state = State.RELEASED;
            return true;
        }
    }

    /** Counts one event that this module ignored (duplicate event id, or a reservation no longer applicable). */
    public void recordDuplicateIgnored() {
        synchronized (lock) {
            duplicatesIgnored++;
        }
    }

    @Override
    public long duplicateEventsIgnored() {
        synchronized (lock) {
            return duplicatesIgnored;
        }
    }

    /** Restores the fixture stock, forgets every reservation and zeroes the counter (lab reset). */
    @Override
    public void reset() {
        synchronized (lock) {
            reservations.clear();
            duplicatesIgnored = 0;
            loadFixture();
        }
    }

    private void loadFixture() {
        synchronized (lock) {
            levels.clear();
            for (Map.Entry<String, Integer> entry : Fixture.INITIAL_STOCK.entrySet()) {
                levels.put(entry.getKey(), new Level(entry.getValue()));
            }
        }
    }
}
