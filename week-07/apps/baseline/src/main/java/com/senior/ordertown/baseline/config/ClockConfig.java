package com.senior.ordertown.baseline.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition helper (area {@code other}): provides the injected UTC {@link Clock} that every timestamp comes from.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /** The system clock in UTC. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
