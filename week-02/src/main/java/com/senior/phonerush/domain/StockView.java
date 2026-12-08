package com.senior.phonerush.domain;

/**
 * Inventory reconciliation for one SKU.
 *
 * @param sku        product
 * @param total      units in the fixture
 * @param available  units not held by any reservation
 * @param reserved   units held by RESERVED reservations
 * @param confirmed  units held by CONFIRMED reservations
 * @param reconciled invariant INV-STOCK: {@code available + reserved + confirmed == total} and {@code 0 <= available <= total}
 */
public record StockView(String sku, int total, int available, int reserved, int confirmed, boolean reconciled) {
}
