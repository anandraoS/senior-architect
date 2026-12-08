package com.senior.parcelpath.mvc.config;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with unsafe or inconsistent settings. Lab-only options never work by accident: the flawed unbounded courier
 * wait needs {@code parcelpath.lab.enabled=true}. Messages name the property, never a secret value.
 */
@Component
public class StartupChecks implements InitializingBean {

    private final ParcelPathProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       bound {@code parcelpath.*} properties
     * @param environment used to read {@code server.port}
     */
    public StartupChecks(ParcelPathProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    void validate() {
        require(props.grpc() != null && props.tls() != null && props.courier() != null && props.deadline() != null
                && props.lab() != null, "the parcelpath.* settings are incomplete (see application.properties)");

        // Lab-only options need lab mode.
        if (props.lab().unboundedCourier() && !props.lab().enabled()) {
            throw new IllegalStateException("parcelpath.lab.unbounded-courier=true is a lab-only option and requires parcelpath.lab.enabled=true");
        }

        // Ports.
        Integer serverPort = environment.getProperty("server.port", Integer.class);
        if (serverPort != null) {
            requirePort("server.port", serverPort);
        }
        requirePort("parcelpath.grpc.port", props.grpc().port());
        requirePort("parcelpath.tls.port", props.tls().port());
        require(props.grpc().maxInboundMessageBytes() > 0, "parcelpath.grpc.max-inbound-message-bytes must be positive");

        // TLS.
        if (props.tls().enabled()) {
            String path = props.tls().keystorePath();
            require(path != null && !path.isBlank(), "parcelpath.tls.enabled=true requires parcelpath.tls.keystore-path");
            String password = props.tls().keystorePassword();
            require(password != null && !password.isEmpty(),
                    "parcelpath.tls.enabled=true requires parcelpath.tls.keystore-password (environment PB_TLS_KEYSTORE_PASSWORD)");
            boolean exists;
            try {
                exists = Files.isRegularFile(Path.of(path));
            } catch (InvalidPathException e) {
                exists = false;
            }
            require(exists, "parcelpath.tls.keystore-path does not point to an existing file (run scripts/tls-setup.sh)");
            String alias = props.tls().keyAlias();
            require(alias != null && !alias.isBlank(), "parcelpath.tls.key-alias must not be empty");
        }

        // Courier client.
        String baseUrl = props.courier().baseUrl();
        require(baseUrl != null && !baseUrl.isBlank(), "parcelpath.courier.base-url must not be empty");
        try {
            URI uri = URI.create(baseUrl.strip());
            require(uri.getHost() != null && ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())),
                    "parcelpath.courier.base-url must be an http or https URL with a host");
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("parcelpath.courier.base-url is not a valid URL");
        }
        require(props.courier().connectTimeoutMs() > 0, "parcelpath.courier.connect-timeout-ms must be positive");

        // Deadlines: 1 <= reserve < default <= max.
        long def = props.deadline().defaultMs();
        long max = props.deadline().maxMs();
        long reserve = props.deadline().reserveMs();
        require(def >= 1, "parcelpath.deadline.default-ms must be at least 1");
        require(def <= max, "parcelpath.deadline.default-ms must not exceed parcelpath.deadline.max-ms");
        require(reserve >= 0 && reserve < def, "parcelpath.deadline.reserve-ms must be at least 0 and below parcelpath.deadline.default-ms");
    }

    private static void requirePort(String name, int port) {
        require(port >= 0 && port <= 65535, name + " must be in 0..65535");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
