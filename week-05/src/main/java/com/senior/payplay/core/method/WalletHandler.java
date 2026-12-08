package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Pattern;

/** Wallet ids: {@code wal_(ok|low|timeout|late|error)_NNN} (fictional). Pattern: Strategy. */
public final class WalletHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^wal_(ok|low|timeout|late|error)_[0-9]{3}$");

    public WalletHandler() {
        super(PaymentMethod.WALLET, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        matcherOf(instrument);
        return lastThree(instrument);
    }
}
