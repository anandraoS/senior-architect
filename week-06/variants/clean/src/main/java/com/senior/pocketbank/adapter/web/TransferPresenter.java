package com.senior.pocketbank.adapter.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.TransferFailure;
import com.senior.pocketbank.usecase.TransferOutputBoundary;
import com.senior.pocketbank.usecase.TransferResponse;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), PRESENTER: implements the use-case ring's {@link TransferOutputBoundary}. The interactor calls
 * one of its three methods; the presenter turns that into the HTTP reply (status, JSON text, replay flag) and keeps it for
 * the controller. One instance serves ONE request, so it can hold state without any thread-safety concern.
 *
 * <p>The direction of the dependency is the point: this class depends on the use-case ring's interface, never the other way.
 */
public final class TransferPresenter implements TransferOutputBoundary {

    private static final Logger LOG = LoggerFactory.getLogger(TransferPresenter.class);

    private final JsonMapper mapper;
    private WebReply reply;

    /**
     * Creates a presenter for one request.
     *
     * @param mapper the single web-layer mapper
     */
    public TransferPresenter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void presentSuccess(TransferResponse response) {
        reply = new WebReply(201, mapper.writeValueAsString(Views.transfer(response)), false);
    }

    @Override
    public void presentReplay(TransferResponse response) {
        reply = new WebReply(200, mapper.writeValueAsString(Views.transfer(response)), true);
    }

    @Override
    public void presentFailure(TransferFailure failure) {
        if (failure.kind() == FailureKind.TRANSFER_FAILED) {
            // The client only learns "transfer_failed"; the cause (an injected fault, a storage error) stays in the log.
            LOG.error("transfer failed after rollback", failure.cause());
        }
        ApiError error = ApiErrors.forKind(failure.kind());
        reply = new WebReply(error.status(), error.toJson(mapper), false);
    }

    /**
     * The collected reply.
     *
     * @return the reply
     * @throws IllegalStateException when the interactor delivered nothing (a contract violation of the use case)
     */
    public WebReply reply() {
        if (reply == null) {
            throw new IllegalStateException("the use case delivered no result");
        }
        return reply;
    }
}
