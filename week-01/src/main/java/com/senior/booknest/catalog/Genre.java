package com.senior.booknest.catalog;

import java.util.Locale;
import java.util.Optional;

/** Book genres of the synthetic catalogue. */
public enum Genre {
    FICTION,
    SCIENCE,
    HISTORY,
    TECHNOLOGY,
    FANTASY,
    MYSTERY,
    BIOGRAPHY,
    COOKING;

    /** Case-insensitive parse; surrounding whitespace is ignored; unknown or null gives empty. */
    public static Optional<Genre> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String normalised = text.trim().toUpperCase(Locale.ROOT);
        for (Genre genre : values()) {
            if (genre.name().equals(normalised)) {
                return Optional.of(genre);
            }
        }
        return Optional.empty();
    }
}
