package com.senior.pocketbank.web.probe;

import com.senior.pocketbank.repository.AccountRepository;

/**
 * PROBE, never instantiated and never a Spring bean (no stereotype annotation). Violates the rule "web classes must not
 * depend on repository classes" ({@code ArchitectureRules.webMustNotDependOnRepository}): a controller that holds a
 * repository skips the service layer's rules and transaction. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class WebUsesRepositoryProbe {

    private AccountRepository accounts;

    /** Returns the repository, so that the field is used. */
    public AccountRepository accounts() {
        return accounts;
    }
}
