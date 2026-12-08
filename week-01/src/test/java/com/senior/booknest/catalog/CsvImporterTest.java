package com.senior.booknest.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class CsvImporterTest {

    private static final String H = CsvImporter.HEADER + "\n";

    /** 20 books, so the next id is 21 and SKUs BN-000001..BN-000020 are taken. */
    private final CatalogSnapshot base = new CatalogSnapshot(1, SyntheticData.books(20));

    @Test
    void acceptsValidRowsAndAssignsSequentialIds() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "NEW-1,Alpha Book,Ann Author,FICTION,2001,12900,45\n"
                        + "NEW-2,Beta Book,Bob Writer,science,1999,9900,10\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
        assertEquals(21L, outcome.accepted().get(0).id());
        assertEquals(22L, outcome.accepted().get(1).id());
        assertEquals(Genre.SCIENCE, outcome.accepted().get(1).genre());
    }

    @Test
    void rejectsAWrongOrMissingHeader() {
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse("sku,title\nA,B\n", base));
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse("", base));
    }

    @Test
    void honoursQuotedFieldsWithCommasAndDoubledQuotes() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "Q-1,\"Hello, World\",\"Doe, \"\"Jo\"\"\",FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals("Hello, World", outcome.accepted().get(0).title());
        assertEquals("Doe, \"Jo\"", outcome.accepted().get(0).author());
    }

    @Test
    void ignoresALeadingByteOrderMark() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                "\uFEFF" + H + "BOM-1,With Bom,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void acceptsWindowsLineEndings() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                CsvImporter.HEADER + "\r\n"
                        + "CR-1,First,Ann Author,FICTION,2000,1000,30\r\n"
                        + "CR-2,Second,Ann Author,HISTORY,2001,1100,31\r\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void skipsBlankLinesAndWhitespaceOnlyLines() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "\n" + "BL-1,First,Ann Author,FICTION,2000,1000,30\n" + "   \n\n"
                        + "BL-2,Second,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void trimsNumericFields() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "T-1,Padded,Ann Author,FICTION, 2001 , 1500 , 40 \n", base);
        assertEquals(1, outcome.accepted().size());
        Book book = outcome.accepted().get(0);
        assertEquals(2001, book.year());
        assertEquals(1500, book.priceMinor());
        assertEquals(40, book.ratingTenths());
    }

    @Test
    void rejectsInvalidRowsWithAMessageEach() {
        CsvImporter.Outcome outcome = CsvImporter.parse(H
                + "B-1,T,A,POETRY,2000,1000,30\n"
                + "B-2,T,A,FICTION,1200,1000,30\n"
                + "B-3,T,A,FICTION,2000,-5,30\n"
                + "B-4,T,A,FICTION,2000,1000,9\n"
                + "bad sku!,T,A,FICTION,2000,1000,30\n"
                + "B-6,T,A,FICTION,2000,1000\n"
                + "B-7,,A,FICTION,2000,1000,30\n"
                + "B-8,T,A,FICTION,abc,1000,30\n", base);
        assertTrue(outcome.accepted().isEmpty());
        assertEquals(8, outcome.rejected());
        List<String> errors = outcome.errors();
        assertEquals(8, errors.size());
        assertTrue(errors.get(0).startsWith("record 1:") && errors.get(0).contains("unknown genre"), errors.get(0));
        assertTrue(errors.get(1).contains("year must be an integer 1450-2100"), errors.get(1));
        assertTrue(errors.get(2).contains("priceMinor"), errors.get(2));
        assertTrue(errors.get(3).contains("ratingTenths"), errors.get(3));
        assertTrue(errors.get(4).contains("sku must match"), errors.get(4));
        assertTrue(errors.get(5).contains("expected 7 fields but found 6"), errors.get(5));
        assertTrue(errors.get(6).contains("title must be 1-120"), errors.get(6));
        assertTrue(errors.get(7).contains("year must be an integer"), errors.get(7));
    }

    @Test
    void rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile() {
        CsvImporter.Outcome outcome = CsvImporter.parse(H
                + "BN-000001,Clash,Ann Author,FICTION,2000,1000,30\n"
                + "D-1,First,Ann Author,FICTION,2000,1000,30\n"
                + "D-1,Second,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals("D-1", outcome.accepted().get(0).sku());
        assertEquals("First", outcome.accepted().get(0).title());
        assertEquals(2, outcome.rejected());
        assertTrue(outcome.errors().get(0).contains("duplicate sku BN-000001"), outcome.errors().get(0));
        assertTrue(outcome.errors().get(1).contains("duplicate sku D-1"), outcome.errors().get(1));
    }

    @Test
    void anUnterminatedQuoteIsAnError() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parse(H + "Q-1,\"never closed,FICTION,2000,1000,30\n", base));
        assertTrue(e.getMessage().contains("unterminated"), e.getMessage());
    }

    @Test
    void reportsAtMostTenErrorsButCountsAllRejections() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i < 15; i++) {
            csv.append("E-").append(i).append(",T,A,POETRY,2000,1000,30\n");
        }
        CsvImporter.Outcome outcome = CsvImporter.parse(csv.toString(), base);
        assertEquals(15, outcome.rejected());
        assertEquals(10, outcome.errors().size());
    }

    @Test
    void tokenisingStopsOnceTheRowLimitIsExceeded() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i <= CsvImporter.MAX_ROWS; i++) {
            csv.append(",\n");
        }
        String text = csv.toString();
        IllegalArgumentException direct = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.records(text, CsvImporter.MAX_ROWS + 1));
        assertTrue(direct.getMessage().contains("too many rows"), direct.getMessage());
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse(text, base));
    }

    @Test
    void exactlyTheMaximumNumberOfRowsIsTokenisedAndParsed() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i < CsvImporter.MAX_ROWS; i++) {
            csv.append(",\n");
        }
        String text = csv.toString();
        assertEquals(CsvImporter.MAX_ROWS + 1, CsvImporter.records(text, CsvImporter.MAX_ROWS + 1).size());
        CsvImporter.Outcome outcome = CsvImporter.parse(text, base);
        assertTrue(outcome.accepted().isEmpty());
        assertEquals(CsvImporter.MAX_ROWS, outcome.rejected());
    }

    @Test
    void storeBumpsTheVersionOnlyWhenSomethingIsAccepted() {
        CatalogStore store = new CatalogStore(100, 0);
        long before = store.snapshot().version();
        String csv = H + "S-1,Stored,Ann Author,FICTION,2001,12900,45\n";

        ImportReport first = store.importCsv(csv);
        assertEquals(1, first.accepted());
        assertEquals(0, first.rejected());
        assertEquals(101, first.totalBooks());
        assertEquals(before + 1, store.snapshot().version());
        assertEquals("S-1", store.snapshot().byId(101).sku());

        ImportReport second = store.importCsv(csv);
        assertEquals(0, second.accepted());
        assertEquals(1, second.rejected());
        assertEquals(before + 1, store.snapshot().version());
        assertEquals(101, store.snapshot().size());

        ImportReport headerOnly = store.importCsv(H);
        assertEquals(0, headerOnly.accepted());
        assertEquals(before + 1, store.snapshot().version());
    }

    @Test
    void storeRefusesAnImportThatWouldExceedTheCatalogueCeiling() {
        CatalogStore store = new CatalogStore(CatalogStore.MAX_BOOKS - 5, 0);
        int sizeBefore = store.snapshot().size();
        long versionBefore = store.snapshot().version();
        StringBuilder csv = new StringBuilder(H);
        for (int i = 1; i <= 10; i++) {
            csv.append("Z-").append(i).append(",Ceiling Book,Ann Author,FICTION,2000,1000,30\n");
        }
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> store.importCsv(csv.toString()));
        assertTrue(e.getMessage().contains("limit"), e.getMessage());
        assertEquals(sizeBefore, store.snapshot().size());
        assertEquals(versionBefore, store.snapshot().version());
    }
}
