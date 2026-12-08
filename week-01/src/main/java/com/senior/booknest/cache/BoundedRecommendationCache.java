package com.senior.booknest.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The CORRECT implementation: a least-recently-used cache with a hard entry bound, built on an access-ordered
 * {@link LinkedHashMap}. Every operation is {@code synchronized}; the critical sections are O(1), so a single
 * lock is adequate at this scale (a striped or Caffeine-style cache is discussed in docs/18).
 */
public final class BoundedRecommendationCache implements RecommendationCache {

    private final int maxEntries;
    private final LinkedHashMap<String, CachedRecommendation> map;
    private long hits;
    private long misses;
    private long evictions;

    public BoundedRecommendationCache(int maxEntries) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be at least 1");
        }
        this.maxEntries = maxEntries;
        this.map = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedRecommendation> eldest) {
                if (size() > BoundedRecommendationCache.this.maxEntries) {
                    BoundedRecommendationCache.this.evictions++;
                    return true;
                }
                return false;
            }
        };
    }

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
        evictions = 0;
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats("bounded", hits, misses, evictions, map.size(), maxEntries);
    }
}
