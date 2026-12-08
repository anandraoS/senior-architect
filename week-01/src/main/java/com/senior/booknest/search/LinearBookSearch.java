package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.List;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Tokens;

/**
 * FLAWED BASELINE (intentional CPU hotspot): scans every book and re-tokenises its title and author on every
 * query. Correct, but O(N x text length) per request, and it allocates a token list per book per query. The
 * indexed engine returns exactly the same results; the difference is cost. Used by scenario S01-04.
 */
public final class LinearBookSearch implements BookSearch {

    @Override
    public String name() {
        return "linear";
    }

    @Override
    public SearchResult search(CatalogSnapshot snapshot, SearchQuery query) {
        List<String> wanted = Tokens.of(query.text());
        List<Book> matches = new ArrayList<>();
        for (Book book : snapshot.books()) {
            if (query.genre() != null && book.genre() != query.genre()) {
                continue;
            }
            if (wanted.isEmpty() || Tokens.of(Tokens.textOf(book)).containsAll(wanted)) {
                matches.add(book);
            }
        }
        return SearchOrdering.page(matches, query);
    }
}
