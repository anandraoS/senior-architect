package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Tokens;

/**
 * Inverted-index search. The snapshot already holds, for every token, the ascending positions of the books that
 * contain it; a query is answered by intersecting those sorted arrays, smallest first. Finding the matches costs
 * O(a + b) per intersection step over the posting lists involved, not O(catalogue size); heavily skewed lists
 * could use binary search or galloping instead. Ordering the m matches afterwards costs O(m log m) (shared
 * {@code SearchOrdering}), and an empty query matches every book, so it is a full scan plus a sort of the
 * whole catalogue.
 */
public final class IndexedBookSearch implements BookSearch {

    @Override
    public String name() {
        return "indexed";
    }

    @Override
    public SearchResult search(CatalogSnapshot snapshot, SearchQuery query) {
        Set<String> wanted = new LinkedHashSet<>(Tokens.of(query.text()));
        List<Book> books = snapshot.books();
        List<Book> matches = new ArrayList<>();
        if (wanted.isEmpty()) {
            for (Book book : books) {
                if (query.genre() == null || book.genre() == query.genre()) {
                    matches.add(book);
                }
            }
            return SearchOrdering.page(matches, query);
        }
        List<int[]> lists = new ArrayList<>(wanted.size());
        for (String token : wanted) {
            int[] postings = snapshot.postings(token);
            if (postings == null) {
                return new SearchResult(0, List.of());
            }
            lists.add(postings);
        }
        lists.sort(Comparator.comparingInt(array -> array.length));
        int[] result = lists.get(0);
        for (int i = 1; i < lists.size() && result.length > 0; i++) {
            result = intersect(result, lists.get(i));
        }
        for (int position : result) {
            Book book = books.get(position);
            if (query.genre() == null || book.genre() == query.genre()) {
                matches.add(book);
            }
        }
        return SearchOrdering.page(matches, query);
    }

    /** Intersection of two ascending int arrays using a two-pointer merge, O(a + b). */
    static int[] intersect(int[] a, int[] b) {
        int[] out = new int[Math.min(a.length, b.length)];
        int i = 0;
        int j = 0;
        int n = 0;
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                out[n++] = a[i];
                i++;
                j++;
            } else if (a[i] < b[j]) {
                i++;
            } else {
                j++;
            }
        }
        return Arrays.copyOf(out, n);
    }
}
