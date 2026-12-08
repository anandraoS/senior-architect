package com.senior.booknest.cache;

import java.util.Optional;

/** A cache of recommendation lists keyed by a string. Implementations are thread-safe. */
public interface RecommendationCache {

    Optional<CachedRecommendation> get(String key);

    void put(String key, CachedRecommendation value);

    /** Removes every entry; statistics counters are reset as well. */
    void clear();

    CacheStats stats();
}
