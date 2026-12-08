package com.senior.ordertown.baseline.config;

/**
 * Lab tooling (area {@code other}): the unchecked failure thrown by {@link FailureSwitch} when a service call is armed to
 * fail through {@code POST /lab/fail}. Its message names only the armed call, never request data.
 */
public class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param call {@code billing} or {@code fulfilment}
     */
    public InjectedFailureException(String call) {
        super("injected failure in " + call);
    }
}
