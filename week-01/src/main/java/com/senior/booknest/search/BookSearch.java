package com.senior.booknest.search;

import com.senior.booknest.catalog.CatalogSnapshot;

/** A search strategy over an immutable catalogue snapshot. All implementations must return identical results. */
public interface BookSearch {

    /** Short stable name used in responses and in the lab-only engine override. */
    String name();

    SearchResult search(CatalogSnapshot snapshot, SearchQuery query);
}
