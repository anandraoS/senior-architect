package com.senior.pocketbank.domain;

/** The source account cannot cover the amount. Nothing was written. */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
