package com.senior.ordertown.billing.internal.probe;

import com.senior.ordertown.ordering.internal.InMemoryOrderStore;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the billing module that
 * holds a class from {@code ordering.internal}: the classic "reach into another module's private store" shortcut.
 *
 * <p>Violates MR1 (ordering's internal package is used from outside the ordering module, rule
 * {@code ArchitectureRules.mr1OrderingInternalIsPrivate}) and MR3 (billing depends only on shared, rule
 * {@code ArchitectureRules.mr3BillingDependsOnSharedOnly}). Used only by {@code ModuleBoundaryViolationProbeTest}.
 * It lives under {@code src/test/java}, so the production import ({@code ImportOption.DoNotIncludeTests}) never sees it.
 */
public final class BillingTouchesOrderingInternal {

    private InMemoryOrderStore orderStore;

    /** Returns the foreign internal store, so that the dependency is a real field and return type in the class file. */
    public InMemoryOrderStore orderStore() {
        return orderStore;
    }
}
