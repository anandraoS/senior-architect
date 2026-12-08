package com.senior.phonerush.api;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every failure into the {@link ApiError} body and maps database trouble to honest statuses: no connection within
 * Hikari's timeout is 503 {@code db_busy}; a statement cancelled by its timeout is 504 {@code deadline_exceeded}. SQL text,
 * constraint names and stack traces are logged server-side only and never returned. Extending
 * {@link ResponseEntityExceptionHandler} keeps the framework statuses for standard MVC problems (404, 400, 405, 415 ...).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(e.status());
        if (e.retryAfterSeconds() > 0) {
            builder.header(HttpHeaders.RETRY_AFTER, Integer.toString(e.retryAfterSeconds()));
        }
        return builder.body(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class})
    ResponseEntity<ApiError> handleNoConnection(Exception e) {
        LOG.log(Level.WARNING, "database connection unavailable: " + e.getClass().getSimpleName());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1")
                .body(new ApiError(503, "db_busy", "the database is busy, retry shortly"));
    }

    @ExceptionHandler({QueryTimeoutException.class, TransactionTimedOutException.class})
    ResponseEntity<ApiError> handleTimeout(Exception e) {
        LOG.log(Level.WARNING, "statement or transaction timed out: " + e.getClass().getSimpleName());
        return ResponseEntity.status(504).body(new ApiError(504, "deadline_exceeded", "the operation timed out"));
    }

    /** A lock wait or deadlock victim: the work did not happen, a retry is safe (PostgreSQL SQLSTATE 40P01 / 55P03). */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> handleLockFailure(Exception e) {
        LOG.log(Level.WARNING, "lock failure, caller may retry: " + e.getClass().getSimpleName());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1")
                .body(new ApiError(503, "db_busy", "the database could not take the lock, retry shortly"));
    }

    /**
     * Fallback for any other data-access failure. Spring's translators do not map every PostgreSQL SQLSTATE (for example
     * 57014 query_canceled), so the cause chain is inspected: a cancelled statement is a 504, anything else a generic 500.
     */
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && "57014".equals(sql.getSQLState())) {
                LOG.log(Level.WARNING, "statement cancelled (57014)");
                return ResponseEntity.status(504).body(new ApiError(504, "deadline_exceeded", "the operation timed out"));
            }
        }
        LOG.log(Level.SEVERE, "unexpected data-access error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        LOG.log(Level.SEVERE, "unexpected error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        String code = statusCode.value() == 400 ? "invalid_request" : "request_error";
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), code, reason));
    }
}
