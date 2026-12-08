package com.senior.ordertown.ordering;

import java.util.List;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API (ordering): the command to place an order.
 *
 * <p>Role: published type of the {@code ordering} module. It carries already shape-checked input (the web layer parsed
 * and pattern-checked the ids); the business validation (line count, quantity range) belongs to {@code place}.
 *
 * @param customerId the customer id
 * @param lines      the requested lines, as shared-kernel stock lines
 */
public record PlaceOrderCommand(String customerId, List<StockLine> lines) {
}
