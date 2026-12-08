package com.senior.pocketbank.repository.probe;

import com.senior.pocketbank.service.probe.CycleServiceProbe;

/**
 * PROBE, never instantiated and never a Spring bean. The other half of the package cycle with {@link CycleServiceProbe}:
 * a repository-layer class that depends UPWARD on the service package. Violates
 * {@code ArchitectureRules.layerPackagesAreFreeOfCycles}. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class CycleRepositoryProbe {

    private CycleServiceProbe serviceSide;

    /** Returns the other half of the cycle, so that the field is used. */
    public CycleServiceProbe serviceSide() {
        return serviceSide;
    }
}
