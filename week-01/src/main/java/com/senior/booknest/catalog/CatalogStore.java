package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Holds the current catalogue snapshot and the customers.
 *
 * <p>Readers call {@link #snapshot()} (one volatile read, no lock). Writers are serialised by
 * {@code synchronized} on {@link #importCsv(String)}; a writer builds a complete new snapshot off to the side and
 * publishes it with a single volatile write, so a reader never sees a half-applied import.
 */
@Component
public class CatalogStore {

    /** Hard ceiling on catalogue size (heap protection for the lab). */
    public static final int MAX_BOOKS = 200_000;
    private static final int MAX_CUSTOMERS = 10_000;

    private volatile CatalogSnapshot snapshot;
    private final List<Customer> customers;
    private final Map<Long, Customer> customerById;

    public CatalogStore(
            @Value("${booknest.seed.books:10000}") int seedBooks,
            @Value("${booknest.seed.customers:100}") int seedCustomers) {
        if (seedBooks < 0 || seedBooks > MAX_BOOKS) {
            throw new IllegalArgumentException("booknest.seed.books must be 0.." + MAX_BOOKS);
        }
        if (seedCustomers < 0 || seedCustomers > MAX_CUSTOMERS) {
            throw new IllegalArgumentException("booknest.seed.customers must be 0.." + MAX_CUSTOMERS);
        }
        this.snapshot = new CatalogSnapshot(1, SyntheticData.books(seedBooks));
        this.customers = List.copyOf(SyntheticData.customers(seedCustomers));
        Map<Long, Customer> map = new HashMap<>();
        for (Customer customer : customers) {
            map.put(customer.id(), customer);
        }
        this.customerById = Map.copyOf(map);
    }

    /** The current immutable snapshot. */
    public CatalogSnapshot snapshot() {
        return snapshot;
    }

    public Optional<Customer> customer(long id) {
        return Optional.ofNullable(customerById.get(id));
    }

    public List<Customer> customers() {
        return customers;
    }

    /**
     * Imports CSV text. Accepted rows are appended; the catalogue version increases only when at least one row
     * was accepted. Re-sending the same file is harmless because duplicate SKUs are rejected.
     *
     * @throws IllegalArgumentException for a bad header, an unterminated quote, too many rows, or a result that
     *                                  would exceed {@link #MAX_BOOKS}
     */
    public synchronized ImportReport importCsv(String csv) {
        CatalogSnapshot base = snapshot;
        CsvImporter.Outcome outcome = CsvImporter.parse(csv, base);
        if (outcome.accepted().isEmpty()) {
            return new ImportReport(0, outcome.rejected(), outcome.errors(), base.size());
        }
        if (base.size() + outcome.accepted().size() > MAX_BOOKS) {
            throw new IllegalArgumentException("catalogue limit of " + MAX_BOOKS + " books would be exceeded");
        }
        List<Book> all = new ArrayList<>(base.size() + outcome.accepted().size());
        all.addAll(base.books());
        all.addAll(outcome.accepted());
        CatalogSnapshot next = new CatalogSnapshot(base.version() + 1, all);
        snapshot = next;
        return new ImportReport(outcome.accepted().size(), outcome.rejected(), outcome.errors(), next.size());
    }
}
