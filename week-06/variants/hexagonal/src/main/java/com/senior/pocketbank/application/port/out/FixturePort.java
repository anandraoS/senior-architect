package com.senior.pocketbank.application.port.out;

/**
 * Output port (driven side): restoring the starting position (lab reset). It is a port of its own because a reset touches
 * accounts, transfers, ledger and the id sequence at once and must not be spread over the other ports.
 */
public interface FixturePort {

    /**
     * Restores ACC-A and ACC-B to their opening balances, deletes every transfer, ledger line and stored idempotency
     * key, and restarts the transfer id sequence at 1. Must be called inside the unit of work.
     */
    void resetToFixture();
}
