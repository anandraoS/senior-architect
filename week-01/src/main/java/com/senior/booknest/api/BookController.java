package com.senior.booknest.api;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.Genre;
import com.senior.booknest.search.BookSearch;
import com.senior.booknest.search.SearchEngines;
import com.senior.booknest.search.SearchQuery;
import com.senior.booknest.search.SearchResult;

/** Catalogue search and lookup. */
@RestController
public class BookController {

    private static final int MAX_QUERY_LENGTH = 100;

    /** Response of {@code GET /books}. */
    public record BooksResponse(
            int total, int limit, int offset, String engine, long catalogVersion, List<Book> items) {
    }

    private final CatalogStore store;
    private final SearchEngines engines;
    private final boolean labEnabled;

    public BookController(
            CatalogStore store, SearchEngines engines, @Value("${booknest.lab.enabled:false}") boolean labEnabled) {
        this.store = store;
        this.engines = engines;
        this.labEnabled = labEnabled;
    }

    /**
     * Searches by free text (all tokens must match title or author), optional genre, paged.
     * The {@code engine} override (linear|indexed) exists only in lab mode and is refused (400) otherwise.
     */
    @GetMapping("/books")
    public BooksResponse search(
            @RequestParam(name = "q", defaultValue = "") String q,
            @RequestParam(name = "genre", required = false) String genre,
            @RequestParam(name = "limit", defaultValue = "20") int limit,
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @RequestParam(name = "engine", required = false) String engine) {
        if (q.length() > MAX_QUERY_LENGTH) {
            throw new ApiException(400, "invalid_parameter", "q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        Genre genreFilter = null;
        if (genre != null && !genre.isBlank()) {
            genreFilter = Genre.parse(genre)
                    .orElseThrow(() -> new ApiException(400, "invalid_parameter", "unknown genre"));
        }
        SearchQuery query;
        try {
            query = new SearchQuery(q, genreFilter, limit, offset);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_parameter", e.getMessage());
        }
        BookSearch search = engines.indexed();
        if (engine != null) {
            if (!labEnabled) {
                throw new ApiException(400, "invalid_parameter", "the engine override is available only in lab mode");
            }
            search = engines.byName(engine);
            if (search == null) {
                throw new ApiException(400, "invalid_parameter", "engine must be linear or indexed");
            }
        }
        CatalogSnapshot snapshot = store.snapshot();
        SearchResult result = search.search(snapshot, query);
        return new BooksResponse(result.total(), limit, offset, search.name(), snapshot.version(), result.items());
    }

    @GetMapping("/books/{id}")
    public Book byId(@PathVariable("id") long id) {
        Book book = store.snapshot().byId(id);
        if (book == null) {
            throw new ApiException(404, "book_not_found", "no book with id " + id);
        }
        return book;
    }
}
