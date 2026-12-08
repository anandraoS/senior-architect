package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;

/**
 * Reservation SQL. Two guarded UPDATEs ({@link #confirm} and {@link #expireOne}) both require {@code status='RESERVED'},
 * so for any one reservation at most one of them can succeed: confirm and expiry are mutually exclusive without locks.
 */
@Repository
public class ReservationRepository {

    /** Units to return to stock after a successful expiry. */
    public record Released(String sku, int qty) {
    }

    private static final String COLUMNS =
            "id, idempotency_key, shopper_id, sku, qty, status, payment_ref, created_at, expires_at, updated_at";

    private static final RowMapper<Reservation> MAPPER = (rs, n) -> new Reservation(
            rs.getObject("id", UUID.class),
            rs.getString("idempotency_key"),
            rs.getString("shopper_id"),
            rs.getString("sku"),
            rs.getInt("qty"),
            ReservationStatus.valueOf(rs.getString("status")),
            rs.getString("payment_ref"),
            Sql.instant(rs, "created_at"),
            Sql.instant(rs, "expires_at"),
            Sql.instant(rs, "updated_at"));

    private final JdbcClient jdbc;

    public ReservationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Reservation> findByKey(String idempotencyKey) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM reservations WHERE idempotency_key = :key")
                .param("key", idempotencyKey)
                .query(MAPPER)
                .optional();
    }

    public Optional<Reservation> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM reservations WHERE id = :id")
                .param("id", id)
                .query(MAPPER)
                .optional();
    }

    /**
     * Inserts a reservation. A {@link org.springframework.dao.DuplicateKeyException} means either the idempotency key or
     * the one-active-reservation-per-shopper index was violated; the caller tells them apart by re-reading the key.
     */
    public void insert(Reservation r) {
        jdbc.sql("""
                        INSERT INTO reservations
                            (id, idempotency_key, shopper_id, sku, qty, status, payment_ref, created_at, expires_at, updated_at)
                        VALUES (:id, :key, :shopper, :sku, :qty, :status, :ref, :created, :expires, :updated)
                        """)
                .param("id", r.id())
                .param("key", r.idempotencyKey())
                .param("shopper", r.shopperId())
                .param("sku", r.sku())
                .param("qty", Integer.valueOf(r.qty()))
                .param("status", r.status().name())
                .param("ref", r.paymentRef())
                .param("created", Sql.ts(r.createdAt()))
                .param("expires", Sql.ts(r.expiresAt()))
                .param("updated", Sql.ts(r.updatedAt()))
                .update();
    }

    /** RESERVED to CONFIRMED, only before the deadline. Returns the number of rows changed (0 or 1). */
    public int confirm(UUID id, String paymentRef, Instant now) {
        return jdbc.sql("""
                        UPDATE reservations
                           SET status = 'CONFIRMED', payment_ref = :ref, updated_at = :now
                         WHERE id = :id AND status = 'RESERVED' AND expires_at > :now
                        """)
                .param("ref", paymentRef)
                .param("now", Sql.ts(now))
                .param("id", id)
                .update();
    }

    /** Ids of reservations whose deadline has passed, oldest first (a hint; each is re-guarded by {@link #expireOne}). */
    public List<UUID> findDueIds(Instant now, int batch) {
        return jdbc.sql("""
                        SELECT id FROM reservations
                         WHERE status = 'RESERVED' AND expires_at <= :now
                         ORDER BY expires_at
                         LIMIT :batch
                        """)
                .param("now", Sql.ts(now))
                .param("batch", Integer.valueOf(batch))
                .query((rs, n) -> rs.getObject("id", UUID.class))
                .list();
    }

    /** RESERVED to EXPIRED if still due; returns what to give back, or empty when someone else won the race. */
    public Optional<Released> expireOne(UUID id, Instant now) {
        return jdbc.sql("""
                        UPDATE reservations
                           SET status = 'EXPIRED', updated_at = :now
                         WHERE id = :id AND status = 'RESERVED' AND expires_at <= :now
                        RETURNING sku, qty
                        """)
                .param("now", Sql.ts(now))
                .param("id", id)
                .query((rs, n) -> new Released(rs.getString("sku"), rs.getInt("qty")))
                .optional();
    }

    public int deleteAll() {
        return jdbc.sql("DELETE FROM reservations").update();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM reservations").query(Long.class).single();
    }
}
