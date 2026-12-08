package com.senior.pocketbank.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code pocketbank.*} properties (composition-root concern: the application core never sees
 * configuration). Defaults live in {@code application.properties}; cross-field rules are enforced by {@link StartupChecks}.
 *
 * @param persistence {@code memory} or {@code jdbc} (anything else is refused at startup)
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /** Fills absent values with the safe defaults (memory, lab off). */
    public PocketBankProperties {
        if (persistence == null || persistence.isBlank()) {
            persistence = "memory";
        }
        if (lab == null) {
            lab = new Lab(false);
        }
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**}
     */
    public record Lab(boolean enabled) {
    }
}
