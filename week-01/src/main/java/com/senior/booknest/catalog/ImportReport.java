package com.senior.booknest.catalog;

import java.util.List;

/**
 * Result of a catalogue import.
 *
 * @param accepted   rows added to the catalogue
 * @param rejected   rows refused (validation failure or duplicate SKU)
 * @param errors     at most the first ten rejection messages
 * @param totalBooks catalogue size after the import
 */
public record ImportReport(int accepted, int rejected, List<String> errors, int totalBooks) {
}
