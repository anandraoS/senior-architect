package com.senior.booknest.cache;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * A cached recommendation list. {@code padding} is deliberate ballast (booknest.cache.padding-bytes) so that
 * each entry has a realistic, tunable memory footprint; it makes leaks visible in a heap histogram and in heap
 * usage after a forced GC without needing millions of requests.
 */
public record CachedRecommendation(long catalogVersion, List<Book> books, byte[] padding) {
}
