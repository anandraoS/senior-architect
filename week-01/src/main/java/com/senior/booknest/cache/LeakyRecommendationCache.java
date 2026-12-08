package com.senior.booknest.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * FLAWED BASELINE (intentional memory leak): an unbounded map. Because the cache key includes the caller's
 * {@code session} value, an unbounded set of distinct sessions produces an unbounded set of entries, each
 * retaining its padding. Nothing is ever evicted. It is selectable only when booknest.lab.enabled=true
 * (see {@link CacheConfig}) and exists so that scenario S01-01 can show, with a heap histogram and heap-after-GC
 * numbers, what an unbounded cache does and how the bounded cache fixes it.
 */
public final class LeakyRecommendationCache implements RecommendationCache {

    private final Map<String, CachedRecommendation> map = new HashMap<>();
    private long hits;
    private long misses;

    @Override
    public synchronized Optional<CachedRecommendation> get(String key) {
        CachedRecommendation value = map.get(key);
        if (value == null) {
            misses++;
            return Optional.empty();
        }
        hits++;
        return Optional.of(value);
    }

    @Override
    public synchronized void put(String key, CachedRecommendation value) {
        map.put(key, value);
    }

    @Override
    public synchronized void clear() {
        map.clear();
        hits = 0;
        misses = 0;
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats("leaky", hits, misses, 0, map.size(), -1);
    }
}
