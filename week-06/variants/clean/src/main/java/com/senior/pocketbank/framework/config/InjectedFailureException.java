package com.senior.pocketbank.framework.config;

import com.senior.pocketbank.usecase.FailurePoint;

/**
 * Framework ring: the failure the lab throws when an armed {@link FailurePoint} is reached. It is a plain
 * {@link RuntimeException} owned by this ring, so the inner rings treat it like any unexpected error: roll back, report
 * {@code transfer_failed}.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param point the point that was armed and reached
     */
    public InjectedFailureException(FailurePoint point) {
        super("injected failure at " + point);
    }
}
