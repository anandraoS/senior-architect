package com.senior.pocketbank.adapter.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Adapter test of the jdbc adapter's pure parts (no database, no Spring context): the statement splitter of the
 * {@link SchemaInitializer}, the shipped {@code db/schema.sql}, and the unique-violation detection that turns a database
 * error into the use-case ring's duplicate-key signal. Runs everywhere, unlike {@link JdbcAdapterTest}.
 */
class SchemaScriptAdapterTest {

    @Test
    void splitterDropsCommentLinesAndCutsAtSemicolons() {
        String script = "-- a comment; with a semicolon\nCREATE TABLE a (x int);\n\n  -- another\nINSERT INTO a VALUES (1);\n";
        assertEquals(List.of("CREATE TABLE a (x int)", "INSERT INTO a VALUES (1)"), SchemaInitializer.statements(script));
    }

    @Test
    void splitterIgnoresEmptyStatementsAndAScriptWithoutTrailingSemicolon() {
        assertEquals(List.of("SELECT 1", "SELECT 2"), SchemaInitializer.statements(";;SELECT 1;;\nSELECT 2"));
        assertTrue(SchemaInitializer.statements("-- only a comment\n").isEmpty());
    }

    @Test
    void shippedScriptCreatesTheThreeTablesTheSequenceAndTheFixture() {
        List<String> statements = SchemaInitializer.statements(SchemaInitializer.loadScript());
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS accounts")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS transfers")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE TABLE IF NOT EXISTS ledger_entries")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq")));
        assertEquals(2, statements.stream().filter(s -> s.startsWith("INSERT INTO accounts")).count());
    }

    @Test
    void everyShippedStatementIsIdempotent() {
        for (String statement : SchemaInitializer.statements(SchemaInitializer.loadScript())) {
            boolean idempotent = statement.contains("IF NOT EXISTS") || statement.contains("ON CONFLICT");
            assertTrue(idempotent, "a restart must be harmless, but this statement is not idempotent: " + statement);
        }
    }

    @Test
    void shippedScriptNamesTheIdempotencyConstraintAndSplitsIntoSevenStatements() {
        String script = SchemaInitializer.loadScript();
        assertTrue(script.contains("transfers_idempotency_key_key"));
        // three tables, one index, one sequence, two fixture rows: a literal semicolon would change this count
        assertEquals(7, SchemaInitializer.statements(script).size());
    }

    @Test
    void uniqueViolationIsRecognisedAnywhereInTheCauseChain() {
        SQLException unique = new SQLException("duplicate key value violates unique constraint", "23505");
        assertTrue(JdbcTransferGateway.isUniqueViolation(unique));
        assertTrue(JdbcTransferGateway.isUniqueViolation(new IllegalStateException("wrapped", new RuntimeException(unique))));
    }

    @Test
    void otherDatabaseErrorsAreNotUniqueViolations() {
        assertFalse(JdbcTransferGateway.isUniqueViolation(new SQLException("deadlock detected", "40P01")));
        assertFalse(JdbcTransferGateway.isUniqueViolation(new SQLException("no state")));
        assertFalse(JdbcTransferGateway.isUniqueViolation(new IllegalStateException("not sql")));
    }
}
