package com.senior.pocketbank.engine.jdbc;

/**
 * Every SQL statement of the JDBC adapters in one place (named parameters, no string concatenation of client values).
 * The only fragment ever assembled at run time is a table name chosen from a fixed whitelist in {@code LabController}.
 *
 * <p>Account ids are ordered with {@code COLLATE "C"} wherever the database sorts them, so the order matches Java's
 * {@code String.compareTo} for the ASCII ids that are allowed: two transactions that sort in different places (SQL versus Java)
 * must still agree on which account comes first, otherwise the ordered-lock rule would not prevent a deadlock.
 */
public final class JdbcSql {

    private JdbcSql() {
    }

    // ---- idempotency ----------------------------------------------------------------------------------------------

    public static final String FIND_TRANSFER_BY_KEY = """
            SELECT id, from_account, to_account, amount_minor
              FROM transfers
             WHERE idempotency_key = :key
            """;

    /** The two ledger lines of a stored transfer: the balances after it, which a replay reports. */
    public static final String LEDGER_BALANCES_OF_TRANSFER = """
            SELECT direction, balance_after_minor
              FROM ledger_entries
             WHERE transfer_id = :transferId
            """;

    // ---- reads inside a transfer -------------------------------------------------------------------------------------

    public static final String ACCOUNT_IDS_EXISTING = "SELECT id FROM accounts WHERE id IN (:a, :b)";

    public static final String ACCOUNT_EXISTS = "SELECT count(*) FROM accounts WHERE id = :id";

    /** PESSIMISTIC, lock order ID: both rows in one ordered statement; the rows are locked in the order returned. */
    public static final String LOCK_BOTH_ORDERED = """
            SELECT id, balance_minor
              FROM accounts
             WHERE id IN (:a, :b)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    /** PESSIMISTIC, lock order REQUEST: one row per statement. */
    public static final String LOCK_ONE = "SELECT balance_minor FROM accounts WHERE id = :id FOR UPDATE";

    /** OPTIMISTIC: no locks, the version is remembered for the later write. */
    public static final String READ_WITH_VERSION = "SELECT id, balance_minor, version FROM accounts WHERE id IN (:a, :b)";

    /** UNSAFE_READ_MODIFY_WRITE: a plain read with no lock. */
    public static final String READ_BALANCES = "SELECT id, balance_minor FROM accounts WHERE id IN (:a, :b)";

    // ---- money movement --------------------------------------------------------------------------------------------

    /** CONDITIONAL_UPDATE debit: the funds check and the debit are ONE statement under the row lock. 0 rows = not enough money. */
    public static final String DEBIT_GUARDED = """
            UPDATE accounts
               SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now
             WHERE id = :id AND balance_minor >= :amount
            RETURNING balance_minor
            """;

    /** Signed relative update (credit with +amount; the debit of PESSIMISTIC with -amount, funds already checked under lock). */
    public static final String ADJUST = """
            UPDATE accounts
               SET balance_minor = balance_minor + :delta, version = version + 1, updated_at = :now
             WHERE id = :id
            RETURNING balance_minor
            """;

    /** OPTIMISTIC write: succeeds only when nobody changed the row since it was read. 0 rows = version conflict. */
    public static final String WRITE_IF_VERSION = """
            UPDATE accounts
               SET balance_minor = :newBalance, version = version + 1, updated_at = :now
             WHERE id = :id AND version = :version
            """;

    /** UNSAFE_READ_MODIFY_WRITE write: an ABSOLUTE value computed from an earlier read (the lost-update flaw). */
    public static final String WRITE_ABSOLUTE = """
            UPDATE accounts
               SET balance_minor = :newBalance, version = version + 1, updated_at = :now
             WHERE id = :id
            """;

    // ---- records of the transfer -----------------------------------------------------------------------------------

    public static final String INSERT_TRANSFER = """
            INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at)
            VALUES (:id, :key, :from, :to, :amount, :now)
            """;

    public static final String INSERT_LEDGER = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter, :now)
            """;

    // ---- audit reads -------------------------------------------------------------------------------------------------

    public static final String ACCOUNTS_ALL = """
            SELECT id, holder, currency, balance_minor, opening_minor, version
              FROM accounts
             ORDER BY id
            """;

    public static final String ACCOUNT_BY_ID = """
            SELECT id, holder, currency, balance_minor, opening_minor, version
              FROM accounts
             WHERE id = :id
            """;

    public static final String LEDGER_OF_ACCOUNT = """
            SELECT id, transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id DESC
             LIMIT :limit
            """;

    /** One row per account with its credits and debits; sums are cast so the driver returns bigint. */
    public static final String RECON_ACCOUNTS = """
            SELECT a.id, a.balance_minor, a.opening_minor,
                   CAST(COALESCE(SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount_minor END), 0) AS bigint) AS credits,
                   CAST(COALESCE(SUM(CASE WHEN l.direction = 'DEBIT' THEN l.amount_minor END), 0) AS bigint) AS debits
              FROM accounts a
              LEFT JOIN ledger_entries l ON l.account_id = a.id
             GROUP BY a.id, a.balance_minor, a.opening_minor
             ORDER BY a.id
            """;

    public static final String RECON_LEDGER_COUNT = "SELECT count(*) FROM ledger_entries";

    /** INV-PAIRED: a transfer is unpaired unless it has exactly one DEBIT and one CREDIT entry, each with the transfer's amount. */
    public static final String RECON_UNPAIRED = """
            SELECT count(*)
              FROM transfers t
             WHERE (SELECT count(*) FROM ledger_entries l
                     WHERE l.transfer_id = t.id AND l.direction = 'DEBIT' AND l.amount_minor = t.amount_minor) <> 1
                OR (SELECT count(*) FROM ledger_entries l
                     WHERE l.transfer_id = t.id AND l.direction = 'CREDIT' AND l.amount_minor = t.amount_minor) <> 1
                OR (SELECT count(*) FROM ledger_entries l WHERE l.transfer_id = t.id) <> 2
            """;

    // ---- fixture -----------------------------------------------------------------------------------------------------

    public static final String CURRENT_SCHEMA = "SELECT current_schema()";

    public static final String ACCOUNTS_EMPTY = "SELECT NOT EXISTS (SELECT 1 FROM accounts)";

    /** Not blocked by the append-only row triggers; allowed for the owner role only. Lists both tables: they reference each other. */
    public static final String TRUNCATE_LEDGER_AND_TRANSFERS = "TRUNCATE TABLE ledger_entries, transfers";

    public static final String UPSERT_ACCOUNT = """
            INSERT INTO accounts (id, holder, currency, balance_minor, opening_minor, version, updated_at)
            VALUES (:id, :holder, 'INR', :balance, :balance, 0, :now)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor, version = 0, updated_at = EXCLUDED.updated_at
            """;

    public static final String DELETE_ACCOUNTS_NOT_IN = "DELETE FROM accounts WHERE id NOT IN (:keep)";
}
