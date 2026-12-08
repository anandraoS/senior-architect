package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only audit of every stock movement, written in the same transaction as the movement itself. */
@Repository
public class StockEventRepository {

    private final JdbcClient jdbc;

    public StockEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** {@code reason} must be one of RESERVE, EXPIRE, RESET, UNSAFE_RESERVE (enforced by a CHECK constraint). */
    public void append(String sku, int delta, String reason, UUID reservationId, Instant now) {
        jdbc.sql("""
                        INSERT INTO stock_events (sku, delta, reason, reservation_id, at)
                        VALUES (:sku, :delta, :reason, :rid, :at)
                        """)
                .param("sku", sku)
                .param("delta", Integer.valueOf(delta))
                .param("reason", reason)
                .param("rid", reservationId)
                .param("at", Sql.ts(now))
                .update();
    }

    /** Sum of all recorded deltas for the SKU (equals available - total-at-reset when the audit is complete). */
    public long netDelta(String sku) {
        return jdbc.sql("SELECT COALESCE(sum(delta), 0) FROM stock_events WHERE sku = :sku")
                .param("sku", sku)
                .query(Long.class)
                .single();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM stock_events").query(Long.class).single();
    }

    public int deleteAll() {
        return jdbc.sql("DELETE FROM stock_events").update();
    }
}
