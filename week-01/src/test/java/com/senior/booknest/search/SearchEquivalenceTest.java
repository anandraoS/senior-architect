package com.senior.booknest.search;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Genre;
import com.senior.booknest.catalog.SyntheticData;
import com.senior.booknest.catalog.Tokens;

class SearchEquivalenceTest {

    private static final int SIZE = 2_000;

    private final CatalogSnapshot snapshot = new CatalogSnapshot(1, SyntheticData.books(SIZE));
    private final BookSearch linear = new LinearBookSearch();
    private final BookSearch indexed = new IndexedBookSearch();

    private void assertSameResults(String text, Genre genre, int limit, int offset) {
        SearchQuery query = new SearchQuery(text, genre, limit, offset);
        SearchResult fromLinear = linear.search(snapshot, query);
        SearchResult fromIndexed = indexed.search(snapshot, query);
        String label = "q='" + text + "' genre=" + genre + " limit=" + limit + " offset=" + offset;
        assertEquals(fromLinear.total(), fromIndexed.total(), "total for " + label);
        assertEquals(fromLinear.items(), fromIndexed.items(), "items for " + label);
    }

    @Test
    void enginesReturnIdenticalResultsForManyQueries() {
        String[] texts = {
            "", "garden", "the garden", "zzzunknown", "GARDEN", "garden!!!", "garden, river", "of the",
            "archer", "garden garden", "  the   of  ", "Silent Orchard", "1950", "bn"
        };
        for (String text : texts) {
            assertSameResults(text, null, 20, 0);
            assertSameResults(text, null, 100, 0);
        }
        assertTrue(texts.length >= 12);
    }

    @Test
    void enginesAgreeWithGenreFiltersAndPaging() {
        for (Genre genre : Genre.values()) {
            assertSameResults("garden", genre, 20, 0);
            assertSameResults("", genre, 50, 0);
        }
        assertSameResults("the", null, 10, 5);
        assertSameResults("the", null, 10, 1_000);
        assertSameResults("the", null, 5, 10_000);
        assertSameResults("of the", Genre.FICTION, 3, 1);
    }

    @Test
    void queriesThatShouldMatchActuallyMatch() {
        SearchQuery garden = new SearchQuery("garden", null, 100, 0);
        assertTrue(indexed.search(snapshot, garden).total() > 0, "'garden' must match something");
        SearchQuery ofThe = new SearchQuery("of the", null, 100, 0);
        assertTrue(indexed.search(snapshot, ofThe).total() > 0, "'of the' must match something");
        SearchQuery none = new SearchQuery("zzzunknown", null, 100, 0);
        assertEquals(0, indexed.search(snapshot, none).total());
        assertTrue(indexed.search(snapshot, none).items().isEmpty());
    }

    @Test
    void emptyQueryMatchesTheWholeCatalogue() {
        SearchQuery all = new SearchQuery("", null, 100, 0);
        assertEquals(SIZE, indexed.search(snapshot, all).total());
        assertEquals(SIZE, linear.search(snapshot, all).total());
        for (Genre genre : Genre.values()) {
            long expected = snapshot.books().stream().filter(book -> book.genre() == genre).count();
            SearchQuery query = new SearchQuery("", genre, 100, 0);
            assertEquals((int) expected, indexed.search(snapshot, query).total(), "genre " + genre);
            assertEquals((int) expected, linear.search(snapshot, query).total(), "genre " + genre);
        }
    }

    @Test
    void resultsAreOrderedByRatingDescendingThenIdAscending() {
        SearchResult result = indexed.search(snapshot, new SearchQuery("the", null, 100, 0));
        List<Book> items = result.items();
        assertTrue(items.size() > 1);
        for (int i = 1; i < items.size(); i++) {
            Book previous = items.get(i - 1);
            Book current = items.get(i);
            assertTrue(previous.ratingTenths() >= current.ratingTenths(), "rating order at " + i);
            if (previous.ratingTenths() == current.ratingTenths()) {
                assertTrue(previous.id() < current.id(), "id order at " + i);
            }
        }
    }

    @Test
    void pagesConcatenateToTheFullIndependentlyOrderedList() {
        List<Book> expected = new ArrayList<>();
        for (Book book : snapshot.books()) {
            if (Tokens.of(Tokens.textOf(book)).contains("the")) {
                expected.add(book);
            }
        }
        expected.sort(Comparator.<Book>comparingInt(book -> -book.ratingTenths()).thenComparingLong(Book::id));

        List<Book> paged = new ArrayList<>();
        int total = -1;
        for (int offset = 0; offset <= SearchQuery.MAX_OFFSET; offset += 100) {
            SearchResult page = indexed.search(snapshot, new SearchQuery("the", null, 100, offset));
            total = page.total();
            if (page.items().isEmpty()) {
                break;
            }
            paged.addAll(page.items());
        }
        assertEquals(expected.size(), total);
        assertEquals(expected, paged);
    }

    @Test
    void intersectOfSortedArraysIsCorrect() {
        assertArrayEquals(new int[] {3, 5}, IndexedBookSearch.intersect(new int[] {1, 3, 5, 7}, new int[] {3, 4, 5, 8}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[] {1, 2}, new int[] {3, 4}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[0], new int[] {1, 2}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[] {1, 2}, new int[0]));
        assertArrayEquals(new int[] {1, 2, 3}, IndexedBookSearch.intersect(new int[] {1, 2, 3}, new int[] {1, 2, 3}));
        assertArrayEquals(new int[] {2}, IndexedBookSearch.intersect(new int[] {2}, new int[] {0, 1, 2, 3, 4}));
    }

    @Test
    void searchQueryRejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 101, 0));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 10, -1));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 10, 10_001));
        assertEquals("", new SearchQuery(null, null, 10, 0).text());
    }
}
