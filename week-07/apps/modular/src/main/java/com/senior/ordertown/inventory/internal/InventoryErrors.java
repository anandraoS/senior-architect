package com.senior.ordertown.inventory.internal;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Module internal (inventory): the single place where the inventory module words its business errors.
 *
 * <p>Role: factory of {@link DomainException}s, so that one error code carries one message text inside the module
 * (the store and the controller both use it).
 */
public final class InventoryErrors {

    private InventoryErrors() {
    }

    /**
     * An unknown product.
     *
     * @return 404 kind, code {@code product_not_found}
     */
    public static DomainException productNotFound() {
        return new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "product not found");
    }

    /**
     * A line that cannot be reserved.
     *
     * @param productId the product of the failing line
     * @param requested the quantity requested for that product (cumulative within the call)
     * @param available the units still available
     * @return 422 kind, code {@code insufficient_stock}
     */
    public static DomainException insufficientStock(String productId, long requested, int available) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "insufficient_stock",
                "insufficient stock for " + productId + ": requested " + requested + ", available " + available);
    }

    /**
     * A reservation without lines (defensive: ordering never sends one).
     *
     * @return 422 kind, code {@code invalid_lines}
     */
    public static DomainException noLines() {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_lines", "a reservation needs at least one line");
    }

    /**
     * A line with a quantity below one (defensive: ordering validates the range before it reserves).
     *
     * @param productId the product of the failing line
     * @return 422 kind, code {@code invalid_quantity}
     */
    public static DomainException badQuantity(String productId) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_quantity",
                "quantity of " + productId + " must be at least 1");
    }
}
