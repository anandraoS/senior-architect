package com.senior.pocketbank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The single source of time. Transfers, ledger entries and the fixture take "now" from this clock instead of SQL {@code now()},
 * so tests can substitute a controllable clock. Trade-off: several application instances with skewed clocks would stamp rows
 * inconsistently; one database clock would not (only one instance runs in this lab).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
