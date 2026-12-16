package com.senior.ordertown.baseline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OrderTown BASELINE (Week 07), port 20702: the same HTTP contract as the modular app, written the way a growing codebase
 * drifts. Role: application entry point (area {@code other}).
 *
 * <p>BASELINE FLAW: there are no modules. Packages are technical layers ({@code controller}, {@code service},
 * {@code repository}, {@code model}, {@code config}), every class may call every other, and component scanning wires the
 * whole tree. The modular app instead has five modules with a public API package and a private {@code internal} package per
 * module, and a rule-checked list of allowed dependencies. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
public class BaselineApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(BaselineApplication.class, args);
    }
}
