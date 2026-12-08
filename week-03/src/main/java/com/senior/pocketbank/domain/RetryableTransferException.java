package com.senior.pocketbank.domain;

/**
 * The attempt failed in a way that left nothing committed and that a new attempt may avoid (serialization failure,
 * deadlock victim, stale version, lock timeout, MongoDB transient transaction error). Only this type is retried.
 */
public class RetryableTransferException extends RuntimeException {

    /** Why the attempt must be repeated; the service counts each kind separately. */
    public enum Kind { SERIALIZATION, DEADLOCK, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT }

    private final Kind kind;

    public RetryableTransferException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
