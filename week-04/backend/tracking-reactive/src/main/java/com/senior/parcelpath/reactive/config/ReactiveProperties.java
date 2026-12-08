package com.senior.parcelpath.reactive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code parcelpath.*} properties of the WebFlux runtime (the same keys as tracking-mvc minus grpc and tls).
 * Defaults live in {@code application.properties}; ranges are validated by {@link StartupChecks}. Registered through
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param courier      base URL and connect timeout of the courier simulator
 * @param deadline     default, maximum and reserve of the ETA timeout budget
 * @param courierToken shared secret of {@code POST .../events}; empty means the endpoint is disabled (503)
 * @param lab          lab endpoints and the flawed unbounded-courier baseline
 */
@ConfigurationProperties(prefix = "parcelpath")
public record ReactiveProperties(Courier courier, Deadline deadline, String courierToken, Lab lab) {

    /**
     * Courier dependency.
     *
     * @param baseUrl          base URL, for example {@code http://127.0.0.1:20405}
     * @param connectTimeoutMs Netty connect timeout of the WebClient connector
     */
    public record Courier(String baseUrl, int connectTimeoutMs) {
    }

    /**
     * Timeout budget settings (brief 3.4).
     *
     * @param defaultMs budget when {@code X-Deadline-Ms} is absent
     * @param maxMs     largest accepted {@code X-Deadline-Ms}
     * @param reserveMs milliseconds kept back for the answer after the courier call
     */
    public record Deadline(long defaultMs, long maxMs, long reserveMs) {
    }

    /**
     * Lab switches.
     *
     * @param enabled          lab endpoints exist only when true
     * @param unboundedCourier flawed baseline: the courier call has no timeout (needs lab mode)
     */
    public record Lab(boolean enabled, boolean unboundedCourier) {
    }

    /** Token configured (non-blank)? Never exposes the value. */
    public boolean tokenConfigured() {
        return courierToken != null && !courierToken.isEmpty();
    }

    /** Masks the token so that logging the whole record can never leak it. */
    @Override
    public String toString() {
        return "ReactiveProperties[courier=" + courier + ", deadline=" + deadline + ", courierToken=***, lab=" + lab + "]";
    }
}
