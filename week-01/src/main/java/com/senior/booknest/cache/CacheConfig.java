package com.senior.booknest.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chooses the cache implementation from booknest.cache.mode. Secure default: bounded. */
@Configuration
public class CacheConfig {

    @Bean
    RecommendationCache recommendationCache(
            @Value("${booknest.cache.mode:bounded}") String mode,
            @Value("${booknest.cache.max-entries:500}") int maxEntries,
            @Value("${booknest.lab.enabled:false}") boolean labEnabled) {
        return switch (mode) {
            case "bounded" -> new BoundedRecommendationCache(maxEntries);
            case "leaky" -> {
                if (!labEnabled) {
                    throw new IllegalStateException(
                            "booknest.cache.mode=leaky is a lab-only flawed baseline; also set booknest.lab.enabled=true");
                }
                yield new LeakyRecommendationCache();
            }
            default -> throw new IllegalStateException("booknest.cache.mode must be bounded or leaky, was: " + mode);
        };
    }
}
