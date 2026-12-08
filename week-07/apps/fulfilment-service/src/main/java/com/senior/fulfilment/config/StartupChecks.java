package com.senior.fulfilment.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Configuration: refuses to start with an unsafe or inconsistent setting. Messages name the PROPERTY, never its value.
 * <ul>
 *   <li>{@code server.address} must be exactly {@code 127.0.0.1}: a local lab, the unauthenticated service is never meant
 *       for a network (a missing address would bind every interface and is refused too);</li>
 *   <li>{@code fulfilment.lab.slow-ms} must be within 100..30000: a smaller value is not a measurable delay, a larger one
 *       would park request threads for minutes.</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit. The refusal is an
 * {@link IllegalStateException}; Spring Boot then exits non-zero.
 */
@Component
public class StartupChecks implements InitializingBean {

    /** The only accepted bind address. */
    public static final String REQUIRED_ADDRESS = "127.0.0.1";
    /** Smallest accepted SLOW delay in milliseconds. */
    public static final int MIN_SLOW_MS = 100;
    /** Largest accepted SLOW delay in milliseconds. */
    public static final int MAX_SLOW_MS = 30_000;

    private final FulfilmentProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       the bound {@code fulfilment.*} properties
     * @param environment used to read {@code server.address}
     */
    public StartupChecks(FulfilmentProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(environment.getProperty("server.address"), props.slowMs());
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param serverAddress the value of {@code server.address}, may be null
     * @param slowMs        the value of {@code fulfilment.lab.slow-ms}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String serverAddress, int slowMs) {
        if (serverAddress == null || !REQUIRED_ADDRESS.equals(serverAddress.strip())) {
            throw new IllegalStateException("server.address must be 127.0.0.1: the fulfilment service is a local lab");
        }
        if (slowMs < MIN_SLOW_MS || slowMs > MAX_SLOW_MS) {
            throw new IllegalStateException("fulfilment.lab.slow-ms must be between " + MIN_SLOW_MS + " and " + MAX_SLOW_MS);
        }
    }
}
