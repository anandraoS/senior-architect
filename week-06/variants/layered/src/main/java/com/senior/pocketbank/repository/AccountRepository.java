package com.senior.pocketbank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.Account;

/**
 * Accounts table access (architectural role: CONCRETE repository class of the data layer, no interface: the service
 * layer depends on this class directly, which is the layered style's honest cost). Plain SQL through {@link JdbcClient};
 * it joins whatever transaction the service layer opened (declarative {@code @Transactional}) and starts none itself.
 *
 * <p>Account ids are ordered with {@code COLLATE "C"} wherever the database sorts them, so the order is the byte order
 * of the ASCII ids, the same for every session: two transactions must agree on which row comes first, otherwise the
 * ascending-id lock rule would not prevent a deadlock.
 */
@Repository
public class AccountRepository {

    /** Opening and starting balance of both fixture accounts: INR 1,000.00. */
    public static final long FIXTURE_BALANCE_MINOR = 100_000L;

    private static final String SELECT_ALL = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             ORDER BY id COLLATE "C"
            """;

    private static final String SELECT_BY_ID = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id = :id
            """;

    /** Both rows in ONE ordered statement: the row locks are taken in ascending id order whatever the argument order. */
    private static final String LOCK_BOTH = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id IN (:a, :b)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    private static final String UPDATE_BALANCE = "UPDATE accounts SET balance_minor = :balance WHERE id = :id";

    private static final String SEED = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :balance)
            ON CONFLICT (id) DO NOTHING
            """;

    private static final String RESET = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :balance)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor
            """;

    private static final String COUNT = "SELECT count(*) FROM accounts";

    /** The two fixture accounts (fictional data). */
    private static final List<String[]> FIXTURE = List.of(
            new String[] {"ACC-A", "Asha Rao"},
            new String[] {"ACC-B", "Bala Iyer"});

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** All accounts ordered by id. */
    public List<Account> findAll() {
        return jdbc.sql(SELECT_ALL).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .list();
    }

    /** One account without locking it. */
    public Optional<Account> findById(String id) {
        return jdbc.sql(SELECT_BY_ID).param("id", id).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .optional();
    }

    /**
     * Locks the two accounts with {@code SELECT ... FOR UPDATE} in ASCENDING id order and returns the rows in that order.
     * Missing accounts are simply absent from the result. Must run inside the service layer's transaction, otherwise the
     * locks end with the statement.
     *
     * @param a one account id
     * @param b the other account id
     * @return the existing accounts of the two ids, ascending by id
     */
    public List<Account> lockForUpdate(String a, String b) {
        return jdbc.sql(LOCK_BOTH).param("a", a).param("b", b).query((rs, n) -> new Account(
                rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor")))
                .list();
    }

    /**
     * Writes the new balance of a locked account.
     *
     * @param id      the account
     * @param balance the new balance in minor units (the table refuses a negative value)
     */
    public void updateBalance(String id, long balance) {
        int rows = jdbc.sql(UPDATE_BALANCE).param("balance", balance).param("id", id).update();
        if (rows != 1) {
            throw new IllegalStateException("balance update touched " + rows + " rows");
        }
    }

    /** Number of accounts. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Inserts the two fixture accounts when they are missing (startup); existing rows and their balances are kept. */
    public void seedFixtureIfAbsent() {
        for (String[] account : FIXTURE) {
            jdbc.sql(SEED).param("id", account[0]).param("holder", account[1]).param("balance", FIXTURE_BALANCE_MINOR).update();
        }
    }

    /**
     * Restores both fixture accounts to their opening state (lab reset).
     *
     * @return the number of accounts after the reset
     */
    public int resetFixture() {
        for (String[] account : FIXTURE) {
            jdbc.sql(RESET).param("id", account[0]).param("holder", account[1]).param("balance", FIXTURE_BALANCE_MINOR).update();
        }
        return (int) count();
    }
}
