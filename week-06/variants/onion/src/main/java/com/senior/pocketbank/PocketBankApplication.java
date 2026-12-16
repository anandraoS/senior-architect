package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PocketBank Architecture Lab, ONION variant (port 20604). GENERATED / NOT EXECUTED.
 *
 * <p>This class is the only class in the root package and belongs to no ring: it only starts the container. Component
 * scanning below it finds the outer rings (infrastructure); the inner rings ({@code core}, {@code application}) carry no
 * framework annotation at all and are created by {@code infrastructure.config.AppConfig}.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class PocketBankApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --pocketbank.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PocketBankApplication.class, args);
    }
}
