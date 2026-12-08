package com.senior.pocketbank.service;

import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with an unsafe or unsupported configuration (architectural role: startup guard in the service layer;
 * ADR-014). Messages name the property or the environment variable, never a value that could be a secret.
 * <ul>
 *   <li>{@code pocketbank.persistence} must be a known value, and the layered variant supports only {@code jdbc}
 *       (its declarative {@code @Transactional} service layer is tied to the JDBC transaction manager, ADR-003);</li>
 *   <li>{@code spring.datasource.password} must not be blank (it comes only from {@code PB_DB_PASSWORD});</li>
 *   <li>{@code server.address} must be a loopback address (a local lab).</li>
 * </ul>
 * The rules are a static function over a property lookup, so tests can run them with a hand-written environment; the
 * bean named {@code startupChecks} runs them once, before the schema initializer ({@code @DependsOn}).
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> KNOWN_PERSISTENCE = Set.of("jdbc", "memory");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final Environment environment;

    /**
     * Creates the guard.
     *
     * @param environment the Spring environment (properties are resolved, so {@code ${PB_DB_PASSWORD:}} is expanded)
     */
    public StartupChecks(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(key -> environment.getProperty(key));
    }

    /**
     * Runs every rule against a property lookup; the first violation throws.
     *
     * @param property returns the value of a property, or null when it is not set
     * @throws IllegalStateException with a clear message when the configuration is refused
     */
    public static void check(UnaryOperator<String> property) {
        String persistence = property.apply("pocketbank.persistence");
        require(persistence != null && !persistence.isBlank(),
                "pocketbank.persistence must be set; the layered variant supports only the value jdbc");
        require(KNOWN_PERSISTENCE.contains(persistence),
                "pocketbank.persistence has an unknown value; the known values are jdbc and memory, and the layered variant"
                        + " supports only jdbc");
        require(!"memory".equals(persistence),
                "the layered variant does not support pocketbank.persistence=memory: its @Transactional service layer is"
                        + " tied to the JDBC transaction manager (ADR-003); use pocketbank.persistence=jdbc or run the"
                        + " clean, hexagonal or onion variant");
        String password = property.apply("spring.datasource.password");
        require(password != null && !password.isBlank(),
                "the datasource password is blank: set the environment variable PB_DB_PASSWORD (bash scripts/db-up.sh"
                        + " generates it into .run/db-password)");
        require(isLoopback(property.apply("server.address")),
                "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
