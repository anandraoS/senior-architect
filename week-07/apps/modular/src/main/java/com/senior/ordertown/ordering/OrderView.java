package com.senior.ordertown.ordering;

import java.util.List;

/**
 * Module API (ordering): an immutable snapshot of an order.
 *
 * <p>Role: published type of the {@code ordering} module. The status is a plain string (one of {@code CONFIRMED},
 * {@code INVOICED}, {@code SHIPPED}, {@code CANCELLED}) so that no other module needs the internal status enum.
 *
 * @param orderId    the id, {@code ORD-} plus six digits
 * @param customerId the customer id
 * @param status     the lifecycle state at the time the snapshot was taken
 * @param lines      the priced lines in the order they were placed
 * @param totalMinor the sum of the line totals (no tax)
 * @param createdAt  UTC ISO-8601 timestamp with seconds
 */
public record OrderView(String orderId, String customerId, String status, List<OrderLineView> lines,
                        long totalMinor, String createdAt) {
}
