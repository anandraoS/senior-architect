package com.senior.phonerush.repo;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Seeding SQL: the startup fixture (insert if missing) and the explicit, destructive reset of THIS schema. */
@Repository
public class FixtureRepository {

    private final JdbcClient jdbc;

    public FixtureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void ensureProduct(String sku, String name, long priceMinor, String currency) {
        jdbc.sql("""
                        INSERT INTO products (sku, name, price_minor, currency)
                        VALUES (:sku, :name, :price, :currency)
                        ON CONFLICT (sku) DO NOTHING
                        """)
                .param("sku", sku)
                .param("name", name)
                .param("price", priceMinor)
                .param("currency", currency)
                .update();
    }

    public void ensureInventory(String sku, int stock) {
        jdbc.sql("""
                        INSERT INTO inventory (sku, total, available)
                        VALUES (:sku, :stock, :stock)
                        ON CONFLICT (sku) DO NOTHING
                        """)
                .param("sku", sku)
                .param("stock", Integer.valueOf(stock))
                .update();
    }

    /** Sets total and available to {@code stock}; the caller has already emptied carts, reservations and events. */
    public void setStock(String sku, int stock) {
        jdbc.sql("UPDATE inventory SET total = :stock, available = :stock WHERE sku = :sku")
                .param("stock", Integer.valueOf(stock))
                .param("sku", sku)
                .update();
    }

    public int deleteCarts() {
        return jdbc.sql("DELETE FROM carts").update();
    }
}
