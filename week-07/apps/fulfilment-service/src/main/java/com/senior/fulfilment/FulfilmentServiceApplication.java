package com.senior.fulfilment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * OrderTown fulfilment service (Week 07), the EXTRACTED module: composition root and entry point. HTTP on 127.0.0.1:20703.
 * Role: application class, the only class in the root package. The service shares no code with the monolith (own shipment
 * rules, own strict JSON reader); the shared contract tests are what keeps the two copies honest. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class FulfilmentServiceApplication {

    /**
     * Starts the service.
     *
     * @param args command line arguments (for example {@code --fulfilment.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(FulfilmentServiceApplication.class, args);
    }
}
