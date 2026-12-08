package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;

/**
 * The database itself must refuse impossible states, whatever the application code does. Everything here goes straight
 * through JDBC as the application role against the real PostgreSQL (schema {@code pocketbank_test}); these tests share that
 * schema with every other test class and must not run in parallel. The shared base resets the fixture before each test
 * (the reset truncates ledger and transfers), so rows inserted here never leak into the next test.
 */
@Timeout(60)
class SchemaConstraintsTest extends AbstractPocketBankTest {

    private static final String CHECK_VIOLATION = "23514";
    private static final String FK_VIOLATION = "23503";
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String RAISE_EXCEPTION = "P0001";

    private static final String INSERT_TRANSFER_PREFIX =
            "INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at) VALUES ";

    /** Executes one statement on a fresh auto-commit connection and returns the SQLSTATE of the failure; fails when it succeeds. */
    private static SQLException expectFailure(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            return e;
        }
        return fail("expected the statement to be rejected by the database: " + sql);
    }

    private static void execute(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static long queryLong(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            assertTrue(rows.next(), "no row for: " + sql);
            return rows.getLong(1);
        }
    }

    private static String insertTransferSql(String key, String from, String to, long amount) {
        return INSERT_TRANSFER_PREFIX + "(gen_random_uuid(), '" + key + "', '" + from + "', '" + to + "', " + amount + ", now())";
    }

    /** Inserts a valid transfer ACC-A to ACC-B and returns nothing; its id is looked up by key where needed. */
    private static void insertValidTransfer(String key) throws SQLException {
        execute(insertTransferSql(key, A, B, 100));
    }

    private static String insertLedgerSql(String key, String account, String direction, long amount, long balanceAfter) {
        return "INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)"
                + " VALUES ((SELECT id FROM transfers WHERE idempotency_key = '" + key + "'), '" + account + "', '"
                + direction + "', " + amount + ", " + balanceAfter + ", now())";
    }

    private static void insertValidPair(String key) throws SQLException {
        insertValidTransfer(key);
        execute(insertLedgerSql(key, A, "DEBIT", 100, 999_900));
        execute(insertLedgerSql(key, B, "CREDIT", 100, 1_000_100));
    }

    @Test
    void negativeBalanceIsRejectedByTheCheckConstraint() throws Exception {
        // Proves: INV-NONNEG is a CHECK in the database, not only application logic.
        SQLException e = expectFailure("UPDATE accounts SET balance_minor = -1 WHERE id = 'ACC-A'");
        assertEquals(CHECK_VIOLATION, e.getSQLState(), "negative balance must violate a CHECK: " + e.getMessage());
        assertEquals(OPENING, queryLong("SELECT balance_minor FROM accounts WHERE id = 'ACC-A'"), "balance unchanged");
        SQLException opening = expectFailure("UPDATE accounts SET opening_minor = -1 WHERE id = 'ACC-A'");
        assertEquals(CHECK_VIOLATION, opening.getSQLState(), "negative opening balance must violate a CHECK");
    }

    @Test
    void zeroAndNegativeTransferAmountsAreRejected() throws Exception {
        // Proves: transfers.amount_minor > 0 is a CHECK.
        assertEquals(CHECK_VIOLATION, expectFailure(insertTransferSql("schema-zero-0001", A, B, 0)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertTransferSql("schema-neg-00001", A, B, -5)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM transfers"), "nothing was inserted");
    }

    @Test
    void transferFromAnAccountToItselfIsRejected() throws Exception {
        // Proves: check (from_account <> to_account) at table level.
        SQLException e = expectFailure(insertTransferSql("schema-same-0001", A, A, 100));
        assertEquals(CHECK_VIOLATION, e.getSQLState(), e.getMessage());
    }

    @Test
    void transferToOrFromAnUnknownAccountIsRejectedByTheForeignKey() throws Exception {
        // Proves: both account columns of transfers reference accounts(id).
        assertEquals(FK_VIOLATION, expectFailure(insertTransferSql("schema-fk-000001", A, "ACC-NOPE", 100)).getSQLState());
        assertEquals(FK_VIOLATION, expectFailure(insertTransferSql("schema-fk-000002", "ACC-NOPE", B, 100)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM transfers"), "nothing was inserted");
    }

    @Test
    void ledgerEntryForAnUnknownTransferOrAccountIsRejectedByTheForeignKey() throws Exception {
        // Proves: ledger_entries reference both transfers(id) and accounts(id).
        SQLException noTransfer = expectFailure("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor,"
                + " balance_after_minor, created_at) VALUES (gen_random_uuid(), 'ACC-A', 'DEBIT', 100, 999900, now())");
        assertEquals(FK_VIOLATION, noTransfer.getSQLState(), noTransfer.getMessage());
        insertValidTransfer("schema-fk-000003");
        SQLException noAccount = expectFailure(insertLedgerSql("schema-fk-000003", "ACC-NOPE", "DEBIT", 100, 0));
        assertEquals(FK_VIOLATION, noAccount.getSQLState(), noAccount.getMessage());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint() throws Exception {
        // Proves: INV-ONCE has a database backstop: transfers.idempotency_key is UNIQUE.
        insertValidTransfer("schema-dup-00001");
        SQLException e = expectFailure(insertTransferSql("schema-dup-00001", B, A, 200));
        assertEquals(UNIQUE_VIOLATION, e.getSQLState(), e.getMessage());
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "only the first insert exists");
    }

    @Test
    void secondEntryOfTheSameDirectionForOneTransferIsRejected() throws Exception {
        // Proves: unique (transfer_id, direction): one DEBIT and one CREDIT per transfer at most (INV-PAIRED backstop).
        insertValidTransfer("schema-dir-00001");
        execute(insertLedgerSql("schema-dir-00001", A, "DEBIT", 100, 999_900));
        SQLException twice = expectFailure(insertLedgerSql("schema-dir-00001", A, "DEBIT", 100, 999_800));
        assertEquals(UNIQUE_VIOLATION, twice.getSQLState(), twice.getMessage());
        execute(insertLedgerSql("schema-dir-00001", B, "CREDIT", 100, 1_000_100));
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "one DEBIT and one CREDIT");
    }

    @Test
    void ledgerDirectionAmountAndBalanceAfterAreChecked() throws Exception {
        // Proves: CHECKs on ledger_entries: direction in (DEBIT, CREDIT), amount > 0, balance_after >= 0.
        insertValidTransfer("schema-chk-00001");
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "SIDEWAYS", 100, 1)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "DEBIT", 0, 1)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "DEBIT", 100, -1)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM ledger_entries"), "nothing was inserted");
    }

    @Test
    void accountIdPatternRejectsBadCharactersAndLengthButAcceptsAValidId() throws Exception {
        // Proves: accounts.id ~ '^[A-Za-z0-9-]{1,32}$' is a CHECK.
        String insert = "INSERT INTO accounts (id, holder, balance_minor, opening_minor, updated_at) VALUES ('%s', 'Test', 0, 0, now())";
        for (String bad : new String[] {"ACC_X", "ACC X", "ACC.X", "", "A".repeat(33)}) {
            SQLException e = expectFailure(String.format(insert, bad));
            assertEquals(CHECK_VIOLATION, e.getSQLState(), "id '" + bad + "' must be rejected: " + e.getMessage());
        }
        execute(String.format(insert, "ACC-Z9"));
        execute(String.format(insert, "A".repeat(32)));
        assertEquals(2L, queryLong("SELECT count(*) FROM accounts WHERE id IN ('ACC-Z9', '" + "A".repeat(32) + "')"));
        execute("DELETE FROM accounts WHERE id IN ('ACC-Z9', '" + "A".repeat(32) + "')");
    }

    @Test
    void accountCurrencyMustBeInr() throws Exception {
        // Proves: the single-currency rule is a CHECK (currency = 'INR').
        SQLException e = expectFailure("INSERT INTO accounts (id, holder, currency, balance_minor, opening_minor, updated_at)"
                + " VALUES ('ACC-USD', 'Test', 'USD', 0, 0, now())");
        assertEquals(CHECK_VIOLATION, e.getSQLState(), e.getMessage());
    }

    @Test
    void ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger() throws Exception {
        // Proves: INV-IMMUTABLE for ledger_entries: the trigger raises SQLSTATE P0001 and the row stays as it was.
        insertValidPair("schema-trg-00001");
        SQLException update = expectFailure("UPDATE ledger_entries SET amount_minor = amount_minor + 1");
        assertEquals(RAISE_EXCEPTION, update.getSQLState(), update.getMessage());
        assertTrue(update.getMessage().contains("append-only"), "the message names the rule: " + update.getMessage());
        SQLException delete = expectFailure("DELETE FROM ledger_entries");
        assertEquals(RAISE_EXCEPTION, delete.getSQLState(), delete.getMessage());
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "both entries survived");
        assertEquals(200L, queryLong("SELECT sum(amount_minor) FROM ledger_entries"), "amounts are unchanged");
    }

    @Test
    void transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger() throws Exception {
        // Proves: INV-IMMUTABLE for transfers: the same trigger guards the transfers table.
        insertValidTransfer("schema-trg-00002");
        SQLException update = expectFailure("UPDATE transfers SET amount_minor = 999");
        assertEquals(RAISE_EXCEPTION, update.getSQLState(), update.getMessage());
        SQLException delete = expectFailure("DELETE FROM transfers");
        assertEquals(RAISE_EXCEPTION, delete.getSQLState(), delete.getMessage());
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "the transfer survived");
        assertEquals(100L, queryLong("SELECT amount_minor FROM transfers"), "the amount is unchanged");
    }

    @Test
    void truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction() throws Exception {
        // Proves: the honest limit (defect 11): the row trigger does not fire for TRUNCATE; shown inside a rolled-back transaction.
        insertValidPair("schema-trc-00001");
        try (Connection connection = DbTestSupport.connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("TRUNCATE ledger_entries, transfers");
                try (ResultSet rows = statement.executeQuery("SELECT count(*) FROM ledger_entries")) {
                    assertTrue(rows.next());
                    assertEquals(0L, rows.getLong(1), "TRUNCATE is not blocked by the append-only trigger");
                }
            } finally {
                connection.rollback();
            }
        }
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "the rollback restored the ledger entries");
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "the rollback restored the transfer");
    }

    @Test
    void theApplicationRoleIsNotASuperuser() throws Exception {
        // Proves: least privilege: pocketbank_app can neither bypass constraints nor read other databases' roles as a superuser.
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT current_user, rolsuper, rolcreaterole, rolcreatedb FROM pg_roles WHERE rolname = current_user")) {
            assertTrue(rows.next(), "the current role is listed in pg_roles");
            assertEquals(DbTestSupport.USERNAME, rows.getString(1), "the tests log in as the application role");
            assertFalse(rows.getBoolean(2), "the application role must not be a superuser");
            assertFalse(rows.getBoolean(3), "the application role must not create roles");
            assertFalse(rows.getBoolean(4), "the application role must not create databases");
        }
    }

    @Test
    void labJointHasNoPerRowCheckSoTheWriteSkewProbeCanGoNegative() throws Exception {
        // Proves: lab_joint deliberately lacks the CHECK (the write-skew demonstration needs it); the rows are cleaned here.
        try {
            execute("INSERT INTO lab_joint (id, balance_minor) VALUES ('SCHEMA-NEG', -50)");
            assertEquals(-50L, queryLong("SELECT balance_minor FROM lab_joint WHERE id = 'SCHEMA-NEG'"));
        } finally {
            execute("DELETE FROM lab_joint WHERE id = 'SCHEMA-NEG'");
        }
        assertEquals(0L, queryLong("SELECT count(*) FROM lab_joint WHERE id = 'SCHEMA-NEG'"));
    }

    @Test
    void theFixtureRowsExistWithTheOpeningBalanceAndAVersion() throws Exception {
        // Proves: the reset fixture matches the schema defaults: two accounts, balance equals opening, version column present.
        assertEquals(2L, queryLong("SELECT count(*) FROM accounts"));
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT id, holder, currency, balance_minor, opening_minor, version"
                        + " FROM accounts ORDER BY id")) {
            assertTrue(rows.next());
            assertEquals(A, rows.getString("id"));
            assertNotNull(rows.getString("holder"));
            assertEquals("INR", rows.getString("currency"));
            assertEquals(OPENING, rows.getLong("balance_minor"));
            assertEquals(OPENING, rows.getLong("opening_minor"));
            assertTrue(rows.getLong("version") >= 0);
        }
    }
}
