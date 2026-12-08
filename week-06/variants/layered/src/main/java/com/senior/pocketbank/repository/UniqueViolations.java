package com.senior.pocketbank.repository;

import java.sql.SQLException;

/**
 * Recognises a violation of the unique constraint on {@code transfers.idempotency_key} in an exception's cause chain
 * (architectural role: static helper of the repository layer, plain enough to be tested with hand-made
 * {@link SQLException} objects and without a database).
 *
 * <p>The decision reads the driver's own {@link SQLException}: SQLSTATE 23505 AND the driver's message naming the
 * idempotency constraint or column. It deliberately does NOT look at the message of Spring's translated exception: that
 * text quotes the whole SQL statement, which names {@code idempotency_key} in every INSERT into {@code transfers}, so a
 * duplicate transfer id would be mistaken for an idempotency race. Only the idempotency constraint counts; any other
 * unique violation is a defect and must stay an error.
 */
public final class UniqueViolations {

    /** SQLSTATE unique_violation. */
    static final String UNIQUE_VIOLATION = "23505";

    /** Part of the constraint name (transfers_idempotency_key_key) and of the column name in the server message. */
    static final String IDEMPOTENCY_FRAGMENT = "idempotency_key";

    /** Guard against cyclic cause chains. */
    private static final int MAX_DEPTH = 32;

    private UniqueViolations() {
    }

    /**
     * True when the throwable, or a cause of it, is a unique violation of the idempotency key.
     *
     * @param t the exception to inspect, may be null
     * @return whether the idempotency constraint was violated
     */
    public static boolean isIdempotencyKey(Throwable t) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < MAX_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())
                    && sql.getMessage() != null && sql.getMessage().contains(IDEMPOTENCY_FRAGMENT)) {
                return true;
            }
        }
        return false;
    }
}
