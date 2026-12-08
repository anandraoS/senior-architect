package com.senior.pocketbank.domain;

import java.util.List;

/**
 * Domain knowledge of the fictional starting position: Asha Rao (ACC-A) and Bala Iyer (ACC-B) hold INR 1,000.00 each.
 * Both persistence adapters build their fixture from this one list, so a swap of the adapter cannot change the data.
 */
public final class Fixture {

    /** Opening balance of every fixture account: INR 1,000.00 in minor units. */
    public static final long OPENING_MINOR = 100_000L;

    private Fixture() {
    }

    /**
     * The fixture accounts, ordered by id.
     *
     * @return a new immutable list of the two accounts
     */
    public static List<Account> accounts() {
        return List.of(
                new Account("ACC-A", "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account("ACC-B", "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
