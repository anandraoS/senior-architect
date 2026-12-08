package com.senior.pocketbank.usecase;

import java.util.Objects;

/**
 * Use-case ring: what the interactor hands to {@link TransferOutputBoundary#presentFailure}.
 *
 * @param kind  the classified failure
 * @param cause the original error; for diagnostics (the presenter may log it), never to be shown to a client
 */
public record TransferFailure(FailureKind kind, Throwable cause) {

    /** Requires both parts. */
    public TransferFailure {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(cause, "cause");
    }
}
