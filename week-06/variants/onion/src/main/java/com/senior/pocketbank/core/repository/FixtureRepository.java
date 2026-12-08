package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: the lab's way to return to the demo state. Only the lab application service calls it. The seam is
 * here (and not a concrete class of an adapter) so the application ring can reset whichever adapter is active.
 */
public interface FixtureRepository {

    /**
     * Restores the demo accounts to their opening balances and deletes all transfers, ledger lines and stored idempotency
     * keys; the transfer sequence restarts at 1. Call it inside a unit of work.
     *
     * @return the number of demo accounts
     */
    int reset();
}
