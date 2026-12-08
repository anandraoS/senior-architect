package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.InsufficientFundsException;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.InvalidAmountException;
import com.senior.pocketbank.entity.InvalidIdempotencyKeyException;
import com.senior.pocketbank.entity.SameAccountException;
import com.senior.pocketbank.entity.TransferNotFoundException;

/**
 * Use-case ring: the business failures a client can be told about, as a closed list. This is the use case's vocabulary; the
 * web adapter translates each kind to a status, a code and a message in ONE place, so no HTTP status leaks inward.
 */
public enum FailureKind {
    /** The idempotency key has a wrong format. */
    INVALID_IDEMPOTENCY_KEY,
    /** The amount is outside 1 to 100000000. */
    INVALID_AMOUNT,
    /** Source and destination are the same account. */
    SAME_ACCOUNT,
    /** An account does not exist. */
    ACCOUNT_NOT_FOUND,
    /** The source balance is below the amount. */
    INSUFFICIENT_FUNDS,
    /** The key was used before for a different request. */
    IDEMPOTENCY_KEY_REUSED,
    /** An account id on a read request has a wrong format. */
    INVALID_ACCOUNT_ID,
    /** A transfer does not exist. */
    TRANSFER_NOT_FOUND,
    /** Anything else went wrong; everything was rolled back. */
    TRANSFER_FAILED;

    /**
     * Classifies an error. Domain exceptions map to their kind; every other throwable (an injected fault, a storage error, a
     * bug) is a {@link #TRANSFER_FAILED}.
     *
     * @param error what went wrong
     * @return the kind
     */
    public static FailureKind of(Throwable error) {
        return switch (error) {
            case InvalidIdempotencyKeyException e -> INVALID_IDEMPOTENCY_KEY;
            case InvalidAmountException e -> INVALID_AMOUNT;
            case SameAccountException e -> SAME_ACCOUNT;
            case AccountNotFoundException e -> ACCOUNT_NOT_FOUND;
            case InsufficientFundsException e -> INSUFFICIENT_FUNDS;
            case IdempotencyKeyReusedException e -> IDEMPOTENCY_KEY_REUSED;
            case InvalidAccountIdException e -> INVALID_ACCOUNT_ID;
            case TransferNotFoundException e -> TRANSFER_NOT_FOUND;
            default -> TRANSFER_FAILED;
        };
    }
}
