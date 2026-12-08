package com.senior.phonerush.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The single source of time. Reservation deadlines and the expiry sweep take "now" from this clock instead of SQL
 * {@code now()}, so tests can substitute a controllable clock. Trade-off (ADR-006): replicas with skewed clocks would
 * disagree about expiry; one database clock would not.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
