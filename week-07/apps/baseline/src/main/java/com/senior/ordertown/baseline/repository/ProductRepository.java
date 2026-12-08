package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.model.ProductRecord;

/**
 * Repository (area catalog): the in-memory products, ordered by id.
 *
 * <p>BASELINE FLAW: this repository is called directly by {@code OrderService} to price the lines (and by
 * {@code CatalogService} for the product endpoints), and it hands out the live {@link ProductRecord}. The modular app
 * lets {@code ordering} reach the catalog only through the {@code CatalogApi} interface that returns immutable views.
 */
@Component
public class ProductRepository {

    private final Map<String, ProductRecord> products = new TreeMap<>();

    /** Creates the repository with the fixture products. */
    public ProductRepository() {
        reset();
    }

    /** Restores the fixture products (lab reset). */
    public synchronized void reset() {
        products.clear();
        for (Fixture.Item item : Fixture.PRODUCTS) {
            products.put(item.id(), new ProductRecord(item.id(), item.name(), item.priceMinor()));
        }
    }

    /** All products ordered by id; the records are the live objects. */
    public synchronized List<ProductRecord> findAll() {
        return new ArrayList<>(products.values());
    }

    /** One product or null; the record is the live object. */
    public synchronized ProductRecord find(String id) {
        return products.get(id);
    }
}
