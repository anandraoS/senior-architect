package com.senior.coinledger.crud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Role: application entry point of the CoinLedger CRUD BASELINE (Week 08, port 20802): the same HTTP contract as the
 * event-sourced app, implemented as one mutable balance and one mutable transaction list per member, in memory only.
 *
 * <p>BASELINE FLAW: this app is deliberately flawed (no idempotency, no version check, mutable history, no time travel) and
 * the flaws are pinned by {@code CrudFlawTest}; they must never be "fixed". Component scanning wires the whole tree.
 * GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class CrudApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --coinledger.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(CrudApplication.class, args);
    }
}
