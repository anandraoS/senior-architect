package com.senior.pocketbank.service.probe;

import com.senior.pocketbank.repository.probe.CycleRepositoryProbe;

/**
 * PROBE, never instantiated and never a Spring bean. One half of a package cycle with {@link CycleRepositoryProbe}:
 * the service package depends on the repository package (allowed) and the probe in the repository package depends back
 * on the service package. Violates {@code ArchitectureRules.layerPackagesAreFreeOfCycles}. Used only by
 * {@code ArchitectureViolationProbeTest}.
 */
public final class CycleServiceProbe {

    private CycleRepositoryProbe repositorySide;

    /** Returns the other half of the cycle, so that the field is used. */
    public CycleRepositoryProbe repositorySide() {
        return repositorySide;
    }
}
