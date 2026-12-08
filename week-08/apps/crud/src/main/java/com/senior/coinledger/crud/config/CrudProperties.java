package com.senior.coinledger.crud.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Role: typed view of the {@code coinledger.*} properties of the CRUD baseline (only the lab flag exists). The default lives in
 * {@code application.properties} ({@code false}); the nested record only describes the shape. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param lab the lab block ({@code coinledger.lab.*})
 */
@ConfigurationProperties("coinledger")
public record CrudProperties(Lab lab) {

    /**
     * Lab settings.
     *
     * @param enabled true exposes {@code /lab/**} (loopback Host and the {@code X-CoinLedger-Lab} header required)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent (the secure default)
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
