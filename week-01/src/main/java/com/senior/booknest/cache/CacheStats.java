package com.senior.booknest.cache;

/**
 * Point-in-time cache statistics.
 *
 * @param mode       "bounded" or "leaky"
 * @param hits       lookups that found an entry
 * @param misses     lookups that did not
 * @param evictions  entries removed to honour the bound (always 0 for the leaky cache)
 * @param size       current number of entries
 * @param maxEntries the bound, or -1 when unbounded
 */
public record CacheStats(String mode, long hits, long misses, long evictions, int size, int maxEntries) {
}
