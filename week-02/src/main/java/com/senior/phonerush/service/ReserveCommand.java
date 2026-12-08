package com.senior.phonerush.service;

/**
 * A checkout request: which shopper, under which idempotency key. The quantity and SKU come from the shopper's cart, read
 * inside the reserving transaction.
 */
public record ReserveCommand(String shopperId, String idempotencyKey) {
}
