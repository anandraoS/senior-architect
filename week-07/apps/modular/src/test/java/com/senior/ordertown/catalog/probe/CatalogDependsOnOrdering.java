package com.senior.ordertown.catalog.probe;

import com.senior.ordertown.ordering.OrderingApi;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the catalog module that
 * calls the PUBLIC API of the ordering module. The real production edge ordering to catalog already exists, so this
 * class closes a cycle between the slices catalog and ordering.
 *
 * <p>Violates MR2 (cycle between top-level slices, rule {@code ArchitectureRules.mr2TopLevelSlicesAreFreeOfCycles}) and
 * MR3 (catalog depends only on shared, rule {@code ArchitectureRules.mr3CatalogDependsOnSharedOnly}). It does NOT violate
 * MR1, because it uses only the API root package: that is why MR3 and MR2 exist beside MR1.
 *
 * <p>A slice rule judges the slices that were IMPORTED, so the probe test must import the production classes (the
 * ordering side of the cycle) AND this class (known defect 7, Week 06 item 17). Used only by
 * {@code ModuleBoundaryViolationProbeTest}.
 */
public final class CatalogDependsOnOrdering {

    private OrderingApi ordering;

    /** Uses the ordering API, so that the dependency is a real field type and a real call in the class file. */
    public int orderCount() {
        return ordering.list().size();
    }
}
