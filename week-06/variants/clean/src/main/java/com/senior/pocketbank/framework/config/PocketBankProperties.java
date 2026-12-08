package com.senior.pocketbank.framework.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Framework ring: typed view of the {@code pocketbank.*} properties. Defaults live in {@code application.properties}; the
 * nested record only describes the shape. Cross-field rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class. The properties {@code pocketbank.db.url} and
 * {@code pocketbank.db.user} are only placeholders for the datasource properties and are not bound here.
 *
 * @param persistence {@code memory} or {@code jdbc}: which gateway set the wiring creates
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (loopback only, no token)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
