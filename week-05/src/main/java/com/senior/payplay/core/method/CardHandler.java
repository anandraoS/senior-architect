package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Pattern;

/**
 * Card tokens: {@code tok_card_(ok|decline|slow|timeout|late|error)_NNN} (fictional test tokens, never a
 * real card number; a 16-digit PAN-like value is rejected and never echoed). Pattern: Strategy.
 */
public final class CardHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");

    public CardHandler() {
        super(PaymentMethod.CARD, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        matcherOf(instrument);
        return lastThree(instrument);
    }
}
