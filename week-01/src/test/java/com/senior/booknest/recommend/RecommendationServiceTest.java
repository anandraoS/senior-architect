package com.senior.booknest.recommend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.BoundedRecommendationCache;
import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.CsvImporter;
import com.senior.booknest.catalog.Genre;

class RecommendationServiceTest {

    private CatalogStore store;
    private BoundedRecommendationCache cache;
    private RecommendationService service;

    @BeforeEach
    void setUp() {
        store = new CatalogStore(1_000, 20);
        cache = new BoundedRecommendationCache(50);
        service = new RecommendationService(store, cache, 16);
    }

    /** The documented score, written out independently of the production code. */
    private static int expectedScore(Book book, Genre favourite) {
        return book.ratingTenths() * 10 + (book.genre() == favourite ? 150 : 0) + Math.max(0, book.year() - 2000);
    }

    @Test
    void firstCallMissesAndSecondCallHitsWithIdenticalItems() {
        Recommendation first = service.recommend(1, 10, "s1");
        Recommendation second = service.recommend(1, 10, "s1");
        assertFalse(first.cacheHit());
        assertTrue(second.cacheHit());
        assertEquals(10, first.items().size());
        assertEquals(first.items(), second.items());
        assertEquals(1L, first.catalogVersion());
        assertEquals(1L, first.customerId());
    }

    @Test
    void sessionAndLimitArePartsOfTheCacheKey() {
        assertFalse(service.recommend(1, 10, "a").cacheHit());
        assertFalse(service.recommend(1, 10, "b").cacheHit());
        assertTrue(service.recommend(1, 10, "a").cacheHit());
        assertFalse(service.recommend(1, 5, "a").cacheHit());
        assertFalse(service.recommend(2, 10, "a").cacheHit());
        assertEquals(4, cache.stats().size());
    }

    @Test
    void resultsFollowTheDocumentedScoreAndTieBreak() {
        for (long customerId = 1; customerId <= 5; customerId++) {
            Genre favourite = store.customer(customerId).orElseThrow().favoriteGenre();
            List<Book> expected = store.snapshot().books().stream()
                    .sorted(Comparator.<Book>comparingInt(book -> -expectedScore(book, favourite))
                            .thenComparingLong(Book::id))
                    .limit(7)
                    .toList();
            Recommendation actual = service.recommend(customerId, 7, "order-" + customerId);
            assertEquals(expected, actual.items(), "customer " + customerId);
        }
    }

    @Test
    void scoreIsIntegerRatingPlusGenreBonusPlusRecency() {
        Book recent = new Book(1, "X-1", "T", "A", Genre.FICTION, 2010, 1000, 45);
        assertEquals(450 + 150 + 10, RecommendationService.score(recent, Genre.FICTION));
        assertEquals(450 + 10, RecommendationService.score(recent, Genre.SCIENCE));
        Book old = new Book(2, "X-2", "T", "A", Genre.FICTION, 1990, 1000, 45);
        assertEquals(450, RecommendationService.score(old, Genre.SCIENCE));
        assertEquals(600, RecommendationService.score(old, Genre.FICTION));
    }

    @Test
    void unknownCustomerIsA404() {
        ApiException e = assertThrows(ApiException.class, () -> service.recommend(999, 10, "s"));
        assertEquals(404, e.status());
        assertEquals("customer_not_found", e.code());
    }

    @Test
    void anImportChangesTheCatalogueVersionAndThereforeTheCacheKey() {
        assertFalse(service.recommend(1, 10, "v").cacheHit());
        assertTrue(service.recommend(1, 10, "v").cacheHit());
        store.importCsv(CsvImporter.HEADER + "\nR-1,Recommended Extra,Zed Author,FICTION,2024,1000,50\n");
        Recommendation afterImport = service.recommend(1, 10, "v");
        assertFalse(afterImport.cacheHit(), "a new catalogue version must not be served from the old key");
        assertEquals(2L, afterImport.catalogVersion());
    }

    @Test
    void limitIsHonouredAndSmallCataloguesReturnEverything() {
        assertEquals(1, service.recommend(1, 1, "l").items().size());
        assertEquals(50, service.recommend(1, 50, "l").items().size());
        RecommendationService tiny = new RecommendationService(new CatalogStore(3, 1), new BoundedRecommendationCache(5), 0);
        assertEquals(3, tiny.recommend(1, 10, "t").items().size());
    }

    @Test
    void manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound() {
        for (int i = 0; i < 300; i++) {
            service.recommend(1, 10, "session-" + i);
        }
        assertEquals(50, cache.stats().size());
        assertEquals(250, cache.stats().evictions());
    }

    @Test
    void paddingMustBeWithinItsDocumentedRange() {
        assertThrows(IllegalArgumentException.class, () -> new RecommendationService(store, cache, -1));
        assertThrows(IllegalArgumentException.class, () -> new RecommendationService(store, cache, 2_000_000));
    }
}
