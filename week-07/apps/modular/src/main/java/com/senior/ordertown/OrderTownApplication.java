package com.senior.ordertown;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * OrderTown, the MODULAR MONOLITH (Week 07). Role: application entry point, the only class in the root package
 * (module rule of the brief, section 4.1).
 *
 * <p>The component scan covers the whole {@code com.senior.ordertown} tree: the five modules (catalog, inventory, ordering,
 * billing, fulfilment), the shared kernel and the composition root ({@code platform}). Nothing is wired by hand here: every
 * module contributes its own {@code @Component} classes and the platform collects what it needs through the shared-kernel
 * ports ({@code EventSubscriber}, {@code Resettable}). HTTP listens on 127.0.0.1:20701. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class OrderTownApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --ordertown.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(OrderTownApplication.class, args);
    }
}
