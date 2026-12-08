package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic synthetic fixture generator. No randomness: every field is a pure function of the book index, so
 * two runs (and two machines) produce byte-identical data. All names are invented.
 *
 * <p>Field ranges: year 1950-2024, priceMinor 799-4998, ratingTenths 20-50, sku {@code BN-000001} onward,
 * ids dense from 1. One title template in four contains both "of" and "the", so multi-word queries such as
 * {@code of the} have matches.
 */
public final class SyntheticData {

    private static final String[] ADJECTIVES = {
        "Silent", "Golden", "Hidden", "Crimson", "Quiet", "Broken",
        "Endless", "Distant", "Gentle", "Burning", "Hollow", "Bright"
    };
    private static final String[] NOUNS = {
        "Garden", "River", "Lantern", "Compass", "Harbor", "Orchard", "Mirror", "Atlas",
        "Engine", "Bridge", "Forest", "Library", "Island", "Signal", "Ledger"
    };
    private static final String[] PLACES = {
        "Winter", "Lowlands", "North", "Valley", "Spring", "Midnight", "Coast"
    };
    private static final String[] FIRST_NAMES = {
        "Ada", "Boris", "Chen", "Dara", "Elio", "Farah", "Gus", "Hana", "Ivo", "Jade"
    };
    private static final String[] LAST_NAMES = {
        "Archer", "Bellamy", "Castillo", "Dunmore", "Eastwood", "Fairchild", "Granger", "Hartley", "Ibarra", "Jensen"
    };

    private SyntheticData() {
    }

    /** The first {@code count} books of the fixture. */
    public static List<Book> books(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative");
        }
        List<Book> books = new ArrayList<>(count);
        Genre[] genres = Genre.values();
        for (int i = 0; i < count; i++) {
            books.add(new Book(
                    i + 1L,
                    String.format(Locale.ROOT, "BN-%06d", i + 1),
                    title(i),
                    FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[(i / FIRST_NAMES.length) % LAST_NAMES.length],
                    genres[i % genres.length],
                    1950 + (i * 7) % 75,
                    799 + (i * 131) % 4200,
                    20 + (i * 13) % 31));
        }
        return books;
    }

    /** The first {@code count} customers of the fixture. */
    public static List<Customer> customers(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative");
        }
        List<Customer> customers = new ArrayList<>(count);
        Genre[] genres = Genre.values();
        for (int i = 0; i < count; i++) {
            customers.add(new Customer(
                    i + 1L,
                    FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[(i / FIRST_NAMES.length) % LAST_NAMES.length],
                    genres[(i * 3) % genres.length]));
        }
        return customers;
    }

    private static String title(int i) {
        String adjective = ADJECTIVES[i % ADJECTIVES.length];
        String noun = NOUNS[(i / ADJECTIVES.length) % NOUNS.length];
        String place = PLACES[(i / (ADJECTIVES.length * NOUNS.length)) % PLACES.length];
        String otherNoun = NOUNS[(i * 7 + 3) % NOUNS.length];
        return switch ((i / 7) % 4) {
            case 0 -> "The " + adjective + " " + noun;
            case 1 -> noun + " of the " + place;
            case 2 -> "A " + adjective + " " + noun + " in " + place;
            default -> adjective + " " + noun + " and the " + otherNoun;
        };
    }
}
