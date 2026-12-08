package com.senior.pocketbank.adapter.out.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test (no database, no Spring) of how the schema script is cut into statements and of the shipped
 * {@code db/schema.sql}. Needs no secret and no connection. GENERATED / NOT EXECUTED.
 */
class SchemaStatementsPlainTest {

    private static String shippedSchema() throws IOException {
        try (InputStream in = SchemaStatementsPlainTest.class.getResourceAsStream("/db/schema.sql")) {
            assertNotNull(in, "db/schema.sql must be on the classpath");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void commentLinesAreDroppedAndStatementsAreCutAtSemicolons() {
        List<String> statements = SchemaInitializer.splitStatements(
                "-- a comment; with a semicolon\nCREATE TABLE a (x int);\n\n-- another\nCREATE TABLE b (y int);\n");
        assertEquals(List.of("CREATE TABLE a (x int)", "CREATE TABLE b (y int)"), statements);
    }

    @Test
    void emptyPartsAreIgnored() {
        assertTrue(SchemaInitializer.splitStatements("  \n-- only a comment\n ;; \n").isEmpty());
    }

    @Test
    void theShippedSchemaHasFourIdempotentStatements() throws IOException {
        List<String> statements = SchemaInitializer.splitStatements(shippedSchema());
        assertEquals(4, statements.size(), "three tables and one sequence: " + statements);
        for (String statement : statements) {
            assertTrue(statement.contains("IF NOT EXISTS"), "every statement must be idempotent: " + statement);
        }
        assertTrue(statements.get(0).startsWith("CREATE TABLE IF NOT EXISTS accounts"));
        assertTrue(statements.get(1).startsWith("CREATE TABLE IF NOT EXISTS transfers"));
        assertTrue(statements.get(2).startsWith("CREATE TABLE IF NOT EXISTS ledger_entries"));
        assertTrue(statements.get(3).startsWith("CREATE SEQUENCE IF NOT EXISTS transfer_seq"));
    }

    @Test
    void theShippedSchemaKeepsTheContractColumnsAndConstraints() throws IOException {
        String schema = shippedSchema();
        for (String fragment : new String[] {"balance_minor bigint", "opening_minor bigint", "idempotency_key    text        NOT NULL UNIQUE",
                "request_hash", "from_balance_minor", "to_balance_minor", "UNIQUE (transfer_id, direction)",
                "balance_after_minor", "created_at         timestamptz"}) {
            assertTrue(schema.contains(fragment) || schema.replaceAll("\\s+", " ").contains(fragment.replaceAll("\\s+", " ")),
                    "missing in schema.sql: " + fragment);
        }
        assertFalse(schema.contains("double"), "money must never be a floating point column");
        assertFalse(schema.contains("$$"), "the splitter does not understand dollar quoting");
    }
}
