package com.senior.booknest.catalog;

/**
 * An immutable catalogue entry. Money is integer minor units (priceMinor = 1299 means 12.99 in the simulated
 * currency); rating is integer tenths (45 means 4.5) so that scoring never needs floating point.
 */
public record Book(
        long id,
        String sku,
        String title,
        String author,
        Genre genre,
        int year,
        int priceMinor,
        int ratingTenths) {
}
