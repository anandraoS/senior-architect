package com.senior.ordertown.catalog.internal;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (catalog): the module-private, immutable product store.
 *
 * <p>Role: implementation of {@link CatalogApi}. The two fixture products live ONLY here: no other module reads this
 * map, they ask through the API (the data-ownership rule of the lab, shown without a database). Because the catalog
 * never changes at run time, {@link #reset()} has nothing to restore; it exists so that every module store can be
 * reset uniformly by the platform.
 */
@Component
public class InMemoryCatalog implements CatalogApi, Resettable {

    private final Map<String, ProductView> products;

    /** Creates the catalog with the fixture products P1 "Notebook" (25000) and P2 "Desk Lamp" (120000). */
    public InMemoryCatalog() {
        Map<String, ProductView> fixture = new TreeMap<>();
        fixture.put("P1", new ProductView("P1", "Notebook", 25_000L));
        fixture.put("P2", new ProductView("P2", "Desk Lamp", 120_000L));
        this.products = Collections.unmodifiableMap(fixture);
    }

    @Override
    public List<ProductView> list() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<ProductView> find(String productId) {
        if (productId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(products.get(productId));
    }

    /** The catalog is immutable: nothing to reset. */
    @Override
    public void reset() {
        // intentionally empty: the fixture products are constants
    }
}
