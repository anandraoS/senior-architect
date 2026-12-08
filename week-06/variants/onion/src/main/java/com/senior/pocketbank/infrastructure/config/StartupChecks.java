package com.senior.pocketbank.infrastructure.config;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Infrastructure (configuration adapter): refuses to start with unsafe or inconsistent settings (ADR-014). An unknown
 * {@code pocketbank.persistence} value, {@code jdbc} without a configured database password, and a bind address that is not
 * loopback all stop the start with a message that names the property and never a value that could be a secret.
 *
 * <p>The JDBC adapter beans are {@code @DependsOn("startupChecks")}, so a bad value is reported here before any lower-level
 * exception from a connection attempt.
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
     * @param environment used to read {@code spring.datasource.password} and {@code server.address}
     */
    public StartupChecks(PocketBankProperties props, Environment environment) {
        this.props = props;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    public void validate() {
        String persistence = props.persistence();
        require(persistence != null && PERSISTENCE_VALUES.contains(persistence),
                "pocketbank.persistence must be jdbc or memory");
        if ("jdbc".equals(persistence)) {
            String password = environment.getProperty("spring.datasource.password");
            require(password != null && !password.isBlank(),
                    "pocketbank.persistence=jdbc needs a database password: set the environment variable PB_DB_PASSWORD");
        }
        require(isLoopback(environment.getProperty("server.address")),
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
