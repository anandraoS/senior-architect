package com.senior.coinledger.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root (config): the single time source of the app. The event store stamps {@code recordedAt} from this
 * {@link Clock} (UTC), so tests can substitute a fixed one and no class calls {@code Instant.now()} directly. Timestamps in JSON
 * are Strings: the {@code Instant} truncated to seconds and formatted with {@code ISO_INSTANT}.
 */
@Configuration(proxyBeanMethods = false)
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
