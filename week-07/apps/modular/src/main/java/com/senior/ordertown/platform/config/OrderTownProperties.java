package com.senior.ordertown.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Composition root (config): typed view of the {@code ordertown.*} properties that the PLATFORM needs (the lab switch and the
 * fulfilment settings it reports and validates). Defaults live in {@code application.properties}; the records only describe
 * the shape, and every cross-field rule is enforced by {@link StartupChecks}. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class. Modules never read this class (a module must not depend on the
 * platform); the fulfilment module reads its own settings from the same property names.
 *
 * @param lab        the lab switch
 * @param fulfilment the fulfilment settings
 */
@ConfigurationProperties("ordertown")
public record OrderTownProperties(Lab lab, Fulfilment fulfilment) {

    /**
     * The lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (guarded, loopback only)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * The fulfilment settings; the timeouts are boxed so that a missing value can be refused instead of read as 0.
     *
     * @param mode             {@code in-process} or {@code remote}
     * @param url              the base URL of the fulfilment service (used in remote mode)
     * @param connectTimeoutMs the connect timeout in milliseconds
     * @param readTimeoutMs    the request timeout in milliseconds
     */
    public record Fulfilment(String mode, String url, Integer connectTimeoutMs, Integer readTimeoutMs) {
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
     * Returns the fulfilment mode for reporting.
     *
     * @return the configured mode, {@code in-process} when absent (StartupChecks refuses an absent value before this matters)
     */
    public String fulfilmentMode() {
        return fulfilment == null || fulfilment.mode() == null ? "in-process" : fulfilment.mode();
    }
}
