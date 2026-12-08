package com.senior.pocketbank.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code pocketbank.*} properties (architectural role: configuration of the config package). Defaults
 * live here for the case that a property is absent (the compact constructor), and in {@code application.properties}.
 * The cross-field rules (the layered variant supports only jdbc, the password must not be blank, loopback only) are
 * enforced by the service layer's {@code StartupChecks}, which reads the raw properties. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence {@code jdbc} (the only value the layered variant accepts) or {@code memory} (refused at startup)
 * @param lab         lab switch
 */
@ConfigurationProperties("pocketbank")
public record PocketBankProperties(String persistence, Lab lab) {

    /** Default persistence of this variant. */
    public static final String DEFAULT_PERSISTENCE = "jdbc";

    /** Applies the defaults for absent properties. */
    public PocketBankProperties {
        if (persistence == null) {
            persistence = DEFAULT_PERSISTENCE;
        }
        if (lab == null) {
            lab = new Lab(false);
        }
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (default false)
     */
    public record Lab(boolean enabled) {
    }
}
