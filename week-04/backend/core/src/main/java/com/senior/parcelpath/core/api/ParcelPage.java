package com.senior.parcelpath.core.api;

import java.util.List;

/**
 * One page of the parcel list (ascending id, keyset pagination).
 *
 * @param items      the parcels of this page
 * @param nextCursor opaque cursor of the next page, {@code null} on the last page
 * @param limit      the effective page size
 */
public record ParcelPage(List<ParcelSummary> items, String nextCursor, int limit) {
}
