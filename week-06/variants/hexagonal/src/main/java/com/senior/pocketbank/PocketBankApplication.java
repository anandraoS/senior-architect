package com.senior.pocketbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the HEXAGONAL variant (ports and adapters) of the PocketBank Architecture Lab. It only starts the
 * container: every collaborator is wired in the {@code bootstrap} package (the composition root), so the application core
 * never learns which adapter or which transaction mechanism it runs with. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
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
