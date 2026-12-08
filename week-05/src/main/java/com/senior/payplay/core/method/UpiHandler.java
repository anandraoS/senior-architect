package com.senior.payplay.core.method;

import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UPI addresses: {@code (ok|slow|fail|never)NNN@payplay} (fictional). The mask keeps the three digits
 * and the handle: {@code ***001@payplay}. Pattern: Strategy.
 */
public final class UpiHandler extends RegexMethodHandler {

    static final Pattern GRAMMAR = Pattern.compile("^(ok|slow|fail|never)([0-9]{3})@payplay$");

    public UpiHandler() {
        super(PaymentMethod.UPI, GRAMMAR);
    }

    @Override
    public String mask(String instrument) {
        Matcher m = matcherOf(instrument);
        return "***" + m.group(2) + "@payplay";
    }
}
