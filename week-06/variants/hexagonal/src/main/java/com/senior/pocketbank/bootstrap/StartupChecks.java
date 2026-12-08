package com.senior.pocketbank.bootstrap;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start with an unsafe or inconsistent configuration: an unknown {@code pocketbank.persistence} value,
 * {@code jdbc} without a configured database password, a non-loopback bind address. Messages name the property and never
 * contain a value that could be a secret. The beans of the composition root are {@code @DependsOn("startupChecks")}, so a
 * bad value is reported here, with a clear message, before a lower-level failure can hide it. The rules are in the static
 * {@link #check} so a plain test can run them without Spring.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final Set<String> PERSISTENCE_VALUES = Set.of("jdbc", "memory");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PocketBankProperties props;
    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param props       bound {@code pocketbank.*} properties
     * @param environment source of {@code server.address} and the datasource password
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(props.persistence(), environment.getProperty("server.address"),
                environment.getProperty("spring.datasource.password"));
    }

    /**
     * Runs every rule; the first violation throws an {@link IllegalStateException}.
     *
     * @param persistence    the {@code pocketbank.persistence} value
     * @param serverAddress  the {@code server.address} value, null when absent
     * @param dbPassword     the datasource password, null or blank when not configured (never echoed)
     */
    static void check(String persistence, String serverAddress, String dbPassword) {
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be jdbc or memory");
        if ("jdbc".equals(persistence)) {
            require(dbPassword != null && !dbPassword.isBlank(),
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
