package com.senior.pocketbank.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Infrastructure (configuration adapter): typed view of the {@code pocketbank.*} properties. Defaults live in
 * {@code application.properties}; cross-field rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence {@code jdbc} or {@code memory}
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**}
     */
    public record Lab(boolean enabled) {
    }

    /**
     * Whether lab mode is on (a missing {@code lab} block means off).
     *
     * @return true when {@code pocketbank.lab.enabled=true}
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
