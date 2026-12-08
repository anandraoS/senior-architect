package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

import com.senior.ordertown.baseline.config.Fixture;

/**
 * Model (area catalog): a product, as a SHARED MUTABLE class that the catalog, the order placement and the web layer all
 * touch.
 *
 * <p>BASELINE FLAW: public setters on a class that every area holds a reference to (the repository hands out the live
 * object), so any caller can change a price behind the catalog's back; and the class knows its own JSON shape
 * ({@link #toView()}). The modular app has an immutable {@code ProductView} record that the catalog module hands out, and a
 * separate controller that shapes the JSON.
 */
public class ProductRecord {

    private String id;
    private String name;
    private long priceMinor;

    /**
     * Creates a product.
     *
     * @param id         product id
     * @param name       display name
     * @param priceMinor unit price in minor units
     */
    public ProductRecord(String id, String name, long priceMinor) {
        this.id = id;
        this.name = name;
        this.priceMinor = priceMinor;
    }

    /** Product id. */
    public String getId() {
        return id;
    }

    /** Replaces the id (BASELINE FLAW: ids are not meant to change). */
    public void setId(String id) {
        this.id = id;
    }

    /** Display name. */
    public String getName() {
        return name;
    }

    /** Replaces the name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Unit price in minor units. */
    public long getPriceMinor() {
        return priceMinor;
    }

    /** Replaces the price. */
    public void setPriceMinor(long priceMinor) {
        this.priceMinor = priceMinor;
    }

    /** The contract JSON shape in contract field order: id, name, priceMinor, currency. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", id);
        view.put("name", name);
        view.put("priceMinor", priceMinor);
        view.put("currency", Fixture.CURRENCY);
        return view;
    }
}
