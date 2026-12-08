package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The reconciliation is the auditor's view: it must notice damage that the database constraints do not forbid. The damage is
 * created by direct JDBC as the application role (UPDATE of balances is allowed, UPDATE/DELETE of the ledger is not).
 * Shares the schema {@code pocketbank_test}; the shared base resets the fixture (and so the damage) before each test.
 */
@Timeout(60)
class ReconciliationTest extends AbstractPocketBankTest {

    private static void execute(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Test
    void aHealthyFixtureReconcilesWithNoLedgerEntries() {
        // Proves: the reference state: ok, totalOk, total 2000000, no ledger entry, no unpaired transfer.
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), body);
        assertTrue(JsonText.boolField(top, "totalOk"), body);
        assertEquals(2 * OPENING, JsonText.longField(top, "totalBalanceMinor"), "INV-TOTAL sum of balances");
        assertEquals(2 * OPENING, JsonText.longField(top, "totalOpeningMinor"), "INV-TOTAL sum of opening balances");
        assertEquals(0L, JsonText.longField(top, "ledgerEntries"), body);
        assertEquals(0L, JsonText.longField(top, "unpairedTransfers"), body);
    }

    @Test
    void afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent() {
        // Proves: INV-LEDGER arithmetic: opening + credits - debits = balance, three transfers, six ledger entries.
        for (int i = 0; i < 3; i++) {
            assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        }
        assertEquals(201, transfer(newKey(), B, A, 20_000L).status());
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), body);
        assertEquals(8L, JsonText.longField(top, "ledgerEntries"), "four transfers are eight ledger entries");
        String accountA = accountRecon(body, A);
        assertEquals(OPENING, JsonText.longField(accountA, "openingMinor"), accountA);
        assertEquals(20_000L, JsonText.longField(accountA, "creditsMinor"), accountA);
        assertEquals(150_000L, JsonText.longField(accountA, "debitsMinor"), accountA);
        assertEquals(870_000L, JsonText.longField(accountA, "expectedMinor"), accountA);
        assertEquals(870_000L, JsonText.longField(accountA, "balanceMinor"), accountA);
        assertTrue(JsonText.boolField(accountA, "ok"), accountA);
    }

    @Test
    void aCorruptedBalanceIsReportedForThatAccountAndForTheTotal() throws Exception {
        // Proves: direct tampering with a balance is noticed: that account ok=false, totalOk=false, the other account stays ok.
        execute("UPDATE accounts SET balance_minor = balance_minor + 7 WHERE id = 'ACC-A'");
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertFalse(JsonText.boolField(top, "ok"), "overall ok must be false: " + body);
        assertFalse(JsonText.boolField(top, "totalOk"), "INV-TOTAL must be reported broken: " + body);
        assertEquals(2 * OPENING + 7, JsonText.longField(top, "totalBalanceMinor"), body);
        String corrupted = accountRecon(body, A);
        assertFalse(JsonText.boolField(corrupted, "ok"), corrupted);
        assertEquals(OPENING + 7, JsonText.longField(corrupted, "balanceMinor"), corrupted);
        assertEquals(OPENING, JsonText.longField(corrupted, "expectedMinor"), "the ledger-derived balance is the truth: " + corrupted);
        assertTrue(JsonText.boolField(accountRecon(body, B), "ok"), "the untouched account stays ok");
    }

    @Test
    void moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts() throws Exception {
        // Proves: the total alone is not enough: a silent move keeps INV-TOTAL but INV-LEDGER fails for both accounts.
        try (Connection connection = DbTestSupport.connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("UPDATE accounts SET balance_minor = balance_minor - 100 WHERE id = 'ACC-A'");
                statement.execute("UPDATE accounts SET balance_minor = balance_minor + 100 WHERE id = 'ACC-B'");
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "totalOk"), "the sum is unchanged: " + body);
        assertFalse(JsonText.boolField(top, "ok"), "but the ledger disagrees: " + body);
        assertFalse(JsonText.boolField(accountRecon(body, A), "ok"), body);
        assertFalse(JsonText.boolField(accountRecon(body, B), "ok"), body);
    }

    @Test
    void ledgerRowsCannotBeDeletedToHideACorruption() throws Exception {
        // Proves: INV-IMMUTABLE protects the evidence: the DELETE is rejected (P0001) and the reconciliation still sees the entries.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        SQLException e = assertThrows(SQLException.class, () -> execute("DELETE FROM ledger_entries"));
        assertEquals("P0001", e.getSQLState(), "the append-only trigger rejects the delete: " + e.getMessage());
        assertEquals(2L, JsonText.longField(JsonText.withoutArray(reconciliation().body(), "accounts"), "ledgerEntries"),
                "both ledger entries survived");
        assertReconciled("after a rejected ledger delete", 2 * OPENING);
    }

    @Test
    void aTransferWithOnlyADebitEntryIsReportedAsUnpaired() throws Exception {
        // Proves: INV-PAIRED: a transfer written by hand with one DEBIT and no CREDIT shows as unpairedTransfers = 1.
        execute("INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at)"
                + " VALUES (gen_random_uuid(), 'recon-direct-0001', 'ACC-A', 'ACC-B', 100, now())");
        execute("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)"
                + " VALUES ((SELECT id FROM transfers WHERE idempotency_key = 'recon-direct-0001'), 'ACC-A', 'DEBIT', 100,"
                + " 999900, now())");
        execute("UPDATE accounts SET balance_minor = 999900 WHERE id = 'ACC-A'");
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertEquals(1L, JsonText.longField(top, "unpairedTransfers"), "one transfer lacks its CREDIT: " + body);
        assertEquals(1L, JsonText.longField(top, "ledgerEntries"), body);
        assertFalse(JsonText.boolField(top, "ok"), "an unpaired transfer must fail the reconciliation: " + body);
        assertFalse(JsonText.boolField(top, "totalOk"), "the missing credit also breaks INV-TOTAL: " + body);
        assertTrue(JsonText.boolField(accountRecon(body, A), "ok"), "ACC-A itself is consistent with its own ledger");
    }

    @Test
    void reconciliationContainsEveryDocumentedFieldAtTopLevelAndPerAccount() {
        // Proves: the shape of the audit response (brief section 4).
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        Response response = reconciliation();
        for (String field : List.of("ok", "totalBalanceMinor", "totalOpeningMinor", "totalOk", "ledgerEntries",
                "unpairedTransfers", "accounts")) {
            assertTrue(response.bodyContains("\"" + field + "\":"), "top-level field " + field + " in " + response.body());
        }
        List<String> accounts = JsonText.arrayObjects(response.body(), "accounts");
        assertEquals(2, accounts.size(), response.body());
        for (String account : accounts) {
            for (String field : List.of("id", "balanceMinor", "openingMinor", "creditsMinor", "debitsMinor", "expectedMinor", "ok")) {
                assertTrue(account.contains("\"" + field + "\":"), "account field " + field + " in " + account);
            }
        }
    }

    @Test
    void reconciliationIsReadOnlyAndRepeatable() {
        // Proves: auditing changes nothing: two calls return the same body.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        String first = reconciliation().body();
        String second = reconciliation().body();
        assertEquals(first, second, "a read-only audit is repeatable");
    }
}
