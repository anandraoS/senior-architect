package com.senior.pocketbank.core.model.probe;

import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the centre ring {@code core.model} that depends on the domain
 * service ring around it. It violates {@code ArchitectureRules.onionRings()} (the domain model may only be used by outer
 * rings, never use them) and {@code ArchitectureRules.modelIsSelfContained()}.
 */
public final class ModelUsesServiceProbe {

    private final TransferDomainService service = new TransferDomainService();

    /** Uses the service so that the dependency is a real one in the class file. */
    public long limit() {
        return service == null ? 0 : TransferDomainService.MIN_AMOUNT_MINOR;
    }
}
