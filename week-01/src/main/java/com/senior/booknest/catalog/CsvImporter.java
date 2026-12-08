package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parses and validates catalogue CSV text. A pure function of its inputs: it never mutates the catalogue;
 * {@link CatalogStore} applies the accepted books.
 *
 * <p>Expected header (exact): {@code sku,title,author,genre,year,priceMinor,ratingTenths}. Fields may be
 * double-quoted; a doubled quote inside a quoted field is a literal quote. A quote in the middle of an unquoted
 * field is kept as a literal character. A leading UTF-8 byte order mark (added by some spreadsheet exports) is
 * ignored. Numeric fields are trimmed before parsing. Blank lines are skipped.
 */
public final class CsvImporter {

    /** The only accepted header line. */
    public static final String HEADER = "sku,title,author,genre,year,priceMinor,ratingTenths";
    /** Maximum number of data rows in a single import. */
    public static final int MAX_ROWS = 50_000;
    private static final int MAX_ERRORS_REPORTED = 10;
    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9-]{1,32}");

    /** Result of parsing: accepted books (ids assigned) plus rejection details. */
    public record Outcome(List<Book> accepted, int rejected, List<String> errors) {
    }

    private CsvImporter() {
    }

    /**
     * Parses CSV text against an existing catalogue.
     *
     * @param csv  full CSV text including the header
     * @param base the catalogue the rows will be appended to (used for id assignment and SKU checks)
     * @return accepted and rejected rows
     * @throws IllegalArgumentException when the header is wrong, a quote is unterminated or there are more than
     *                                  {@link #MAX_ROWS} data rows (tokenising stops as soon as the limit is passed)
     */
    public static Outcome parse(String csv, CatalogSnapshot base) {
        List<List<String>> records = records(csv, MAX_ROWS + 1);
        if (records.isEmpty() || !HEADER.equals(String.join(",", records.get(0)))) {
            throw new IllegalArgumentException("header must be exactly: " + HEADER);
        }
        List<Book> accepted = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seenInFile = new HashSet<>();
        int rejected = 0;
        long nextId = base.nextId();
        for (int row = 1; row < records.size(); row++) {
            List<String> fields = records.get(row);
            if (fields.size() == 1 && fields.get(0).isBlank()) {
                continue;
            }
            String problem = validate(fields);
            if (problem == null) {
                String sku = fields.get(0);
                if (base.containsSku(sku) || !seenInFile.add(sku)) {
                    problem = "duplicate sku " + sku;
                }
            }
            if (problem != null) {
                rejected++;
                if (errors.size() < MAX_ERRORS_REPORTED) {
                    errors.add("record " + row + ": " + problem);
                }
                continue;
            }
            accepted.add(new Book(
                    nextId++,
                    fields.get(0),
                    fields.get(1),
                    fields.get(2),
                    Genre.parse(fields.get(3)).orElseThrow(),
                    Integer.parseInt(fields.get(4).trim()),
                    Integer.parseInt(fields.get(5).trim()),
                    Integer.parseInt(fields.get(6).trim())));
        }
        return new Outcome(accepted, rejected, errors);
    }

    private static String validate(List<String> fields) {
        if (fields.size() != 7) {
            return "expected 7 fields but found " + fields.size();
        }
        if (!SKU.matcher(fields.get(0)).matches()) {
            return "sku must match [A-Za-z0-9-]{1,32}";
        }
        if (fields.get(1).isBlank() || fields.get(1).length() > 120) {
            return "title must be 1-120 characters";
        }
        if (fields.get(2).isBlank() || fields.get(2).length() > 120) {
            return "author must be 1-120 characters";
        }
        if (Genre.parse(fields.get(3)).isEmpty()) {
            return "unknown genre";
        }
        Integer year = parseInt(fields.get(4));
        if (year == null || year < 1450 || year > 2100) {
            return "year must be an integer 1450-2100";
        }
        Integer price = parseInt(fields.get(5));
        if (price == null || price < 0 || price > 1_000_000) {
            return "priceMinor must be an integer 0-1000000";
        }
        Integer rating = parseInt(fields.get(6));
        if (rating == null || rating < 10 || rating > 50) {
            return "ratingTenths must be an integer 10-50";
        }
        return null;
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Splits CSV text into records of fields, honouring double-quoted fields.
     *
     * @throws IllegalArgumentException if a quoted field is never closed
     */
    static List<List<String>> records(String csv) {
        return records(csv, Integer.MAX_VALUE);
    }

    /**
     * Same as {@link #records(String)} but aborts as soon as more than {@code maxRecords} records (the header
     * included) have been produced, so a hostile body cannot make the parser build millions of records first.
     *
     * @throws IllegalArgumentException if the record limit is exceeded or a quoted field is never closed
     */
    static List<List<String>> records(String csv, int maxRecords) {
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean anyContent = false;
        int length = csv.length();
        for (int i = 0; i < length; i++) {
            char c = csv.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < length && csv.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
                continue;
            }
            if (c == '"' && field.length() == 0) {
                inQuotes = true;
                anyContent = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
                anyContent = true;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < length && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                if (anyContent || field.length() > 0) {
                    fields.add(field.toString());
                    records.add(fields);
                    checkLimit(records, maxRecords);
                }
                fields = new ArrayList<>();
                field.setLength(0);
                anyContent = false;
            } else {
                field.append(c);
                anyContent = true;
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("unterminated quoted field");
        }
        if (anyContent || field.length() > 0) {
            fields.add(field.toString());
            records.add(fields);
            checkLimit(records, maxRecords);
        }
        return records;
    }

    private static void checkLimit(List<List<String>> records, int maxRecords) {
        if (records.size() > maxRecords) {
            throw new IllegalArgumentException("too many rows, maximum is " + MAX_ROWS);
        }
    }
}
