package com.senior.pocketbank.engine.mongo;

/**
 * The MongoDB deployment could not serve the request in time: no suitable server (server selection timeout), a socket or
 * network failure, or a server-side execution time limit. Unlike a transient transaction error it is not retried by the
 * transfer service; the API layer maps it to 503 {@code db_busy}. Nothing is known to have been committed when this is
 * thrown by an attempt that did not reach the commit; a client retry is safe only with the same Idempotency-Key.
 *
 * <p>The message is a fixed text that never contains a connection string, host list or credential; the driver exception is
 * kept as the cause for server-side logging only.
 */
public class MongoUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MongoUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
