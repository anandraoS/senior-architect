package com.senior.ordertown.platform.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root (config): the single time source of the app. Every module that needs "now" injects this {@link Clock}
 * (UTC), so tests can substitute a fixed one and no class calls {@code Instant.now()} directly. Timestamps in JSON are
 * produced from it as UTC ISO-8601 Strings truncated to seconds.
 */
@Configuration
public class ClockConfig {

    /**
     * The UTC system clock.
     *
     * @return the clock bean
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
