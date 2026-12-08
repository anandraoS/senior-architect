package com.senior.payplay.domain;

/**
 * An order of the fictional shop: id, total in minor units (1 INR = 100) and currency. Immutable value.
 */
public record Order(String orderId, long amount, String currency) {
}
