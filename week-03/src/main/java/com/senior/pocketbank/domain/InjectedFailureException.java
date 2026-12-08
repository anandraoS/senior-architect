package com.senior.pocketbank.domain;

/** Deliberate lab failure thrown inside a transaction to prove that both legs roll back. Never retried. */
public class InjectedFailureException extends RuntimeException {
    public InjectedFailureException(String message) {
        super(message);
    }
}
