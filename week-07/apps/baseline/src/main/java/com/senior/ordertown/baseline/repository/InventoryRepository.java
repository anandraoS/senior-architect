package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderLineRecord;

/**
 * Repository (area inventory): the in-memory stock per product, ordered by product id, with ONE lock (the instance) so that
 * {@link #reserveAll} is atomic: all lines are checked, then all are applied, or nothing changes.
 *
 * <p>BASELINE FLAW 1: this repository is called directly by {@code OrderService} (reserve, release) and by
 * {@code ShipmentService} (commit), so the stock rules are spread over three services. The modular app reaches stock only
 * through {@code InventoryApi.reserve} and the {@code InventorySubscriber}.
 *
 * <p>BASELINE FLAW 2: the methods take {@link OrderLineRecord}, a model class of the ORDER area, so the inventory area
 * depends on the order area's model; and {@link #findAll()} hands out the live {@link InventoryRecord}s.
 */
@Component
public class InventoryRepository {

    private final Map<String, InventoryRecord> stock = new TreeMap<>();

    /** Creates the repository with the fixture stock. */
    public InventoryRepository() {
        reset();
    }

    /** Restores the fixture stock (P1 5, P2 1) with nothing reserved (lab reset). */
    public synchronized void reset() {
        stock.clear();
        for (Map.Entry<String, Integer> entry : Fixture.INITIAL_STOCK.entrySet()) {
            stock.put(entry.getKey(), new InventoryRecord(entry.getKey(), entry.getValue()));
        }
    }

    /** All stock records ordered by product id; the records are the live objects. */
    public synchronized List<InventoryRecord> findAll() {
        return new ArrayList<>(stock.values());
    }

    /** One stock record or null; the record is the live object. */
    public synchronized InventoryRecord find(String productId) {
        return stock.get(productId);
    }

    /**
     * Reserves every line, all or nothing. Lines are checked in order and the FIRST line that cannot be reserved decides.
     *
     * @param lines the lines (distinct products, validated by the caller)
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found or 422 insufficient_stock; nothing
     *                                                           is reserved then
     */
    public synchronized void reserveAll(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record == null) {
                throw Errors.productNotFound();
            }
            if (record.available() < line.getQuantity()) {
                throw Errors.insufficientStock();
            }
        }
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            record.setReserved(record.getReserved() + line.getQuantity());
        }
    }

    /**
     * Releases the reservation of a cancelled order: {@code reserved -= quantity}.
     *
     * @param lines the lines of the order
     */
    public synchronized void release(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record != null) {
                record.setReserved(record.getReserved() - line.getQuantity());
            }
        }
    }

    /**
     * Commits the reservation of a shipped order: {@code onHand -= quantity} and {@code reserved -= quantity}.
     *
     * @param lines the lines of the order
     */
    public synchronized void commit(List<OrderLineRecord> lines) {
        for (OrderLineRecord line : lines) {
            InventoryRecord record = stock.get(line.getProductId());
            if (record != null) {
                record.setOnHand(record.getOnHand() - line.getQuantity());
                record.setReserved(record.getReserved() - line.getQuantity());
            }
        }
    }
}
