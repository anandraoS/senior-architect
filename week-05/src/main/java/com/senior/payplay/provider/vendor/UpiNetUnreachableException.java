package com.senior.payplay.provider.vendor;

/** UpiNet's own "cannot reach the gateway" failure (unchecked, a different type for every vendor on purpose). */
public class UpiNetUnreachableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UpiNetUnreachableException(String message) {
        super(message);
    }
}
