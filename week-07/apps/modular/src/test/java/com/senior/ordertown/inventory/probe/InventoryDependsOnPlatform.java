package com.senior.ordertown.inventory.probe;

import com.senior.ordertown.platform.bus.InProcessEventBus;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the inventory module that
 * holds the concrete event bus of the platform instead of the {@code EventPublisher} port of the shared kernel: the
 * module now knows the composition root.
 *
 * <p>Violates MR7 (no module depends on the platform, rule {@code ArchitectureRules.mr7ModulesDoNotDependOnThePlatform})
 * and MR3 (inventory depends only on shared, rule {@code ArchitectureRules.mr3InventoryDependsOnSharedOnly}). It would
 * also close a cycle between the slices inventory and platform (MR2), which this probe does not assert. Used only by
 * {@code ModuleBoundaryViolationProbeTest}.
 */
public final class InventoryDependsOnPlatform {

    private InProcessEventBus bus;

    /** Returns the platform bus, so that the dependency is a real field and return type in the class file. */
    public InProcessEventBus bus() {
        return bus;
    }
}
