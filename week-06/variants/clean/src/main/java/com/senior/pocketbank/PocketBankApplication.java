package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, variant CLEAN (Week 06): the account transfer built as concentric circles (entity, use case,
 * interface adapters, frameworks). HTTP on 127.0.0.1:20602. Role: application entry point, the only class in the root package.
 *
 * <p>This class only starts the container. Every collaborator is wired in {@code framework.config.WiringConfig}, so the two
 * inner rings never learn which web stack or which persistence runs around them. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --pocketbank.persistence=jdbc})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
