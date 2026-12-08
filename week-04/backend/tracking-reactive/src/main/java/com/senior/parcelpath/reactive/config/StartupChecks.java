package com.senior.parcelpath.reactive.config;

import java.net.URI;
import java.util.logging.Logger;

import org.springframework.context.annotation.Configuration;

/**
 * Startup validation: a flawed or unbounded choice cannot be selected by accident, the application refuses to start
 * ({@link IllegalStateException}, thrown while this bean is constructed so that it happens before the web server starts).
 *
 * <ul>
 *   <li>{@code parcelpath.lab.unbounded-courier=true} (the flawed baseline without any courier timeout) needs
 *       {@code parcelpath.lab.enabled=true};</li>
 *   <li>the courier base URL must be an absolute http or https URL, the connect timeout 1..10000 ms;</li>
 *   <li>deadline: {@code 1 <= default <= max <= 60000} and {@code 0 <= reserve < max}.</li>
 * </ul>
 * The token value is never logged.
 */
@Configuration(proxyBeanMethods = false)
public class StartupChecks {

    private static final Logger LOG = Logger.getLogger(StartupChecks.class.getName());

    /** Validates the settings; the constructor throws, so a bad configuration stops the context. */
    public StartupChecks(ReactiveProperties props) {
        validate(props);
    }

    static void validate(ReactiveProperties props) {
        if (props.courier() == null || props.deadline() == null || props.lab() == null) {
            throw new IllegalStateException("parcelpath.courier.*, parcelpath.deadline.* and parcelpath.lab.* must be set "
                    + "(see application.properties)");
        }
        boolean lab = props.lab().enabled();
        if (props.lab().unboundedCourier() && !lab) {
            throw new IllegalStateException("parcelpath.lab.unbounded-courier=true is a flawed lab baseline (no courier "
                    + "timeout) and requires parcelpath.lab.enabled=true");
        }
        String baseUrl = props.courier().baseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException("parcelpath.courier.base-url must be set");
        }
        try {
            URI uri = URI.create(baseUrl);
            String scheme = uri.getScheme();
            if (uri.getHost() == null || scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
                throw new IllegalStateException("parcelpath.courier.base-url must be an absolute http or https URL");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("parcelpath.courier.base-url is not a valid URL");
        }
        int connect = props.courier().connectTimeoutMs();
        if (connect < 1 || connect > 10_000) {
            throw new IllegalStateException("parcelpath.courier.connect-timeout-ms must be 1..10000, was: " + connect);
        }
        ReactiveProperties.Deadline d = props.deadline();
        if (d.maxMs() < 1 || d.maxMs() > 60_000) {
            throw new IllegalStateException("parcelpath.deadline.max-ms must be 1..60000, was: " + d.maxMs());
        }
        if (d.defaultMs() < 1 || d.defaultMs() > d.maxMs()) {
            throw new IllegalStateException("parcelpath.deadline.default-ms must be 1..max-ms, was: " + d.defaultMs());
        }
        if (d.reserveMs() < 0 || d.reserveMs() >= d.maxMs()) {
            throw new IllegalStateException("parcelpath.deadline.reserve-ms must be 0..max-ms-1, was: " + d.reserveMs());
        }
        LOG.info("effective settings: runtime=reactive lab=" + lab + " unboundedCourier=" + props.lab().unboundedCourier()
                + " courierBaseUrl=" + baseUrl + " connectTimeoutMs=" + connect + " deadlineDefaultMs=" + d.defaultMs()
                + " deadlineMaxMs=" + d.maxMs() + " reserveMs=" + d.reserveMs() + " courierTokenConfigured="
                + props.tokenConfigured());
    }
}
