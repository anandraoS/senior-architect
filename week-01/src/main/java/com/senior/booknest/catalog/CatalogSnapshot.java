package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An immutable, internally consistent view of the whole catalogue: the books in id order, an id map, the set of
 * SKUs and an inverted index from token to the ascending positions of the books that contain it.
 *
 * <p>Nothing here is mutated after construction, so any number of request threads may read a snapshot without
 * locking. {@link CatalogStore} publishes a new snapshot through one volatile reference (copy-on-write), which
 * gives readers a safe publication through the Java Memory Model's volatile happens-before edge.
 */
public final class CatalogSnapshot {

    private final long version;
    private final List<Book> books;
    private final Map<Long, Book> byId;
    private final Set<String> skus;
    private final Map<String, int[]> index;
    private final long nextId;

    public CatalogSnapshot(long version, List<Book> books) {
        this.version = version;
        this.books = List.copyOf(books);
        Map<Long, Book> ids = new HashMap<>(Math.max(16, this.books.size() * 2));
        Set<String> skuSet = new HashSet<>(Math.max(16, this.books.size() * 2));
        Map<String, List<Integer>> building = new HashMap<>();
        long max = 0;
        for (int position = 0; position < this.books.size(); position++) {
            Book book = this.books.get(position);
            ids.put(book.id(), book);
            skuSet.add(book.sku());
            max = Math.max(max, book.id());
            for (String token : new LinkedHashSet<>(Tokens.of(Tokens.textOf(book)))) {
                building.computeIfAbsent(token, key -> new ArrayList<>()).add(position);
            }
        }
        Map<String, int[]> frozen = new HashMap<>(building.size() * 2);
        for (Map.Entry<String, List<Integer>> entry : building.entrySet()) {
            List<Integer> positions = entry.getValue();
            int[] array = new int[positions.size()];
            for (int i = 0; i < array.length; i++) {
                array[i] = positions.get(i);
            }
            frozen.put(entry.getKey(), array);
        }
        this.byId = Collections.unmodifiableMap(ids);
        this.skus = Collections.unmodifiableSet(skuSet);
        this.index = Collections.unmodifiableMap(frozen);
        this.nextId = max + 1;
    }

    public long version() {
        return version;
    }

    /** Unmodifiable list of all books, in ascending id order. */
    public List<Book> books() {
        return books;
    }

    public int size() {
        return books.size();
    }

    /** The book with this id, or null. */
    public Book byId(long id) {
        return byId.get(id);
    }

    public boolean containsSku(String sku) {
        return skus.contains(sku);
    }

    /** Ascending positions (indexes into {@link #books()}) of books containing the token, or null if none. */
    public int[] postings(String token) {
        return index.get(token);
    }

    /** The id the next imported book receives. */
    public long nextId() {
        return nextId;
    }
}
