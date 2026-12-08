package com.senior.ordertown.ordering.internal;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Module internal (ordering): the single place where the ordering module words its business errors.
 *
 * <p>Role: factory of {@link DomainException}s, so one error code carries one message text inside the module (the
 * service and the controller both use it).
 */
public final class OrderErrors {

    private OrderErrors() {
    }

    /**
     * Unknown order id (also an id that does not match the id pattern).
     *
     * @return 404 kind, code {@code order_not_found}
     */
    public static DomainException orderNotFound() {
        return new DomainException(ErrorKind.NOT_FOUND, "order_not_found", "order not found");
    }

    /**
     * A cancel of an order that is not CONFIRMED.
     *
     * @param orderId the order
     * @param status  its current state
     * @return 409 kind, code {@code invalid_transition}
     */
    public static DomainException cannotCancel(String orderId, String status) {
        return new DomainException(ErrorKind.CONFLICT, "invalid_transition",
                "order " + orderId + " is " + status + ", only a CONFIRMED order can be cancelled");
    }

    /**
     * No lines, too many lines, a null line, or the same product twice.
     *
     * @param reason what is wrong
     * @return 422 kind, code {@code invalid_lines}
     */
    public static DomainException invalidLines(String reason) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_lines", reason);
    }

    /**
     * A quantity outside 1..100.
     *
     * @param productId the product of the first bad line
     * @param quantity  the offending quantity
     * @return 422 kind, code {@code invalid_quantity}
     */
    public static DomainException invalidQuantity(String productId, int quantity) {
        return new DomainException(ErrorKind.UNPROCESSABLE, "invalid_quantity",
                "quantity of " + productId + " must be between 1 and 100, got " + quantity);
    }

    /**
     * A product the catalog does not know.
     *
     * @param productId the first unknown product, in line order
     * @return 404 kind, code {@code product_not_found}
     */
    public static DomainException unknownProduct(String productId) {
        return new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "unknown product " + productId);
    }
}
