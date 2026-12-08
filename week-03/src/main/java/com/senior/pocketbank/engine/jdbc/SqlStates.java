package com.senior.pocketbank.engine.jdbc;

import java.sql.SQLException;
import java.util.Optional;

import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.CannotSerializeTransactionException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.DuplicateKeyException;

import com.senior.pocketbank.domain.RetryableTransferException;

/**
 * Pure static helpers that read PostgreSQL SQLSTATE codes from an exception's cause chain. Spring's exception translation does
 * not cover every PostgreSQL code (and wraps commit-time failures differently), so the SQLSTATE of the underlying
 * {@link SQLException} is the primary signal and Spring's own exception types are only the fallback (check C-06).
 *
 * <ul>
 *   <li>40001 serialization_failure, 40P01 deadlock_detected, 55P03 lock_not_available: retryable, nothing committed;</li>
 *   <li>57014 query_canceled: statement timeout (not retried; mapped to 504 by the exception handler);</li>
 *   <li>23505 unique_violation: for example the idempotency key.</li>
 * </ul>
 * The helpers take hand-made {@link SQLException} objects, so tests can call them without a database.
 */
public final class SqlStates {

    /** Guard against cyclic cause chains. */
    private static final int MAX_DEPTH = 32;

    private SqlStates() {
    }

    /** Maps a retryable SQLSTATE found anywhere in the cause chain (or, failing that, a Spring exception type) to a kind. */
    public static Optional<RetryableTransferException.Kind> classify(Throwable t) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql) {
                RetryableTransferException.Kind kind = fromState(sql.getSQLState());
                if (kind != null) {
                    return Optional.of(kind);
                }
            }
        }
        depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof CannotSerializeTransactionException) {
                return Optional.of(RetryableTransferException.Kind.SERIALIZATION);
            }
            if (c instanceof DeadlockLoserDataAccessException) {
                return Optional.of(RetryableTransferException.Kind.DEADLOCK);
            }
            if (c instanceof CannotAcquireLockException) {
                return Optional.of(RetryableTransferException.Kind.LOCK_TIMEOUT);
            }
        }
        return Optional.empty();
    }

    /** True when a SQLSTATE 57014 (query_canceled, for example statement_timeout) appears in the cause chain. */
    public static boolean isCancelled(Throwable t) {
        return hasState(t, "57014");
    }

    /**
     * True for a unique violation (23505) in the cause chain. With a non-null {@code constraintFragment} the server message
     * must also contain it (for example {@code transfers_idempotency_key_key}); {@code null} accepts any unique violation.
     */
    public static boolean isUniqueViolation(Throwable t, String constraintFragment) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && "23505".equals(sql.getSQLState())
                    && (constraintFragment == null || contains(sql.getMessage(), constraintFragment))) {
                return true;
            }
        }
        // Fallback: Spring already translated it and the SQLSTATE is not reachable (unlikely); match on the messages instead.
        depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof DuplicateKeyException
                    && (constraintFragment == null || contains(c.getMessage(), constraintFragment))) {
                return true;
            }
        }
        return false;
    }

    private static RetryableTransferException.Kind fromState(String state) {
        if (state == null) {
            return null;
        }
        return switch (state) {
            case "40001" -> RetryableTransferException.Kind.SERIALIZATION;
            case "40P01" -> RetryableTransferException.Kind.DEADLOCK;
            case "55P03" -> RetryableTransferException.Kind.LOCK_TIMEOUT;
            default -> null;
        };
    }

    private static boolean hasState(Throwable t, String state) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && state.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String message, String fragment) {
        return message != null && message.contains(fragment);
    }
}
