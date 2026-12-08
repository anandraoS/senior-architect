package com.senior.payplay.config;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.senior.payplay.provider.ProviderBlueprint;
import com.senior.payplay.provider.routing.RoutingMode;

/**
 * Refuses to start with unsafe or inconsistent settings (brief 3.8). Lab-only options never work by accident: the legacy
 * engine needs {@code payplay.lab.enabled=true}. Messages name the property, never a value that could be a secret.
 *
 * <p>The beans that consume the settings are declared {@code @DependsOn("startupChecks")} in {@link ServiceBeans}, so a bad
 * value is reported here, with a clear message, before any of them fails with a lower-level exception.
 */
@Component
public class StartupChecks implements InitializingBean {

    private static final int MIN_SECRET_LENGTH = 16;
    private static final Set<String> ENGINES = Set.of("refactored", "legacy");
    private static final Pattern IPV4_LOOPBACK = Pattern.compile("^127\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}$");
    private static final Set<String> NAMED_LOOPBACK = Set.of("localhost", "::1", "[::1]", "0:0:0:0:0:0:0:1");

    private final PayPlayProperties props;
    private final Environment environment;
    private final Set<String> availableProviders;

    /**
     * Creates the check.
     *
     * @param props      bound {@code payplay.*} properties
     * @param environment used to read {@code server.address} and {@code server.port}
     * @param blueprints the provider blueprints found by component scan (the names a provider list may use)
     */
    public StartupChecks(PayPlayProperties props, Environment environment, List<ProviderBlueprint> blueprints) {
        this.props = props;
        this.environment = environment;
        Set<String> names = new TreeSet<>();
        for (ProviderBlueprint blueprint : blueprints) {
            names.add(blueprint.name());
        }
        this.availableProviders = names;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    /** Runs every rule; the first violation throws an {@link IllegalStateException}. */
    void validate() {
        require(props.providers() != null && props.provider() != null && props.idempotency() != null
                && props.reconcile() != null && props.lab() != null, "the payplay.* settings are incomplete (see application.properties)");

        // Secrets: lengths only, values are never part of a message.
        String secret = props.webhookSecret();
        require(secret != null && !secret.isBlank(),
                "payplay.webhook-secret must be set (environment PAYPLAY_WEBHOOK_SECRET)");
        require(secret.length() >= MIN_SECRET_LENGTH,
                "payplay.webhook-secret must be at least " + MIN_SECRET_LENGTH + " characters");
        String admin = props.adminToken();
        if (admin != null && !admin.isBlank()) {
            require(admin.length() >= MIN_SECRET_LENGTH,
                    "payplay.admin-token must be at least " + MIN_SECRET_LENGTH + " characters when it is set");
        }

        // Engine and lab mode.
        String engine = props.engine();
        require(engine != null && ENGINES.contains(engine), "payplay.engine must be refactored or legacy");
        if ("legacy".equals(engine)) {
            require(props.lab().enabled(), "payplay.engine=legacy is a lab-only option and requires payplay.lab.enabled=true");
        }

        // Routing.
        require(props.routing() != null && RoutingMode.parse(props.routing()).isPresent(),
                "payplay.routing must be BY_METHOD, FAILOVER or LOWEST_FEE");

        // Providers.
        List<String> enabled = props.providers().enabled();
        require(enabled != null && !enabled.isEmpty(), "payplay.providers.enabled must list at least one provider");
        Set<String> seen = new HashSet<>();
        for (String name : enabled) {
            require(name != null && !name.isBlank(), "payplay.providers.enabled must not contain an empty name");
            require(availableProviders.contains(name),
                    "payplay.providers.enabled contains a provider that is not available; available: " + availableProviders);
            require(seen.add(name), "payplay.providers.enabled must not list a provider twice");
        }

        // Ranges.
        require(props.provider().timeoutMs() >= 1 && props.provider().timeoutMs() <= 10_000,
                "payplay.provider.timeout-ms must be in 1..10000");
        require(props.idempotency().waitMs() >= 100 && props.idempotency().waitMs() <= 30_000,
                "payplay.idempotency.wait-ms must be in 100..30000");
        require(props.reconcile().minAgeMs() >= 0 && props.reconcile().minAgeMs() <= 3_600_000,
                "payplay.reconcile.min-age-ms must be in 0..3600000");

        // Network exposure: loopback only.
        String address = environment.getProperty("server.address");
        require(isLoopback(address), "server.address must be a loopback address (127.0.0.1): PayPlay is a local lab");
        Integer port = environment.getProperty("server.port", Integer.class);
        if (port != null) {
            require(port >= 0 && port <= 65535, "server.port must be in 0..65535");
        }
    }

    /** True for 127.x.x.x, localhost and the IPv6 loopback; a missing address (bind to all interfaces) is refused. */
    static boolean isLoopback(String address) {
        if (address == null) {
            return false;
        }
        String value = address.strip().toLowerCase(java.util.Locale.ROOT);
        return NAMED_LOOPBACK.contains(value) || IPV4_LOOPBACK.matcher(value).matches();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
