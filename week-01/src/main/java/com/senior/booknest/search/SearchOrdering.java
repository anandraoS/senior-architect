package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * The one ordering and paging rule shared by every engine: rating descending, then id ascending. Sharing it is
 * what makes "identical results" a property of the code rather than of luck.
 */
final class SearchOrdering {

    static final Comparator<Book> ORDER = (a, b) -> {
        int byRating = Integer.compare(b.ratingTenths(), a.ratingTenths());
        return byRating != 0 ? byRating : Long.compare(a.id(), b.id());
    };

    private SearchOrdering() {
    }

    /** Sorts the matches (O(m log m)) and returns the requested page together with the total match count. */
    static SearchResult page(List<Book> matches, SearchQuery query) {
        List<Book> sorted = new ArrayList<>(matches);
        sorted.sort(ORDER);
        int total = sorted.size();
        int from = Math.min(query.offset(), total);
        int to = Math.min(total, from + query.limit());
        return new SearchResult(total, List.copyOf(sorted.subList(from, to)));
    }
}
