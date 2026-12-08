package com.senior.fulfilment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration: typed view of the {@code fulfilment.*} properties. Defaults live in {@code application.properties}; the
 * nested record only describes the shape. Range rules are enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param lab the lab block ({@code fulfilment.lab.*})
 */
@ConfigurationProperties("fulfilment")
public record FulfilmentProperties(Lab lab) {

    /** Fallback of {@link #slowMs()} when the property block is absent (the properties file always sets it). */
    public static final int DEFAULT_SLOW_MS = 4000;

    /**
     * Lab settings.
     *
     * @param enabled true exposes {@code /lab/**} (loopback Host and the {@code X-OrderTown-Lab} header required)
     * @param slowMs  delay of the lab mode SLOW in milliseconds ({@code fulfilment.lab.slow-ms})
     */
    public record Lab(boolean enabled, int slowMs) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }

    /**
     * The delay of the SLOW mode.
     *
     * @return milliseconds
     */
    public int slowMs() {
        return lab == null ? DEFAULT_SLOW_MS : lab.slowMs();
    }
}
