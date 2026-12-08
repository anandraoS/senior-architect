package com.senior.phonerush.repo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.CartLine;

/** Cart SQL. A cart line is only a statement of intent: it never changes inventory. */
@Repository
public class CartRepository {

    private final JdbcClient jdbc;

    public CartRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Insert or replace the line for (shopper, sku). Idempotent by construction. */
    public void upsert(String shopperId, String sku, int qty, Instant now) {
        jdbc.sql("""
                        INSERT INTO carts (shopper_id, sku, qty, updated_at)
                        VALUES (:shopper, :sku, :qty, :now)
                        ON CONFLICT (shopper_id, sku) DO UPDATE SET qty = EXCLUDED.qty, updated_at = EXCLUDED.updated_at
                        """)
                .param("shopper", shopperId)
                .param("sku", sku)
                .param("qty", Integer.valueOf(qty))
                .param("now", Sql.ts(now))
                .update();
    }

    public Optional<CartLine> find(String shopperId, String sku) {
        return jdbc.sql("SELECT sku, qty FROM carts WHERE shopper_id = :shopper AND sku = :sku")
                .param("shopper", shopperId)
                .param("sku", sku)
                .query((rs, n) -> new CartLine(rs.getString("sku"), rs.getInt("qty")))
                .optional();
    }

    public List<CartLine> lines(String shopperId) {
        return jdbc.sql("SELECT sku, qty FROM carts WHERE shopper_id = :shopper ORDER BY sku")
                .param("shopper", shopperId)
                .query((rs, n) -> new CartLine(rs.getString("sku"), rs.getInt("qty")))
                .list();
    }
}
