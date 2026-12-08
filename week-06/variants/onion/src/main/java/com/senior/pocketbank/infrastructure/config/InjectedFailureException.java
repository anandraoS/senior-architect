package com.senior.pocketbank.infrastructure.config;

import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Infrastructure (configuration adapter): the deliberate failure thrown by {@link LabFaultPoint}. It is this variant's own
 * {@link RuntimeException}; the application service wraps it into {@code TransferFailedException}, the unit of work rolls
 * back, and the web adapter answers 500 {@code transfer_failed} without ever naming this class.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param point the failure point that was armed and reached
     */
    public InjectedFailureException(FailurePoint point) {
        super("injected failure at " + point);
    }
}
