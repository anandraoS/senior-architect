package com.senior.pocketbank.api;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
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

import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.senior.pocketbank.engine.mongo.MongoUnavailableException;

/**
 * Turns every failure into the {@link ApiError} body and maps database trouble to honest statuses:
 * business errors 404/422, a retry budget that ran out 503 {@code try_again}, no connection within Hikari's timeout or a lock
 * failure 503 {@code db_busy}, a cancelled statement or timed-out transaction 504 {@code deadline_exceeded}. SQLSTATE codes are
 * read through the cause chain (40001, 40P01, 55P03 and 57014 that reach this class outside the retry loop must still map to
 * 503/504, never 500). SQL text, constraint names and stack traces are logged server side only. Extending
 * {@link ResponseEntityExceptionHandler} keeps the framework statuses for standard MVC problems; every framework 400
 * (unreadable JSON, missing header, type mismatch) becomes {@code invalid_request}.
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

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<ApiError> handleIdempotencyConflict(IdempotencyConflictException e) {
        return body(422, "idempotency_key_reused", "the Idempotency-Key was already used with a different from, to or amount");
    }

    @ExceptionHandler(InsufficientFundsException.class)
    ResponseEntity<ApiError> handleInsufficientFunds(InsufficientFundsException e) {
        return body(422, "insufficient_funds", "the source account does not hold enough money; nothing was moved");
    }

    @ExceptionHandler(UnknownAccountException.class)
    ResponseEntity<ApiError> handleUnknownAccount(UnknownAccountException e) {
        return body(404, "unknown_account", "the account does not exist");
    }

    @ExceptionHandler(InjectedFailureException.class)
    ResponseEntity<ApiError> handleInjectedFailure(InjectedFailureException e) {
        return body(500, "injected_failure", "injected failure; all legs rolled back");
    }

    @ExceptionHandler(UnsupportedOptionException.class)
    ResponseEntity<ApiError> handleUnsupportedOption(UnsupportedOptionException e) {
        return body(400, "unsupported_option", e.getMessage());
    }

    /** Retry budget used up (the service rethrows the last retryable failure): money did NOT move, the same key may be retried. */
    @ExceptionHandler(RetryableTransferException.class)
    ResponseEntity<ApiError> handleRetryExhausted(RetryableTransferException e) {
        LOG.log(Level.WARNING, "request " + RequestContext.currentRequestId() + ": retry attempts exhausted, kind=" + e.kind());
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1").body(new ApiError(
                503, "try_again", "the transfer could not complete under contention; nothing was moved, retry with the same Idempotency-Key"));
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class})
    ResponseEntity<ApiError> handleNoConnection(Exception e) {
        LOG.log(Level.WARNING, "database connection unavailable: " + e.getClass().getSimpleName());
        return dbBusy("the database is busy, retry shortly");
    }

    /** The MongoDB adapter could not reach the server or select a node in time: same honest answer as a busy PostgreSQL pool. */
    @ExceptionHandler(MongoUnavailableException.class)
    ResponseEntity<ApiError> handleMongoUnavailable(MongoUnavailableException e) {
        LOG.log(Level.WARNING, "mongodb unavailable: " + e.getClass().getSimpleName());
        return dbBusy("the database is busy, retry shortly");
    }

    @ExceptionHandler({QueryTimeoutException.class, TransactionTimedOutException.class})
    ResponseEntity<ApiError> handleTimeout(Exception e) {
        LOG.log(Level.WARNING, "statement or transaction timed out: " + e.getClass().getSimpleName());
        return deadline();
    }

    /** A lock wait or deadlock victim that escaped the retry loop: the work did not happen, a retry is safe. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> handleLockFailure(Exception e) {
        LOG.log(Level.WARNING, "lock failure, caller may retry: " + e.getClass().getSimpleName());
        return dbBusy("the database could not take the lock, retry shortly");
    }

    /** Spring's translators do not map every PostgreSQL SQLSTATE, so the cause chain decides before the generic 500. */
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException e) {
        ResponseEntity<ApiError> mapped = mapDatabaseFailure(e);
        if (mapped != null) {
            return mapped;
        }
        LOG.log(Level.SEVERE, "unexpected data-access error, request " + RequestContext.currentRequestId(), e);
        return internal();
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        // A transaction commit failure arrives wrapped in a TransactionException, not a DataAccessException.
        ResponseEntity<ApiError> mapped = mapDatabaseFailure(e);
        if (mapped != null) {
            return mapped;
        }
        LOG.log(Level.SEVERE, "unexpected error, request " + RequestContext.currentRequestId(), e);
        return internal();
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        String code = switch (statusCode.value()) {
            case 400 -> "invalid_request";
            case 404 -> "not_found";
            case 405 -> "method_not_allowed";
            case 406 -> "not_acceptable";
            case 415 -> "unsupported_media_type";
            default -> "request_error";
        };
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), code, reason));
    }

    /**
     * Cause-chain classification: 57014 is 504; 40001/40P01/55P03 and connection-level failures are 503; anything else is not
     * a database failure this class understands (null).
     */
    private ResponseEntity<ApiError> mapDatabaseFailure(Throwable e) {
        if (SqlStates.isCancelled(e)) {
            LOG.log(Level.WARNING, "statement cancelled (57014)");
            return deadline();
        }
        if (SqlStates.classify(e).isPresent()) {
            LOG.log(Level.WARNING, "retryable database failure outside the retry loop: " + SqlStates.classify(e).get());
            return dbBusy("the database could not complete the request, retry shortly");
        }
        int depth = 0;
        for (Throwable t = e; t != null && depth < 32; t = t.getCause(), depth++) {
            if (t instanceof SQLTransientConnectionException
                    || (t instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08"))) {
                LOG.log(Level.WARNING, "database connection failure");
                return dbBusy("the database is busy, retry shortly");
            }
        }
        return null;
    }

    private static ResponseEntity<ApiError> body(int status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(status, code, message));
    }

    private static ResponseEntity<ApiError> dbBusy(String message) {
        return ResponseEntity.status(503).header(HttpHeaders.RETRY_AFTER, "1").body(new ApiError(503, "db_busy", message));
    }

    private static ResponseEntity<ApiError> deadline() {
        return body(504, "deadline_exceeded", "the operation timed out");
    }

    private static ResponseEntity<ApiError> internal() {
        return body(500, "internal_error", "unexpected server error");
    }
}
