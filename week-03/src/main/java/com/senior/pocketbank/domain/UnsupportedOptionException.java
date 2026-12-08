package com.senior.pocketbank.domain;

/** The active persistence adapter cannot honour a requested option (for example UNSAFE_READ_MODIFY_WRITE on JPA). */
public class UnsupportedOptionException extends RuntimeException {
    public UnsupportedOptionException(String message) {
        super(message);
    }
}
