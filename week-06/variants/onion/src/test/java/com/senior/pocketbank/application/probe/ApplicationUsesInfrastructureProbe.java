package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.infrastructure.persistence.jdbc.JdbcAccountRepository;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the application ring that depends on a concrete JDBC adapter
 * of the infrastructure ring. It violates {@code ArchitectureRules.onionRings()}: an adapter may not be accessed by any
 * other layer (the application must talk to the repository INTERFACE of the domain ring instead).
 */
public final class ApplicationUsesInfrastructureProbe {

    private JdbcAccountRepository repository;

    /** Returns the field so that the dependency is a real one in the class file. */
    public JdbcAccountRepository repository() {
        return repository;
    }
}
