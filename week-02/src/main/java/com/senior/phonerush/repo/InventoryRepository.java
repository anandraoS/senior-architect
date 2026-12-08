package com.senior.phonerush.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.phonerush.domain.Product;
import com.senior.phonerush.domain.StockView;

/**
 * Product and stock SQL. {@link #tryDecrement} is the heart of the correct design: one conditional UPDATE that both
 * checks and changes the stock under the row lock, so two concurrent buyers can never both take the last unit.
 * {@link #readAvailable} and {@link #writeAvailable} exist only for the flawed baseline.
 */
@Repository
public class InventoryRepository {

    private final JdbcClient jdbc;

    public InventoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Product> findProduct(String sku) {
        return jdbc.sql("""
                        SELECT p.sku, p.name, p.price_minor, p.currency, i.available
                          FROM products p JOIN inventory i ON i.sku = p.sku
                         WHERE p.sku = :sku
                        """)
                .param("sku", sku)
                .query((rs, n) -> new Product(
                        rs.getString("sku"), rs.getString("name"), rs.getLong("price_minor"),
                        rs.getString("currency"), rs.getInt("available")))
                .optional();
    }

    /** Lab only: occupies the current connection for {@code seconds} inside PostgreSQL ({@code pg_sleep}). */
    public void sleep(double seconds) {
        jdbc.sql("SELECT pg_sleep(:s)").param("s", seconds).query().listOfRows();
    }

    /** Atomic conditional decrement. Returns true when exactly one row changed, false when stock was insufficient. */
    public boolean tryDecrement(String sku, int qty) {
        int rows = jdbc.sql("UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty")
                .param("qty", Integer.valueOf(qty))
                .param("sku", sku)
                .update();
        return rows == 1;
    }

    public void increment(String sku, int qty) {
        jdbc.sql("UPDATE inventory SET available = available + :qty WHERE sku = :sku")
                .param("qty", Integer.valueOf(qty))
                .param("sku", sku)
                .update();
    }

    /** Flawed baseline, step 1: a plain read with no lock. */
    public Optional<Integer> readAvailable(String sku) {
        return jdbc.sql("SELECT available FROM inventory WHERE sku = :sku")
                .param("sku", sku)
                .query(Integer.class)
                .optional();
    }

    /** Flawed baseline, step 2: writes an ABSOLUTE value computed from the earlier read (lost update). */
    public void writeAvailable(String sku, int value) {
        jdbc.sql("UPDATE inventory SET available = :value WHERE sku = :sku")
                .param("value", Integer.valueOf(value))
                .param("sku", sku)
                .update();
    }

    /** One statement, therefore one snapshot: the numbers are consistent with each other. */
    public Optional<StockView> view(String sku) {
        List<StockView> rows = jdbc.sql("""
                        SELECT i.sku, i.total, i.available,
                               COALESCE((SELECT sum(r.qty) FROM reservations r
                                          WHERE r.sku = i.sku AND r.status = 'RESERVED'), 0) AS reserved,
                               COALESCE((SELECT sum(r.qty) FROM reservations r
                                          WHERE r.sku = i.sku AND r.status = 'CONFIRMED'), 0) AS confirmed
                          FROM inventory i
                         WHERE i.sku = :sku
                        """)
                .param("sku", sku)
                .query((rs, n) -> {
                    int total = rs.getInt("total");
                    int available = rs.getInt("available");
                    int reserved = rs.getInt("reserved");
                    int confirmed = rs.getInt("confirmed");
                    boolean reconciled = available >= 0 && available <= total
                            && available + reserved + confirmed == total;
                    return new StockView(rs.getString("sku"), total, available, reserved, confirmed, reconciled);
                })
                .list();
        return rows.stream().findFirst();
    }
}
