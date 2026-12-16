package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, variant LAYERED (Week 06): classic n-tier, web calls service calls repository, the
 * transaction is declarative ({@code @Transactional} on the service layer). HTTP on 127.0.0.1:20601, PostgreSQL only.
 *
 * <p>Architectural role: application entry point and the only class in the root package. Component scanning from here
 * finds the four layer packages {@code web}, {@code service}, {@code repository} and {@code config}; {@code model}
 * holds passive data and exceptions. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --pocketbank.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
