package com.senior.phonerush.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;

/**
 * Releases unpaid reservations. Each candidate is handled in its own short transaction: the guarded
 * {@code UPDATE ... WHERE status='RESERVED' AND expires_at <= now RETURNING sku, qty} either wins (exactly one row) and the
 * same transaction gives exactly that quantity back, or returns nothing because a confirm or another sweeper got there first.
 * Running two sweepers at once is therefore safe: each reservation is released at most once.
 */
@Service
public class ExpiryService {

    private final ReservationRepository reservations;
    private final InventoryRepository inventory;
    private final StockEventRepository events;
    private final TransactionTemplate tx;
    private final AtomicLong expiredTotal = new AtomicLong();
    private volatile Instant lastRunAt;

    public ExpiryService(
            ReservationRepository reservations, InventoryRepository inventory, StockEventRepository events,
            PlatformTransactionManager txManager) {
        this.reservations = reservations;
        this.inventory = inventory;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(5);
    }

    /** Expires up to {@code batch} due reservations as of {@code now}; returns how many this call actually released. */
    public int expireDue(Instant now, int batch) {
        List<UUID> due = reservations.findDueIds(now, batch);
        int expired = 0;
        for (UUID id : due) {
            Boolean released = tx.execute(status -> {
                Optional<ReservationRepository.Released> won = reservations.expireOne(id, now);
                if (won.isEmpty()) {
                    return Boolean.FALSE;
                }
                ReservationRepository.Released r = won.get();
                inventory.increment(r.sku(), r.qty());
                events.append(r.sku(), r.qty(), "EXPIRE", id, now);
                return Boolean.TRUE;
            });
            if (Boolean.TRUE.equals(released)) {
                expired++;
            }
        }
        expiredTotal.addAndGet(expired);
        lastRunAt = now;
        return expired;
    }

    public long expiredTotal() {
        return expiredTotal.get();
    }

    public Instant lastRunAt() {
        return lastRunAt;
    }
}
