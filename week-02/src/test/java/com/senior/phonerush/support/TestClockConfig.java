package com.senior.phonerush.support;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the production {@code Clock} for the Spring tests. The start instant is fictional (2031-01-01T00:00:00Z). The
 * bean has its own name so it does not override the production {@code clock} bean; {@code @Primary} makes every
 * {@code Clock} injection point receive it.
 */
@TestConfiguration
public class TestClockConfig {

    /** The instant every test starts from (the base class resets the clock to it before each test). */
    public static final Instant START = Instant.parse("2031-01-01T00:00:00Z");

    @Bean
    @Primary
    public MutableClock mutableClock() {
        return new MutableClock(START);
    }
}
