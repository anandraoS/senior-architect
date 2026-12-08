package com.senior.pocketbank.service;

import java.util.logging.Logger;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.port.FixtureEngine;

/**
 * The deterministic fixture. Startup seeding runs only when the accounts table is EMPTY, so a restart never resets balances.
 * {@link #reset} is the explicit, destructive reset of THIS schema or database; it is reachable only through the token-protected
 * admin endpoint, which also demands the exact confirmation value.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@Service
@DependsOn("engineConfig")
public class FixtureService {

    public static final long MAX_BALANCE_MINOR = 100_000_000L;
    public static final int MIN_ACCOUNTS = 2;
    public static final int MAX_ACCOUNTS = 20;

    private static final Logger LOG = Logger.getLogger(FixtureService.class.getName());

    private final FixtureEngine fixture;
    private final PocketBankProperties props;

    public FixtureService(FixtureEngine fixture, PocketBankProperties props) {
        this.fixture = fixture;
        this.props = props;
    }

    /** Seeds ACC-A and ACC-B (and more when configured) once the application is ready, if nothing exists yet. */
    @EventListener(ApplicationReadyEvent.class)
    public void seedIfEmpty() {
        if (fixture.isEmpty()) {
            fixture.reset(props.fixture().balanceMinor(), props.fixture().accounts());
            LOG.info("fixture seeded: accounts=" + props.fixture().accounts()
                    + " balanceMinor=" + props.fixture().balanceMinor());
        } else {
            LOG.info("fixture already present, left unchanged");
        }
    }

    /** Destructive reset; the caller has already validated the ranges (an out-of-range value is an IllegalArgumentException). */
    public void reset(long balanceMinor, int accounts) {
        if (balanceMinor < 0L || balanceMinor > MAX_BALANCE_MINOR || accounts < MIN_ACCOUNTS || accounts > MAX_ACCOUNTS) {
            throw new IllegalArgumentException("balanceMinor must be 0.." + MAX_BALANCE_MINOR + " and accounts "
                    + MIN_ACCOUNTS + ".." + MAX_ACCOUNTS);
        }
        fixture.reset(balanceMinor, accounts);
    }
}
