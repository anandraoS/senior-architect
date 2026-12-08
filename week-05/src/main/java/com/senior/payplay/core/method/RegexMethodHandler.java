package com.senior.payplay.core.method;

import com.senior.payplay.core.Errors;
import com.senior.payplay.domain.PaymentMethod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared part of the three handlers: a method plus a whole-string grammar. Pattern: Template Method in
 * miniature (validation is fixed, masking is the hook).
 */
abstract class RegexMethodHandler implements MethodHandler {

    private final PaymentMethod method;
    private final Pattern grammar;

    RegexMethodHandler(PaymentMethod method, Pattern grammar) {
        this.method = method;
        this.grammar = grammar;
    }

    @Override
    public final PaymentMethod method() {
        return method;
    }

    @Override
    public final void validate(String instrument) {
        if (instrument == null || !grammar.matcher(instrument).matches()) {
            throw Errors.invalidInstrument();
        }
    }

    /** Matcher of an instrument that is known to be valid (so find-free {@code matches()} succeeds). */
    final Matcher matcherOf(String instrument) {
        Matcher m = grammar.matcher(instrument);
        if (!m.matches()) {
            throw Errors.invalidInstrument();
        }
        return m;
    }

    /** "***" plus the last three characters. */
    static String lastThree(String instrument) {
        return "***" + instrument.substring(instrument.length() - 3);
    }
}
