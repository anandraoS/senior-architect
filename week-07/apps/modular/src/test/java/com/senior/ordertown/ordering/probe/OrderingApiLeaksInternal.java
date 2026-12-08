package com.senior.ordertown.ordering.probe;

import com.senior.ordertown.ordering.internal.InMemoryOrderStore;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A type in the ordering module OUTSIDE
 * {@code ordering.internal} (so it counts as API) whose public method exposes the internal order store: an API that
 * leaks its implementation.
 *
 * <p>Violates MR5 (the API of a module does not depend on its own internal package, rule
 * {@code ArchitectureRules.mr5OrderingApiDoesNotDependOnItsInternal}; the rule judges every ordering class outside
 * {@code ordering.internal..}, which is why a probe in the {@code ordering.probe} package is enough). It does NOT violate
 * MR1, because it lives inside the ordering module. Used only by {@code ModuleBoundaryViolationProbeTest}.
 */
public final class OrderingApiLeaksInternal {

    private InMemoryOrderStore store;

    /** Exposes the internal store through a public method, so that the leak is visible in the class file. */
    public InMemoryOrderStore leakedStore() {
        return store;
    }
}
