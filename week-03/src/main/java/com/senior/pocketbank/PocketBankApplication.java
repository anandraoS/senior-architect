package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank: a fictional retail bank used to study money transfers, an immutable ledger, locking strategies, isolation levels,
 * retry and idempotency against a real PostgreSQL (and, as a variant, a MongoDB replica set). Every account, holder and amount
 * is invented; all money is simulated. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
