package com.senior.coinledger.adapter.jdbc;

import java.sql.SQLException;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.TransactionException;

import com.senior.coinledger.application.port.StoreException;

/**
 * Package-private helpers shared by the jdbc adapters: the translation of every Spring data or transaction exception
 * into the port's {@link StoreException}, and a trivial row mapper.
 *
 * <p>Security rule: the message of a {@link StoreException} is built only from the operation name, the exception CLASS
 * name and the five-character SQLSTATE. It never copies the original message (which may carry SQL text, connection
 * details or server detail lines), so neither the password nor a URL can reach a log line or an HTTP error.
 */
final class JdbcSupport {

    /** Row mapper that only returns the row number: used for statements whose single column has no useful type. */
    static final RowMapper<Integer> ROW_NUMBER = (rs, rowNum) -> rowNum;

    private JdbcSupport() {
    }

    /**
     * Runs a read or a single statement and converts infrastructure failures into {@link StoreException}.
     *
     * @param what a short operation name for the message
     * @param action the work
     * @param <T> the result type
     * @return the result of the action
     */
    static <T> T guard(String what, Supplier<T> action) {
        try {
            return action.get();
        } catch (DataAccessException | TransactionException e) {
            throw failure(what, e);
        }
    }

    /**
     * Builds the store exception for a failed operation without copying the original message.
     *
     * @param what a short operation name
     * @param e the original exception
     * @return the exception to throw
     */
    static StoreException failure(String what, RuntimeException e) {
        StringBuilder message = new StringBuilder(what).append(" failed (").append(e.getClass().getSimpleName());
        Throwable cause = e.getCause();
        while (cause != null && !(cause instanceof SQLException)) {
            cause = cause.getCause();
        }
        if (cause instanceof SQLException sql && sql.getSQLState() != null) {
            message.append(", SQLSTATE ").append(sql.getSQLState());
        }
        return new StoreException(message.append(')').toString());
    }
}
