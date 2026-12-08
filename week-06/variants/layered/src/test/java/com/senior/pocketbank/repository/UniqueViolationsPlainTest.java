package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the unique-violation recognition with hand-made {@link SQLException} objects (no database, no Spring
 * context, no framework import in this file). The decision matters: only a violation of the idempotency key may become a
 * replay; every other failure must stay an error.
 */
class UniqueViolationsPlainTest {

    private static final String IDEMPOTENCY_MESSAGE =
            "ERROR: duplicate key value violates unique constraint \"transfers_idempotency_key_key\"";

    @Test
    void aUniqueViolationOfTheIdempotencyKeyIsRecognised() {
        assertTrue(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE, "23505")));
    }

    @Test
    void itIsFoundInsideAWrappedCauseChain() {
        Throwable wrapped = new RuntimeException("PreparedStatementCallback",
                new IllegalStateException("outer", new SQLException(IDEMPOTENCY_MESSAGE, "23505")));
        assertTrue(UniqueViolations.isIdempotencyKey(wrapped));
    }

    @Test
    void aUniqueViolationOfAnotherConstraintIsNotAnIdempotencyRace() {
        SQLException duplicateId = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"transfers_pkey\"", "23505");
        assertFalse(UniqueViolations.isIdempotencyKey(duplicateId));
    }

    @Test
    void aTranslatedMessageThatQuotesTheInsertSqlDoesNotCountWhenTheDriverNamesAnotherConstraint() {
        // Spring's translated message quotes the whole INSERT, which names idempotency_key in its column list.
        SQLException duplicateId = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"transfers_pkey\"", "23505");
        RuntimeException translated = new RuntimeException(
                "PreparedStatementCallback; SQL [INSERT INTO transfers (id, idempotency_key) VALUES (?, ?)]; "
                        + duplicateId.getMessage(), duplicateId);
        assertFalse(UniqueViolations.isIdempotencyKey(translated));
    }

    @Test
    void anotherSqlStateIsNotAnIdempotencyRace() {
        assertFalse(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE, "23503")));
        assertFalse(UniqueViolations.isIdempotencyKey(new SQLException(IDEMPOTENCY_MESSAGE)));
    }

    @Test
    void nullAndUnrelatedExceptionsAreNotRaces() {
        assertFalse(UniqueViolations.isIdempotencyKey(null));
        assertFalse(UniqueViolations.isIdempotencyKey(new IllegalStateException("idempotency_key")));
    }

    @Test
    void aCyclicCauseChainTerminates() {
        RuntimeException first = new RuntimeException("first");
        RuntimeException second = new RuntimeException("second");
        first.initCause(second);
        second.initCause(first);
        assertFalse(UniqueViolations.isIdempotencyKey(first));
    }
}
