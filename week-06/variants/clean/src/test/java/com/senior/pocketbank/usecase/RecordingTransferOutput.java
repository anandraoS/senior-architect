package com.senior.pocketbank.usecase;

import java.util.ArrayList;
import java.util.List;

/**
 * Test helper (hand-written fake): a {@link TransferOutputBoundary} that records every call, so a test can assert that the
 * interactor delivered exactly ONE result of the right kind. This is how the output boundary is tested without a presenter.
 */
public final class RecordingTransferOutput implements TransferOutputBoundary {

    private final List<String> calls = new ArrayList<>();
    private TransferResponse response;
    private TransferFailure failure;

    @Override
    public void presentSuccess(TransferResponse response) {
        calls.add("success");
        this.response = response;
    }

    @Override
    public void presentReplay(TransferResponse response) {
        calls.add("replay");
        this.response = response;
    }

    @Override
    public void presentFailure(TransferFailure failure) {
        calls.add("failure");
        this.failure = failure;
    }

    /** The names of the calls in order: success, replay or failure. */
    public List<String> calls() {
        return calls;
    }

    /** The response of a success or replay call, null if there was none. */
    public TransferResponse response() {
        return response;
    }

    /** The failure of a failure call, null if there was none. */
    public TransferFailure failure() {
        return failure;
    }

    /** The kind of the failure; fails with a NullPointerException when no failure was presented. */
    public FailureKind failureKind() {
        return failure.kind();
    }
}
