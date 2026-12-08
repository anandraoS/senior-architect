package com.senior.pocketbank.framework.config;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Framework ring: refuses to start with an unsafe or inconsistent configuration (ADR-014). Messages name the PROPERTY, never
 * a value that could be a secret.
 * <ul>
 *   <li>{@code pocketbank.persistence} must be {@code memory} or {@code jdbc};</li>
 *   <li>{@code jdbc} needs the database password (the environment variable {@code PB_DB_PASSWORD}, bound to
 *       {@code spring.datasource.password});</li>
 *   <li>{@code server.address} must be a loopback address: a local lab, nothing here is meant for the network.</li>
 * </ul>
 * The beans that consume the settings are {@code @DependsOn("startupChecks")} in {@link WiringConfig}, so a bad value is
 * reported here, with a clear message, before any of them fails with a lower-level exception. The rules themselves are the
 * static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> PERSISTENCE_VALUES = Set.of("memory", "jdbc");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PocketBankProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       the bound {@code pocketbank.*} properties
     * @param environment used to read the datasource password and {@code server.address}
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(props.persistence(), environment.getProperty("spring.datasource.password"),
                environment.getProperty("server.address"));
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param persistence        the value of {@code pocketbank.persistence}
     * @param datasourcePassword the value of {@code spring.datasource.password} (only its presence is examined)
     * @param serverAddress      the value of {@code server.address}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String persistence, String datasourcePassword, String serverAddress) {
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be memory or jdbc");
        if ("jdbc".equals(persistence)) {
            require(datasourcePassword != null && !datasourcePassword.isBlank(),
                    "pocketbank.persistence=jdbc needs the database password in the environment variable PB_DB_PASSWORD");
        }
        require(isLoopback(serverAddress), "server.address must be a loopback address (127.0.0.1): PocketBank is a local lab");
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
