package com.senior.booknest.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.cache.CacheStats;
import com.senior.booknest.cache.RecommendationCache;

/** Read-only visibility into the recommendation cache (bounded-size evidence for the acceptance criteria). */
@RestController
public class CacheStatsController {

    private final RecommendationCache cache;

    public CacheStatsController(RecommendationCache cache) {
        this.cache = cache;
    }

    @GetMapping("/cache/stats")
    public CacheStats stats() {
        return cache.stats();
    }
}
