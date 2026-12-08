package com.senior.pocketbank.usecase;

/**
 * Use-case ring, gateway port used by the LAB only (no use case calls it): restores the opening state. It sits in this ring
 * because both persistence adapters implement it and the outermost ring may not be a dependency of an adapter.
 */
public interface FixtureGateway {

    /**
     * Restores the fixture accounts, deletes all transfers, ledger lines and stored idempotency keys, and restarts the
     * transfer id sequence at 1. Meant to run inside a {@link TransactionBoundary}.
     */
    void reset();
}
