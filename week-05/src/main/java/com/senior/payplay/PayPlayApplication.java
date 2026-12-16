package com.senior.payplay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * PayPlay (Week 05): a simulated payment gateway used as a design-pattern laboratory. Fictional shop, fictional providers,
 * no real payment network, no persistence. HTTP on 127.0.0.1:20501.
 *
 * <p>Principle shown: Indirection. This class only starts the container; every collaborator is wired in
 * {@code config.ServiceBeans} so the core never learns which concrete provider or engine it runs with.
 * GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class PayPlayApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --payplay.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(PayPlayApplication.class, args);
    }
}
