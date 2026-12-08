package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area order): one order line, a SHARED MUTABLE class used by every area.
 *
 * <p>BASELINE FLAW: the same object is the request line (price still zero), the line that the inventory repository reserves
 * and releases, the line that the shipment service commits, and the line that is stored and serialized. It is filled in
 * step by step as it travels through the call chain. The modular app uses three different immutable types for these roles
 * ({@code StockLine} of the shared kernel, {@code PlaceOrderCommand}, {@code OrderLineView}).
 */
public class OrderLineRecord {

    private final String productId;
    private final int quantity;
    private long unitPriceMinor;
    private long lineTotalMinor;

    private OrderLineRecord(String productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    /**
     * A requested line, not yet priced.
     *
     * @param productId product id
     * @param quantity  requested quantity
     * @return a line with price and total zero
     */
    public static OrderLineRecord requested(String productId, int quantity) {
        return new OrderLineRecord(productId, quantity);
    }

    /** Product id. */
    public String getProductId() {
        return productId;
    }

    /** Quantity. */
    public int getQuantity() {
        return quantity;
    }

    /** Unit price in minor units (zero until the order service prices the line). */
    public long getUnitPriceMinor() {
        return unitPriceMinor;
    }

    /** Sets the unit price. */
    public void setUnitPriceMinor(long unitPriceMinor) {
        this.unitPriceMinor = unitPriceMinor;
    }

    /** Line total in minor units (zero until priced). */
    public long getLineTotalMinor() {
        return lineTotalMinor;
    }

    /** Sets the line total. */
    public void setLineTotalMinor(long lineTotalMinor) {
        this.lineTotalMinor = lineTotalMinor;
    }

    /** The contract JSON shape: productId, quantity, unitPriceMinor, lineTotalMinor. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("productId", productId);
        view.put("quantity", quantity);
        view.put("unitPriceMinor", unitPriceMinor);
        view.put("lineTotalMinor", lineTotalMinor);
        return view;
    }
}
