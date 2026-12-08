package com.senior.payplay.provider.vendor;

/** CardCo's own "cannot reach the network" failure (unchecked, a different type for every vendor on purpose). */
public class CardCoUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CardCoUnavailableException(String message) {
        super(message);
    }
}
