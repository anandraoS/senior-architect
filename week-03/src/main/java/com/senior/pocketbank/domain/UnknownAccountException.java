package com.senior.pocketbank.domain;

/** An account id does not exist. */
public class UnknownAccountException extends RuntimeException {
    public UnknownAccountException(String message) {
        super(message);
    }
}
