package com.senior.payplay.api;

import java.util.regex.Pattern;

/** Numeric limits and id grammars of the web layer (brief 1 and 3.1). One place, so filters and controllers cannot drift apart. */
public final class Limits {

    /** Largest accepted POST body in bytes. */
    public static final int MAX_BODY_BYTES = 4096;

    /** Largest accepted {@code waitMs} query value. */
    public static final long MAX_WAIT_MS = 5000;

    /** Largest accepted {@code delayMs} of a lab vendor mode. */
    public static final long MAX_DELAY_MS = 5000;

    /** Idempotency key grammar. */
    public static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");

    /** Payment id grammar. */
    public static final Pattern PAYMENT_ID = Pattern.compile("^PAY-[0-9]{6}$");

    /** Order id grammar. */
    public static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");

    /** Non-negative integer of at most five digits (query values such as waitMs and delayMs). */
    public static final Pattern SMALL_NUMBER = Pattern.compile("^[0-9]{1,5}$");

    private Limits() {
    }
}
