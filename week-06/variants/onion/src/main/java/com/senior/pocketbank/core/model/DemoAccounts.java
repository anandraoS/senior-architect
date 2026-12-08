package com.senior.pocketbank.core.model;

import java.util.List;

/**
 * Domain model (centre ring): the fixed demo accounts of the lab (fictional holders, invented money). Both persistence
 * adapters seed and reset to exactly this fixture, so the business story "Asha pays Bala INR 100.00" works on either.
 */
public final class DemoAccounts {

    /** Opening balance of every demo account: INR 1,000.00. */
    public static final long OPENING_MINOR = 100_000L;

    private DemoAccounts() {
    }

    /**
     * The demo accounts ordered by id.
     *
     * @return {@code ACC-A} (Asha Rao) and {@code ACC-B} (Bala Iyer), each with 100000 minor units
     */
    public static List<Account> fixture() {
        return List.of(
                new Account("ACC-A", "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account("ACC-B", "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
