package com.senior.phonerush;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * PhoneRush: a fictional smartphone flash sale used to study inventory consistency, idempotency, connection pools and
 * Java 21 threading against a real PostgreSQL. Every shopper, SKU and amount is invented; payments are simulated.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PhoneRushApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhoneRushApplication.class, args);
    }
}
