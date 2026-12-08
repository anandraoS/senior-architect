package com.senior.pocketbank.domain;

/**
 * Root of the business-rule failures of the domain. The hierarchy is sealed and lives in one file so that the driving
 * adapter can map it exhaustively; the domain itself knows nothing about HTTP: status codes and error codes belong to
 * {@code adapter.in.web.ApiExceptionHandler}. Each message is defined here once (no user input is echoed back).
 */
public abstract sealed class DomainException extends RuntimeException {

    private DomainException(String message) {
        super(message);
    }

    /** The Idempotency-Key header was not sent. */
    public static final class IdempotencyKeyRequired extends DomainException {
        /** Creates the failure. */
        public IdempotencyKeyRequired() {
            super("the Idempotency-Key header is required");
        }
    }

    /** The Idempotency-Key does not match {@code ^[A-Za-z0-9._-]{8,64}$}. */
    public static final class InvalidIdempotencyKey extends DomainException {
        /** Creates the failure. */
        public InvalidIdempotencyKey() {
            super("the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
        }
    }

    /** The amount is outside 1..100000000 minor units. */
    public static final class InvalidAmount extends DomainException {
        /** Creates the failure. */
        public InvalidAmount() {
            super("amountMinor must be between 1 and 100000000");
        }
    }

    /** Source and target account are the same. */
    public static final class SameAccount extends DomainException {
        /** Creates the failure. */
        public SameAccount() {
            super("fromAccount and toAccount must differ");
        }
    }

    /** An account id does not match {@code ^[A-Za-z0-9-]{1,32}$} (read endpoints only). */
    public static final class InvalidAccountId extends DomainException {
        /** Creates the failure. */
        public InvalidAccountId() {
            super("the account id must be 1 to 32 letters, digits or hyphens");
        }
    }

    /** No account with the requested id. */
    public static final class AccountNotFound extends DomainException {
        /** Creates the failure. */
        public AccountNotFound() {
            super("account not found");
        }
    }

    /** No transfer with the requested id. */
    public static final class TransferNotFound extends DomainException {
        /** Creates the failure. */
        public TransferNotFound() {
            super("transfer not found");
        }
    }

    /** The source account balance is below the amount. */
    public static final class InsufficientFunds extends DomainException {
        /** Creates the failure. */
        public InsufficientFunds() {
            super("the source account balance is below the amount");
        }
    }

    /** The idempotency key was already used for a different request. */
    public static final class IdempotencyKeyReused extends DomainException {
        /** Creates the failure. */
        public IdempotencyKeyReused() {
            super("the Idempotency-Key was already used for a different request");
        }
    }
}
