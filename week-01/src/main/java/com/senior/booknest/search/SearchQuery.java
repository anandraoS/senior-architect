package com.senior.booknest.search;

import com.senior.booknest.catalog.Genre;

/**
 * A validated search request.
 *
 * @param text   free text; every token must match (empty matches every book)
 * @param genre  optional genre filter, null for any
 * @param limit  page size, 1..100
 * @param offset number of results to skip, 0..10,000
 */
public record SearchQuery(String text, Genre genre, int limit, int offset) {

    public static final int MAX_LIMIT = 100;
    public static final int MAX_OFFSET = 10_000;

    public SearchQuery {
        text = text == null ? "" : text;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be 1.." + MAX_LIMIT);
        }
        if (offset < 0 || offset > MAX_OFFSET) {
            throw new IllegalArgumentException("offset must be 0.." + MAX_OFFSET);
        }
    }
}
