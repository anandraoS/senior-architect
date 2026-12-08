package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.InsufficientFundsException;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.InvalidAmountException;
import com.senior.pocketbank.entity.InvalidIdempotencyKeyException;
import com.senior.pocketbank.entity.SameAccountException;
import com.senior.pocketbank.entity.TransferNotFoundException;

/** Plain test of the classification of errors into the use-case ring's {@link FailureKind}. */
class FailureKindPlainTest {

    @Test
    void everyDomainExceptionMapsToItsOwnKind() {
        assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, FailureKind.of(new InvalidIdempotencyKeyException()));
        assertEquals(FailureKind.INVALID_AMOUNT, FailureKind.of(new InvalidAmountException()));
        assertEquals(FailureKind.SAME_ACCOUNT, FailureKind.of(new SameAccountException()));
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, FailureKind.of(new AccountNotFoundException()));
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, FailureKind.of(new InsufficientFundsException()));
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, FailureKind.of(new IdempotencyKeyReusedException()));
        assertEquals(FailureKind.INVALID_ACCOUNT_ID, FailureKind.of(new InvalidAccountIdException()));
        assertEquals(FailureKind.TRANSFER_NOT_FOUND, FailureKind.of(new TransferNotFoundException()));
    }

    @Test
    void anythingElseIsATransferFailure() {
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new IllegalStateException("injected")));
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new DuplicateIdempotencyKeyException(new RuntimeException())));
        assertEquals(FailureKind.TRANSFER_FAILED, FailureKind.of(new OutOfMemoryError()));
    }
}
