package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The lab endpoints, which exist only with {@code pocketbank.lab.enabled=true} (the shared default context): the
 * persistence description, validation of the lab transfer options and the query-plan statement endpoint with its tables
 * dropped and re-seeded through JDBC from the classpath resource {@code db/lab/plan-lab.sql}. Each statement test sets up
 * the state it needs, so the order of the tests does not matter. Shares the schema {@code pocketbank_test}; no parallel
 * execution.
 */
@Timeout(120)
class LabEndpointsTest extends AbstractPocketBankTest {

    private static void dropPlanTables() throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS plan_entries_noidx");
            statement.execute("DROP TABLE IF EXISTS plan_entries_idx");
        }
    }

    /** Runs every statement of the classpath script (comment lines removed, split on ';') as the application role. */
    private static void seedPlanLab() throws SQLException, IOException {
        String script;
        try (InputStream in = LabEndpointsTest.class.getResourceAsStream("/db/lab/plan-lab.sql")) {
            assertNotNull(in, "db/lab/plan-lab.sql must be on the classpath");
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            if (!part.isBlank()) {
                statements.add(part.trim());
            }
        }
        assertTrue(statements.size() >= 4, "the plan-lab script has tables, an index and ANALYZE: " + statements.size());
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    @Test
    void persistenceEndpointDescribesTheJdbcAdapter() {
        // Proves: GET /lab/persistence shape for jdbc: name, all four strategies, no non-transactional mode.
        Response response = http.get("/lab/persistence");
        assertEquals(200, response.status(), response.body());
        assertEquals("jdbc", JsonText.stringField(response.body(), "persistence"), response.body());
        assertTrue(response.bodyContains("\"supportedStrategies\":["), response.body());
        for (String strategy : List.of("CONDITIONAL_UPDATE", "PESSIMISTIC", "OPTIMISTIC", "UNSAFE_READ_MODIFY_WRITE")) {
            assertTrue(response.bodyContains("\"" + strategy + "\""), strategy + " in " + response.body());
        }
        assertTrue(response.bodyContains("\"supportsNonTransactional\":false"), response.body());
    }

    @Test
    void labTransferRejectsUnknownStrategyIsolationLockOrderAndFailAt() {
        // Proves: every enum-valued option is validated: unknown values are 400 invalid_request and nothing is written.
        for (String options : List.of(
                "\"strategy\":\"BOGUS\"",
                "\"strategy\":\"conditional_update\"",
                "\"isolation\":\"READ_UNCOMMITTED\"",
                "\"isolation\":\"BOGUS\"",
                "\"lockOrder\":\"BOGUS\"",
                "\"failAt\":\"BOGUS\"")) {
            Response response = labTransfer(newKey(), A, B, STANDARD, options);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after lab transfers with invalid option values");
    }

    @Test
    void labTransferRejectsGapMsOutsideZeroToTwoThousandOrNotANumber() {
        // Proves: gapMs is range checked (0..2000) so the lab cannot be used to hold locks for long; 1 is accepted.
        for (String options : List.of("\"gapMs\":-1", "\"gapMs\":2001", "\"gapMs\":\"abc\"", "\"gapMs\":999999")) {
            Response response = labTransfer(newKey(), A, B, STANDARD, options);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after lab transfers with invalid gapMs");
        Response accepted = labTransfer(newKey(), A, B, STANDARD, labOptions(null, null, null, 1, null));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void labTransferEchoesTheEffectiveOptions() {
        // Proves: the response carries strategy, isolation and lockOrder, defaults included.
        Response defaults = labTransfer(newKey(), A, B, STANDARD, null);
        assertEquals(201, defaults.status(), defaults.body());
        assertEquals("CONDITIONAL_UPDATE", JsonText.stringField(defaults.body(), "strategy"), defaults.body());
        assertEquals("READ_COMMITTED", JsonText.stringField(defaults.body(), "isolation"), defaults.body());
        assertEquals("ID", JsonText.stringField(defaults.body(), "lockOrder"), defaults.body());
        Response explicit = labTransfer(newKey(), B, A, STANDARD, labOptions("PESSIMISTIC", "REPEATABLE_READ", "REQUEST", 0, null));
        assertEquals(201, explicit.status(), explicit.body());
        assertEquals("PESSIMISTIC", JsonText.stringField(explicit.body(), "strategy"), explicit.body());
        assertEquals("REPEATABLE_READ", JsonText.stringField(explicit.body(), "isolation"), explicit.body());
        assertEquals("REQUEST", JsonText.stringField(explicit.body(), "lockOrder"), explicit.body());
    }

    @Test
    void nonTransactionalModeIsRefusedByTheJdbcAdapter() {
        // Proves: transactional=false is Mongo only: the JDBC adapter answers 400 unsupported_option and writes nothing.
        Response response = labTransfer(newKey(), A, B, STANDARD, "\"transactional\":false");
        assertErrorShape(response, 400, "unsupported_option");
        assertNothingWritten("after a refused non-transactional request");
    }

    @Test
    void unsafeStrategyWorksForASingleUncontendedTransfer() {
        // Proves: the flawed baseline is only flawed under concurrency: alone it moves the right amounts and reconciles.
        Response response = labTransfer(newKey(), A, B, STANDARD, labOptions("UNSAFE_READ_MODIFY_WRITE", null, null, null, null));
        assertEquals(201, response.status(), response.body());
        assertEquals(OPENING - STANDARD, balance(A), "debit applied");
        assertEquals(OPENING + STANDARD, balance(B), "credit applied");
        assertReconciled("after one uncontended unsafe transfer", 2 * OPENING);
    }

    @Test
    void statementEndpointAnswers404PlanLabNotSeededWhenThePlanTablesAreMissing() throws Exception {
        // Proves: a clean 404 plan_lab_not_seeded (not a 500 with SQL text) when the plan-lab tables do not exist.
        dropPlanTables();
        Response response = http.get("/lab/statement?account=PL-0007&variant=indexed&limit=20");
        assertErrorShape(response, 404, "plan_lab_not_seeded");
        Response unindexed = http.get("/lab/statement?account=PL-0007&variant=unindexed&limit=20");
        assertErrorShape(unindexed, 404, "plan_lab_not_seeded");
    }

    @Test
    void indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount() throws Exception {
        // Proves: after seeding, both variants read the same data: equal row counts, positive server time, echoed variant.
        dropPlanTables();
        seedPlanLab();
        Response indexed = http.get("/lab/statement?account=PL-0007&variant=indexed&limit=20");
        Response unindexed = http.get("/lab/statement?account=PL-0007&variant=unindexed&limit=20");
        assertEquals(200, indexed.status(), indexed.body());
        assertEquals(200, unindexed.status(), unindexed.body());
        assertEquals("indexed", JsonText.stringField(indexed.body(), "variant"), indexed.body());
        assertEquals("unindexed", JsonText.stringField(unindexed.body(), "variant"), unindexed.body());
        assertEquals("PL-0007", JsonText.stringField(indexed.body(), "account"), indexed.body());
        assertEquals(JsonText.intField(indexed.body(), "rows"), JsonText.intField(unindexed.body(), "rows"),
                "the index changes the plan, never the result");
        assertEquals(20, JsonText.intField(indexed.body(), "rows"), "100 rows per account, limit 20: " + indexed.body());
        assertTrue(JsonText.longField(indexed.body(), "serverNanos") > 0, "serverNanos must be positive: " + indexed.body());
        assertTrue(JsonText.longField(unindexed.body(), "serverNanos") > 0, "serverNanos must be positive: " + unindexed.body());
    }

    @Test
    void statementEndpointValidatesItsParameters() throws Exception {
        // Proves: unknown variant, bad limit and missing account are 400 invalid_request.
        dropPlanTables();
        seedPlanLab();
        for (String query : List.of(
                "account=PL-0007&variant=bogus&limit=20",
                "account=PL-0007&variant=indexed&limit=0",
                "account=PL-0007&variant=indexed&limit=abc",
                "variant=indexed&limit=20")) {
            Response response = http.get("/lab/statement?" + query);
            assertErrorShape(response, 400, "invalid_request");
        }
    }
}
