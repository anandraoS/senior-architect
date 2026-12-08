package com.senior.booknest.search;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * One page of results.
 *
 * @param total number of books that matched before paging
 * @param items the requested page, in the shared order (rating descending, id ascending)
 */
public record SearchResult(int total, List<Book> items) {
}
