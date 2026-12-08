package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The single tokenizer shared by the linear search, the inverted index and the query parser. Using one
 * implementation is what guarantees that both search engines return identical results.
 *
 * <p>A token is a maximal run of ASCII letters and digits, lower-cased. Every other character (including
 * non-ASCII letters) is a separator; the synthetic data is ASCII only.
 */
public final class Tokens {

    private Tokens() {
    }

    /** Tokens of the text in order of appearance, duplicates kept. Null or empty text gives an empty list. */
    public static List<String> of(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        int length = text.length();
        int start = -1;
        for (int i = 0; i <= length; i++) {
            boolean word = i < length && isWordChar(text.charAt(i));
            if (word) {
                if (start < 0) {
                    start = i;
                }
            } else if (start >= 0) {
                tokens.add(text.substring(start, i).toLowerCase(Locale.ROOT));
                start = -1;
            }
        }
        return tokens;
    }

    /** The searchable text of a book: its title and its author. */
    public static String textOf(Book book) {
        return book.title() + " " + book.author();
    }

    private static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }
}
