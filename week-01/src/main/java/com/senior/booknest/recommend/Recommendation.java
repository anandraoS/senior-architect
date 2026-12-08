package com.senior.booknest.recommend;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * A recommendation response.
 *
 * @param customerId     the customer
 * @param catalogVersion catalogue version the list was computed against
 * @param cacheHit       true when served from the cache
 * @param items          recommended books, best first
 */
public record Recommendation(long customerId, long catalogVersion, boolean cacheHit, List<Book> items) {
}
