package com.senior.coinledger.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Composition root (config): refuses to start with an unsafe or inconsistent configuration; Spring Boot then exits non-zero.
 * Messages name the PROPERTY (or the environment variable) and never a value. The refusals (brief section 4.5), in this order:
 * <ul>
 *   <li>{@code coinledger.storage} other than {@code memory} or {@code jdbc};</li>
 *   <li>{@code coinledger.projection.mode} other than {@code auto} or {@code manual};</li>
 *   <li>{@code coinledger.projection.poll-ms} outside 10..5000, {@code coinledger.projection.batch} outside 1..1000,
 *       {@code coinledger.snapshot.every} outside 0..1000, or any of them not a number;</li>
 *   <li>{@code server.address} other than {@code 127.0.0.1} (a missing value would bind every interface and is refused too);</li>
 *   <li>storage {@code jdbc} with an empty database password (the message names the environment variable
 *       {@code CL_DB_PASSWORD}), or with a URL that is not {@code jdbc:postgresql://127.0.0.1:<port>/<db>[?...]} or
 *       {@code jdbc:postgresql://localhost:<port>/<db>[?...]} (loopback only, port 1..65535, no user info, no credentials in the
 *       query).</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 *
 * <p>WHY a {@link BeanFactoryPostProcessor}: it runs after the bean definitions are loaded and BEFORE the first singleton is
 * created. A plain bean would be created in registration order, after the adapters and services: with
 * {@code coinledger.storage=bogus} neither adapter set exists, and the wiring of the first service would fail with an anonymous
 * "no qualifying bean" error before the refusal that names the property was ever reached. The values are read from the
 * {@link Environment} (the same property sources and relaxed names that the binder and {@code @ConditionalOnProperty} use), so
 * no other bean is needed yet.
 */
@Component
public class StartupChecks implements BeanFactoryPostProcessor, EnvironmentAware {

    private static final Set<String> STORAGE_MODES = Set.of("memory", "jdbc");
    private static final Set<String> PROJECTION_MODES = Set.of("auto", "manual");
    private static final Pattern DATABASE_PATH = Pattern.compile("^/[A-Za-z0-9_.-]+$");

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        check(environment.getProperty("coinledger.storage"),
                environment.getProperty("coinledger.projection.mode"),
                environment.getProperty("coinledger.projection.poll-ms"),
                environment.getProperty("coinledger.projection.batch"),
                environment.getProperty("coinledger.snapshot.every"),
                environment.getProperty("server.address"),
                environment.getProperty("coinledger.db.password"),
                environment.getProperty("coinledger.db.url"));
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param storage       the value of {@code coinledger.storage}
     * @param projectionMode the value of {@code coinledger.projection.mode}
     * @param pollMs        the raw value of {@code coinledger.projection.poll-ms}
     * @param batch         the raw value of {@code coinledger.projection.batch}
     * @param snapshotEvery the raw value of {@code coinledger.snapshot.every}
     * @param serverAddress the value of {@code server.address}
     * @param dbPassword    the value of {@code coinledger.db.password} (only its presence is examined, it is never echoed)
     * @param dbUrl         the value of {@code coinledger.db.url}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String storage, String projectionMode, String pollMs, String batch, String snapshotEvery,
                             String serverAddress, String dbPassword, String dbUrl) {
        require(storage != null && STORAGE_MODES.contains(storage), "coinledger.storage must be memory or jdbc");
        require(projectionMode != null && PROJECTION_MODES.contains(projectionMode),
                "coinledger.projection.mode must be auto or manual");
        require(inRange(pollMs, 10, 5000), "coinledger.projection.poll-ms must be a number between 10 and 5000");
        require(inRange(batch, 1, 1000), "coinledger.projection.batch must be a number between 1 and 1000");
        require(inRange(snapshotEvery, 0, 1000), "coinledger.snapshot.every must be a number between 0 and 1000");
        require("127.0.0.1".equals(serverAddress), "server.address must be 127.0.0.1: CoinLedger is a local lab");
        if ("jdbc".equals(storage)) {
            require(dbPassword != null && !dbPassword.isBlank(),
                    "coinledger.storage=jdbc needs the database password in the environment variable CL_DB_PASSWORD");
            require(isLoopbackJdbcUrl(dbUrl),
                    "coinledger.db.url must be jdbc:postgresql://127.0.0.1:<port>/<database> or "
                            + "jdbc:postgresql://localhost:<port>/<database> (loopback only, no credentials in the URL)");
        }
    }

    /**
     * Tells whether a JDBC URL is a loopback PostgreSQL URL: prefix {@code jdbc:postgresql:}, host {@code 127.0.0.1} or
     * {@code localhost}, an explicit port 1..65535, a single simple database name as the path, no user info, no fragment, and
     * no {@code user} or {@code password} parameter in the query. A comma separated multi-host URL has no single host and is
     * refused.
     *
     * @param url the candidate, may be null
     * @return true when acceptable
     */
    public static boolean isLoopbackJdbcUrl(String url) {
        String prefix = "jdbc:postgresql:";
        if (url == null || !url.startsWith(prefix)) {
            return false;
        }
        URI uri;
        try {
            uri = new URI("postgresql:" + url.substring(prefix.length()));
        } catch (URISyntaxException e) {
            return false;
        }
        String host = uri.getHost();
        String path = uri.getRawPath();
        boolean hostOk = host != null && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host));
        return hostOk
                && uri.getRawUserInfo() == null
                && uri.getPort() >= 1 && uri.getPort() <= 65_535
                && path != null && DATABASE_PATH.matcher(path).matches()
                && uri.getRawFragment() == null
                && !hasCredentialParameter(uri.getRawQuery());
    }

    private static boolean hasCredentialParameter(String rawQuery) {
        if (rawQuery == null) {
            return false;
        }
        for (String pair : rawQuery.split("&", -1)) {
            int equals = pair.indexOf('=');
            String name = (equals < 0 ? pair : pair.substring(0, equals)).strip().toLowerCase(Locale.ROOT);
            if ("user".equals(name) || "password".equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** True for a plain decimal integer (no sign, no spaces) within the range. */
    private static boolean inRange(String raw, int min, int max) {
        if (raw == null || !raw.matches("[0-9]{1,9}")) {
            return false;
        }
        int value = Integer.parseInt(raw);
        return value >= min && value <= max;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
