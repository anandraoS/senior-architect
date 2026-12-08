package com.senior.pocketbank.entity;

import java.util.List;

/**
 * Entity ring: the opening state of the lab bank, two fictional accounts with INR 1,000.00 each. Both persistence adapters
 * build their starting state from here, so memory and jdbc can never disagree about the fixture.
 */
public final class Fixture {

    /** Id of the first fixture account. */
    public static final String ACCOUNT_A = "ACC-A";

    /** Id of the second fixture account. */
    public static final String ACCOUNT_B = "ACC-B";

    /** Opening balance of each account in minor units. */
    public static final long OPENING_MINOR = 100_000L;

    private Fixture() {
    }

    /**
     * The fixture accounts, ascending by id.
     *
     * @return a fresh immutable list
     */
    public static List<Account> accounts() {
        return List.of(
                new Account(ACCOUNT_A, "Asha Rao", OPENING_MINOR, OPENING_MINOR),
                new Account(ACCOUNT_B, "Bala Iyer", OPENING_MINOR, OPENING_MINOR));
    }
}
