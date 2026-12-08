package com.senior.pocketbank.core.service.probe;

import com.senior.pocketbank.application.TransferApplicationService;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the domain-service ring {@code core.service} that depends on
 * the application ring, which sits OUTSIDE it. It violates {@code ArchitectureRules.onionRings()}: application services may
 * only be accessed by the adapters.
 */
public final class ServiceUsesApplicationProbe {

    private TransferApplicationService application;

    /** Returns the field so that the dependency is a real one in the class file. */
    public TransferApplicationService application() {
        return application;
    }
}
