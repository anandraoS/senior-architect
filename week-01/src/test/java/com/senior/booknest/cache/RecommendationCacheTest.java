package com.senior.booknest.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class RecommendationCacheTest {

    private static CachedRecommendation entry() {
        return new CachedRecommendation(1L, List.of(), new byte[0]);
    }

    @Test
    void boundedCacheEvictsTheLeastRecentlyUsedEntry() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(3);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        cache.put("d", entry());
        assertEquals(3, cache.stats().size());
        assertTrue(cache.get("a").isEmpty(), "a was the eldest and must be evicted");
        assertTrue(cache.get("b").isPresent());
        assertTrue(cache.get("c").isPresent());
        assertTrue(cache.get("d").isPresent());
        assertEquals(1, cache.stats().evictions());
    }

    @Test
    void aGetRefreshesRecency() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(3);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        assertTrue(cache.get("a").isPresent());
        cache.put("d", entry());
        assertTrue(cache.get("b").isEmpty(), "b became the eldest after a was read");
        assertTrue(cache.get("a").isPresent());
        assertTrue(cache.get("c").isPresent());
        assertTrue(cache.get("d").isPresent());
    }

    @Test
    void statisticsCountHitsMissesAndEvictions() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(2);
        assertTrue(cache.get("x").isEmpty());
        cache.put("x", entry());
        assertTrue(cache.get("x").isPresent());
        cache.put("y", entry());
        cache.put("z", entry());
        CacheStats stats = cache.stats();
        assertEquals("bounded", stats.mode());
        assertEquals(1, stats.hits());
        assertEquals(1, stats.misses());
        assertEquals(1, stats.evictions());
        assertEquals(2, stats.size());
        assertEquals(2, stats.maxEntries());
    }

    @Test
    void clearEmptiesTheCacheAndResetsCounters() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(2);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        cache.get("c");
        cache.get("missing");
        cache.clear();
        CacheStats stats = cache.stats();
        assertEquals(0, stats.size());
        assertEquals(0, stats.hits());
        assertEquals(0, stats.misses());
        assertEquals(0, stats.evictions());
    }

    @Test
    void constructorRejectsANonPositiveBound() {
        assertThrows(IllegalArgumentException.class, () -> new BoundedRecommendationCache(0));
        assertThrows(IllegalArgumentException.class, () -> new BoundedRecommendationCache(-1));
    }

    @Test
    void leakyCacheGrowsWithoutBound() {
        LeakyRecommendationCache cache = new LeakyRecommendationCache();
        for (int i = 0; i < 5_000; i++) {
            cache.put("k" + i, entry());
        }
        CacheStats stats = cache.stats();
        assertEquals("leaky", stats.mode());
        assertEquals(5_000, stats.size());
        assertEquals(0, stats.evictions());
        assertEquals(-1, stats.maxEntries());
        assertTrue(cache.get("k0").isPresent(), "nothing is ever evicted");
    }

    @Test
    void concurrentPutsNeverExceedTheBound() throws Exception {
        final int bound = 50;
        final int threads = 4;
        final int putsPerThread = 2_000;
        BoundedRecommendationCache cache = new BoundedRecommendationCache(bound);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger oversize = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int thread = t;
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < putsPerThread; i++) {
                        cache.put("t" + thread + "-" + i, entry());
                        if (cache.stats().size() > bound) {
                            oversize.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(60, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(0, oversize.get(), "the bound was exceeded while threads were running");
        CacheStats stats = cache.stats();
        assertEquals(bound, stats.size());
        assertEquals(threads * putsPerThread - bound, stats.evictions());
    }

    @Test
    void configurationHonoursModeAndGuardsTheLeakyBaseline() {
        CacheConfig config = new CacheConfig();
        assertInstanceOf(BoundedRecommendationCache.class, config.recommendationCache("bounded", 10, false));
        assertInstanceOf(LeakyRecommendationCache.class, config.recommendationCache("leaky", 10, true));
        assertThrows(IllegalStateException.class, () -> config.recommendationCache("leaky", 10, false));
        assertThrows(IllegalStateException.class, () -> config.recommendationCache("bogus", 10, true));
        assertFalse(config.recommendationCache("bounded", 10, false) instanceof LeakyRecommendationCache);
    }
}
