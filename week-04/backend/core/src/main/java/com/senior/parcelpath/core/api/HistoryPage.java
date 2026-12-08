package com.senior.parcelpath.core.api;

import java.util.List;

/**
 * One page of the history of a parcel (oldest event first, keyset pagination).
 *
 * @param parcelId   the tracking number
 * @param items      the events of this page in ascending sequence order
 * @param nextCursor opaque cursor of the next page, {@code null} on the last page
 * @param limit      the effective page size
 */
public record HistoryPage(String parcelId, List<EventView> items, String nextCursor, int limit) {
}
