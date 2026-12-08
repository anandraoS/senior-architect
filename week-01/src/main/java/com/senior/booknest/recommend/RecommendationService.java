package com.senior.booknest.recommend;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.CachedRecommendation;
import com.senior.booknest.cache.RecommendationCache;
import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.Customer;
import com.senior.booknest.catalog.Genre;

/**
 * Computes personalised recommendations and caches them.
 *
 * <p>Score (integers only): {@code ratingTenths * 10 + (genre == favourite ? 150 : 0) + max(0, year - 2000)}.
 * Ties are broken by lower id. The cache key is {@code version|customerId|limit|session}: including the catalogue
 * version makes a stale list impossible after an import, and including the caller-supplied {@code session} is the
 * deliberate trigger for the leak in the flawed baseline cache (many distinct sessions, many distinct keys).
 */
@Service
public class RecommendationService {

    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 50;

    private final CatalogStore store;
    private final RecommendationCache cache;
    private final int paddingBytes;

    public RecommendationService(
            CatalogStore store,
            RecommendationCache cache,
            @Value("${booknest.cache.padding-bytes:65536}") int paddingBytes) {
        if (paddingBytes < 0 || paddingBytes > 1_048_576) {
            throw new IllegalArgumentException("booknest.cache.padding-bytes must be 0..1048576");
        }
        this.store = store;
        this.cache = cache;
        this.paddingBytes = paddingBytes;
    }

    /**
     * @throws ApiException 404 when the customer does not exist
     */
    public Recommendation recommend(long customerId, int limit, String session) {
        CatalogSnapshot snapshot = store.snapshot();
        Customer customer = store.customer(customerId)
                .orElseThrow(() -> new ApiException(404, "customer_not_found", "no customer with id " + customerId));
        String key = snapshot.version() + "|" + customerId + "|" + limit + "|" + session;
        Optional<CachedRecommendation> hit = cache.get(key);
        if (hit.isPresent()) {
            CachedRecommendation cached = hit.get();
            return new Recommendation(customerId, cached.catalogVersion(), true, cached.books());
        }
        List<Book> top = topBooks(snapshot, customer.favoriteGenre(), limit);
        cache.put(key, new CachedRecommendation(snapshot.version(), top, new byte[paddingBytes]));
        return new Recommendation(customerId, snapshot.version(), false, top);
    }

    /** Integer score of a book for a customer who prefers {@code favourite}. */
    static int score(Book book, Genre favourite) {
        return book.ratingTenths() * 10 + (book.genre() == favourite ? 150 : 0) + Math.max(0, book.year() - 2000);
    }

    private record Scored(int score, Book book) {
    }

    /** Top {@code limit} books by score using a bounded min-heap: O(N log limit). */
    static List<Book> topBooks(CatalogSnapshot snapshot, Genre favourite, int limit) {
        // Head of the queue is the WORST kept candidate: lowest score, and for equal scores the highest id.
        Comparator<Scored> worstFirst = (a, b) -> {
            int byScore = Integer.compare(a.score(), b.score());
            return byScore != 0 ? byScore : Long.compare(b.book().id(), a.book().id());
        };
        PriorityQueue<Scored> heap = new PriorityQueue<>(limit + 1, worstFirst);
        for (Book book : snapshot.books()) {
            Scored candidate = new Scored(score(book, favourite), book);
            if (heap.size() < limit) {
                heap.add(candidate);
            } else if (worstFirst.compare(candidate, heap.peek()) > 0) {
                heap.poll();
                heap.add(candidate);
            }
        }
        List<Scored> kept = new ArrayList<>(heap);
        kept.sort(worstFirst.reversed());
        List<Book> result = new ArrayList<>(kept.size());
        for (Scored scored : kept) {
            result.add(scored.book());
        }
        return List.copyOf(result);
    }
}
