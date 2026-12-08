package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the statement splitter that applies {@code db/schema.sql} and of the shipped schema file itself (no
 * database, no Spring context, no framework import in this file).
 */
class SchemaScriptPlainTest {

    @Test
    void fullLineCommentsAreDroppedAndStatementsAreSplitAtSemicolons() {
        String script = "-- header; with a semicolon\nCREATE TABLE a (x int);\n\n-- between\nCREATE TABLE b (y int);\n";
        assertEquals(List.of("CREATE TABLE a (x int)", "CREATE TABLE b (y int)"), SchemaInitializer.splitStatements(script));
    }

    @Test
    void blankPiecesAndAMissingFinalSemicolonAreHandled() {
        assertEquals(List.of("SELECT 1", "SELECT 2"), SchemaInitializer.splitStatements(";;\nSELECT 1;\n;\nSELECT 2"));
        assertEquals(List.of(), SchemaInitializer.splitStatements("-- only a comment\n\n"));
    }

    @Test
    void theShippedSchemaHasThreeTablesAndTheSequenceInDependencyOrder() throws Exception {
        String script;
        try (InputStream in = SchemaScriptPlainTest.class.getClassLoader().getResourceAsStream("db/schema.sql")) {
            assertNotNull(in, "db/schema.sql must be on the classpath");
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> statements = SchemaInitializer.splitStatements(script);
        assertEquals(4, statements.size(), "accounts, transfers, ledger_entries, transfer_seq");
        assertTrue(statements.get(0).startsWith("CREATE TABLE IF NOT EXISTS accounts"), statements.get(0));
        assertTrue(statements.get(1).startsWith("CREATE TABLE IF NOT EXISTS transfers"), statements.get(1));
        assertTrue(statements.get(2).startsWith("CREATE TABLE IF NOT EXISTS ledger_entries"), statements.get(2));
        assertTrue(statements.get(3).startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq"), statements.get(3));
        assertTrue(statements.get(1).contains("idempotency_key"), "the idempotency key column");
        assertTrue(statements.get(1).contains("UNIQUE"), "the unique constraint behind the idempotency key");
    }
}
