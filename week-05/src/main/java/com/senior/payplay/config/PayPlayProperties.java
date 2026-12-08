package com.senior.payplay.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code payplay.*} properties (brief 3.8). Defaults live in {@code application.properties}; the nested
 * records only describe the shape. Cross-field rules (engine needs lab mode, ranges, loopback, secret length) are enforced by
 * {@link StartupChecks}. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param engine        {@code refactored} or {@code legacy}
 * @param routing       initial routing mode name
 * @param providers     enabled provider names
 * @param provider      per-provider-call settings
 * @param idempotency   idempotency settings
 * @param reconcile     reconciliation settings
 * @param webhookSecret HMAC key of the simulated provider callbacks; never logged
 * @param adminToken    token of the reconciliation endpoint (blank: endpoint disabled); never logged
 * @param lab           lab switch
 */
@ConfigurationProperties("payplay")
public record PayPlayProperties(String engine, String routing, Providers providers, Provider provider,
                                Idempotency idempotency, Reconcile reconcile, String webhookSecret, String adminToken,
                                Lab lab) {

    /**
     * Provider list.
     *
     * @param enabled names of the providers registered at start
     */
    public record Providers(List<String> enabled) {
    }

    /**
     * Provider call settings.
     *
     * @param timeoutMs budget of one provider call in milliseconds
     */
    public record Provider(long timeoutMs) {
    }

    /**
     * Idempotency settings.
     *
     * @param waitMs how long a duplicate request waits for the first one
     */
    public record Idempotency(long waitMs) {
    }

    /**
     * Reconciliation settings.
     *
     * @param minAgeMs minimum age of a PENDING or UNKNOWN payment before it is examined
     */
    public record Reconcile(long minAgeMs) {
    }

    /**
     * Lab switch.
     *
     * @param enabled true exposes {@code /lab/**} and allows the legacy engine
     */
    public record Lab(boolean enabled) {
    }

    /** Masks both secrets so that logging the whole properties object can never leak them. */
    @Override
    public String toString() {
        return "PayPlayProperties[engine=" + engine + ", routing=" + routing + ", providers=" + providers
                + ", provider=" + provider + ", idempotency=" + idempotency + ", reconcile=" + reconcile
                + ", webhookSecret=***, adminToken=***, lab=" + lab + "]";
    }
}
