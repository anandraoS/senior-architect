package com.senior.booknest.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SyntheticDataTest {

    @Test
    void generationIsDeterministic() {
        assertEquals(SyntheticData.books(500), SyntheticData.books(500));
        assertEquals(SyntheticData.customers(100), SyntheticData.customers(100));
    }

    @Test
    void producesTheSpecifiedFixtureSizes() {
        assertEquals(10_000, SyntheticData.books(10_000).size());
        assertEquals(100, SyntheticData.customers(100).size());
        assertTrue(SyntheticData.books(0).isEmpty());
        assertTrue(SyntheticData.customers(0).isEmpty());
    }

    @Test
    void idsAreDenseFromOneAndSkusAreFormatted() {
        List<Book> books = SyntheticData.books(10_000);
        for (int i = 0; i < books.size(); i++) {
            assertEquals(i + 1L, books.get(i).id());
            assertEquals(String.format("BN-%06d", i + 1), books.get(i).sku());
        }
        assertEquals("BN-000001", books.get(0).sku());
        assertEquals("BN-010000", books.get(9_999).sku());
        List<Customer> customers = SyntheticData.customers(100);
        for (int i = 0; i < customers.size(); i++) {
            assertEquals(i + 1L, customers.get(i).id());
        }
    }

    @Test
    void numericFieldsStayInTheirDocumentedRanges() {
        for (Book book : SyntheticData.books(10_000)) {
            assertTrue(book.year() >= 1950 && book.year() <= 2024, "year " + book.year());
            assertTrue(book.priceMinor() >= 799 && book.priceMinor() <= 4998, "price " + book.priceMinor());
            assertTrue(book.ratingTenths() >= 20 && book.ratingTenths() <= 50, "rating " + book.ratingTenths());
        }
    }

    @Test
    void everyGenreAppearsAndCustomersPreferDifferentGenres() {
        Set<Genre> bookGenres = EnumSet.noneOf(Genre.class);
        for (Book book : SyntheticData.books(1_000)) {
            bookGenres.add(book.genre());
        }
        assertEquals(EnumSet.allOf(Genre.class), bookGenres);
        Set<Genre> favourites = new HashSet<>();
        for (Customer customer : SyntheticData.customers(100)) {
            favourites.add(customer.favoriteGenre());
            assertFalse(customer.name().isBlank());
        }
        assertEquals(EnumSet.allOf(Genre.class), favourites);
    }

    @Test
    void negativeCountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SyntheticData.books(-1));
        assertThrows(IllegalArgumentException.class, () -> SyntheticData.customers(-1));
    }

    @Test
    void titlesAndAuthorsHaveSearchableText() {
        boolean someTitleHasOfThe = false;
        for (Book book : SyntheticData.books(1_000)) {
            assertFalse(book.title().isBlank());
            assertFalse(book.author().isBlank());
            assertFalse(Tokens.of(Tokens.textOf(book)).isEmpty());
            if (Tokens.of(Tokens.textOf(book)).containsAll(List.of("of", "the"))) {
                someTitleHasOfThe = true;
            }
        }
        assertTrue(someTitleHasOfThe, "at least one title must contain both 'of' and 'the'");
    }
}
