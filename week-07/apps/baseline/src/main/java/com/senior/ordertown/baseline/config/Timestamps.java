package com.senior.ordertown.baseline.config;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Shared helper (area {@code other}): the contract timestamp format, a UTC ISO-8601 string with {@code Z} and whole seconds,
 * taken from an injected {@link Clock}.
 */
public final class Timestamps {

    private Timestamps() {
    }

    /**
     * The current time of the clock as a contract timestamp.
     *
     * @param clock the injected clock
     * @return for example {@code 2026-01-15T10:00:00Z}
     */
    public static String now(Clock clock) {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
