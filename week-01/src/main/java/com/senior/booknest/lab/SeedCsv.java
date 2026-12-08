package com.senior.booknest.lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CsvImporter;
import com.senior.booknest.catalog.Customer;
import com.senior.booknest.catalog.SyntheticData;

/**
 * Writes the deterministic fixture as CSV files so the fixture can be inspected, diffed and re-imported.
 *
 * <p>Files written into {@code --out DIR}: {@code books.csv} (the first {@code --books} books, in the exact
 * format the admin import accepts), {@code customers.csv} (id,name,favoriteGenre) and, when {@code --extra N}
 * is given, {@code extra-books.csv} with N NEW books (SKU prefix {@code NX-}) that import cleanly into the
 * default catalogue. Only these fixed file names are written, and only inside the output directory.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.booknest.lab.SeedCsv --out .run/seed --extra 100}
 */
public final class SeedCsv {

    private SeedCsv() {
    }

    public static void main(String[] args) throws IOException {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("out", "books", "customers", "extra"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: SeedCsv --out DIR [--books 0..200000] [--customers 0..10000] [--extra 0..50000]");
            System.exit(2);
            return;
        }
        String out = cli.string("out", null);
        if (out == null || out.isBlank()) {
            System.err.println("error: --out DIR is required");
            System.exit(2);
            return;
        }
        int books = cli.integer("books", 10_000, 0, 200_000);
        int customers = cli.integer("customers", 100, 0, 10_000);
        int extra = cli.integer("extra", 0, 0, CsvImporter.MAX_ROWS);
        Path dir = Path.of(out);
        Files.createDirectories(dir);

        StringBuilder booksCsv = new StringBuilder(CsvImporter.HEADER).append('\n');
        for (Book book : SyntheticData.books(books)) {
            booksCsv.append(row(book.sku(), book.title(), book.author(), book.genre().name(),
                    book.year(), book.priceMinor(), book.ratingTenths())).append('\n');
        }
        write(dir.resolve("books.csv"), booksCsv);

        StringBuilder customersCsv = new StringBuilder("id,name,favoriteGenre\n");
        for (Customer customer : SyntheticData.customers(customers)) {
            customersCsv.append(customer.id()).append(',').append(escape(customer.name())).append(',')
                    .append(customer.favoriteGenre().name()).append('\n');
        }
        write(dir.resolve("customers.csv"), customersCsv);

        if (extra > 0) {
            List<Book> template = SyntheticData.books(extra);
            StringBuilder extraCsv = new StringBuilder(CsvImporter.HEADER).append('\n');
            for (int i = 0; i < template.size(); i++) {
                Book book = template.get(i);
                extraCsv.append(row(String.format(Locale.ROOT, "NX-%05d", i + 1), "Imported " + book.title(), book.author(),
                        book.genre().name(), book.year(), book.priceMinor(), book.ratingTenths())).append('\n');
            }
            write(dir.resolve("extra-books.csv"), extraCsv);
        }
        System.out.println("books=" + books + " customers=" + customers + " extra=" + extra + " dir=" + dir);
    }

    private static String row(String sku, String title, String author, String genre, int year, int price, int rating) {
        return escape(sku) + "," + escape(title) + "," + escape(author) + "," + genre + "," + year + "," + price + ","
                + rating;
    }

    private static String escape(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    private static void write(Path path, CharSequence content) throws IOException {
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }
}
