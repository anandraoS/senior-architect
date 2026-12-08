package com.senior.pocketbank.engine.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DeadlockLoserDataAccessException;

import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.RetryableTransferException.Kind;

/**
 * Pure unit tests (no database) of the SQLSTATE classification: the state is found directly on the exception or anywhere in
 * its cause chain (Spring and Hibernate wrap the driver exception). The test is in the same package as {@link SqlStates}
 * so it works whether the helpers are public or package-private.
 *
 * <p>Assumption (reported): the constraint fragment of {@code isUniqueViolation} is matched against the exception message
 * (the PostgreSQL message names the violated constraint).
 */
class SqlStatesTest {

    private static final String UNIQUE_MESSAGE =
            "ERROR: duplicate key value violates unique constraint \"transfers_idempotency_key_key\"";

    private static SQLException sql(String state) {
        return new SQLException("test failure", state);
    }

    @Test
    void serializationFailure40001IsClassifiedAsSerialization() {
        // Proves: 40001 maps to the SERIALIZATION retry kind.
        assertEquals(Optional.of(Kind.SERIALIZATION), SqlStates.classify(sql("40001")));
    }

    @Test
    void deadlock40P01IsClassifiedAsDeadlock() {
        // Proves: 40P01 maps to the DEADLOCK retry kind.
        assertEquals(Optional.of(Kind.DEADLOCK), SqlStates.classify(sql("40P01")));
    }

    @Test
    void lockTimeout55P03IsClassifiedAsLockTimeout() {
        // Proves: 55P03 maps to the LOCK_TIMEOUT retry kind.
        assertEquals(Optional.of(Kind.LOCK_TIMEOUT), SqlStates.classify(sql("55P03")));
    }

    @Test
    void theStateIsFoundWhenTheSqlExceptionIsNestedInACause() {
        // Proves: wrapped exceptions (runtime wrapper, then Spring's translation) are unwrapped through the cause chain.
        assertEquals(Optional.of(Kind.SERIALIZATION),
                SqlStates.classify(new RuntimeException("wrapper", sql("40001"))));
        assertEquals(Optional.of(Kind.DEADLOCK),
                SqlStates.classify(new DeadlockLoserDataAccessException("translated", sql("40P01"))));
        assertEquals(Optional.of(Kind.LOCK_TIMEOUT),
                SqlStates.classify(new IllegalStateException("outer", new RuntimeException("middle", sql("55P03")))));
    }

    @Test
    void theStateIsFoundSeveralCausesDeep() {
        // Proves: depth does not matter: four wrappers around the driver exception.
        Throwable deep = new RuntimeException("a", new RuntimeException("b", new RuntimeException("c",
                new RuntimeException("d", sql("40P01")))));
        assertEquals(Optional.of(Kind.DEADLOCK), SqlStates.classify(deep));
    }

    @Test
    void anUnknownSqlStateIsNotClassified() {
        // Proves: unique violation, check violation and other states are NOT retryable.
        for (String state : new String[] {"23505", "23514", "23503", "42P01", "57014", "08006", "XX000"}) {
            assertEquals(Optional.empty(), SqlStates.classify(sql(state)), "state " + state + " is not retryable");
        }
    }

    @Test
    void anExceptionWithoutSqlStateOrCauseIsNotClassified() {
        // Proves: a null SQLSTATE and a plain exception give an empty result instead of an error.
        assertEquals(Optional.empty(), SqlStates.classify(new SQLException("no state")));
        assertEquals(Optional.empty(), SqlStates.classify(new RuntimeException("plain")));
        assertEquals(Optional.empty(), SqlStates.classify(new RuntimeException("wrapper", new IllegalStateException("inner"))));
    }

    @Test
    void aRetryableTransferExceptionKindEnumHasTheFiveDocumentedValues() {
        // Proves: the Kind values the classifier returns are part of the domain contract (brief section 2).
        assertEquals(5, RetryableTransferException.Kind.values().length);
        assertEquals(Kind.SERIALIZATION, Kind.valueOf("SERIALIZATION"));
        assertEquals(Kind.DEADLOCK, Kind.valueOf("DEADLOCK"));
        assertEquals(Kind.LOCK_TIMEOUT, Kind.valueOf("LOCK_TIMEOUT"));
    }

    @Test
    void statementCancellation57014IsRecognisedDirectlyAndNested() {
        // Proves: isCancelled finds 57014 (statement timeout / cancel) on the exception and in its causes.
        assertTrue(SqlStates.isCancelled(sql("57014")), "direct");
        assertTrue(SqlStates.isCancelled(new RuntimeException("wrapper", sql("57014"))), "nested");
    }

    @Test
    void otherStatesAndPlainExceptionsAreNotCancellations() {
        // Proves: isCancelled is false for the retryable states, unrelated states and exceptions without a state.
        assertFalse(SqlStates.isCancelled(sql("40001")));
        assertFalse(SqlStates.isCancelled(sql("40P01")));
        assertFalse(SqlStates.isCancelled(sql("55P03")));
        assertFalse(SqlStates.isCancelled(sql("23505")));
        assertFalse(SqlStates.isCancelled(new RuntimeException("plain")));
    }

    @Test
    void uniqueViolationWithAMatchingConstraintFragmentIsRecognised() {
        // Proves: 23505 whose message names the idempotency constraint is the idempotency race.
        SQLException e = new SQLException(UNIQUE_MESSAGE, "23505");
        assertTrue(SqlStates.isUniqueViolation(e, "idempotency_key"), "direct");
        assertTrue(SqlStates.isUniqueViolation(new RuntimeException("wrapper", e), "idempotency_key"), "nested");
    }

    @Test
    void uniqueViolationWithoutAFragmentMatchesAnyUniqueViolation() {
        // Proves: an empty fragment means "any unique violation"; other states never match.
        assertTrue(SqlStates.isUniqueViolation(new SQLException(UNIQUE_MESSAGE, "23505"), ""), "any 23505");
        assertFalse(SqlStates.isUniqueViolation(new SQLException("check failed", "23514"), ""), "23514 is not unique");
        assertFalse(SqlStates.isUniqueViolation(new RuntimeException("plain"), ""), "plain exception");
    }

    @Test
    void uniqueViolationOfAnotherConstraintIsNotTheIdempotencyRace() {
        // Proves: a fragment that the message does not contain is rejected, so other unique violations are not swallowed as replays.
        SQLException other = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"ledger_entries_transfer_id_direction_key\"", "23505");
        assertFalse(SqlStates.isUniqueViolation(other, "idempotency_key"));
    }

    @Test
    void aMatchingFragmentWithAnotherSqlStateIsNotAUniqueViolation() {
        // Proves: the state is checked, not only the text: a 40001 whose message mentions the constraint does not match.
        SQLException e = new SQLException(UNIQUE_MESSAGE, "40001");
        assertFalse(SqlStates.isUniqueViolation(e, "idempotency_key"));
    }
}
