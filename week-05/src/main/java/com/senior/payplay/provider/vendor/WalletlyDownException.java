package com.senior.payplay.provider.vendor;

/** Walletly's own "service is down" failure (unchecked, a different type for every vendor on purpose). */
public class WalletlyDownException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WalletlyDownException(String message) {
        super(message);
    }
}
