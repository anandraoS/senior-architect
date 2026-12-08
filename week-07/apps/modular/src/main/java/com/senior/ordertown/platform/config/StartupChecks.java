package com.senior.ordertown.platform.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Composition root (config): refuses to start with an unsafe or inconsistent configuration. Spring Boot then exits non-zero.
 * Messages name the PROPERTY and never a value. The refusals (brief section 4.4):
 * <ul>
 *   <li>{@code ordertown.fulfilment.mode} other than {@code in-process} or {@code remote};</li>
 *   <li>mode {@code remote} without {@code ordertown.fulfilment.url}, or a URL that is not {@code http://127.0.0.1:<port>} or
 *       {@code http://localhost:<port>} (no user info, no path beyond {@code /}, no query or fragment, port 1..65535): the
 *       monolith never calls out to a non-loopback address;</li>
 *   <li>a connect or read timeout outside 100..10000 ms (or missing);</li>
 *   <li>{@code server.address} other than {@code 127.0.0.1} (a missing value would bind every interface and is refused too).</li>
 * </ul>
 * The rules are the static {@link #check} method, which needs no Spring and is tested with plain JUnit.
 *
 * <p>WHY a {@link BeanFactoryPostProcessor}: it runs after the bean definitions are loaded and BEFORE the first singleton is
 * created. A plain bean (for example an {@code InitializingBean}) would be created in registration order, i.e. after the
 * {@code billing} and {@code fulfilment} beans: with {@code ordertown.fulfilment.mode=bogus} no {@code FulfilmentPort} bean
 * exists, the wiring of the fulfilment subscriber would fail first with a generic "no qualifying bean" error, and the
 * refusal that names the property would never be reached. The values are read from the
 * {@link Environment} (the same property sources and relaxed names that the binder and {@code @ConditionalOnProperty} use),
 * so no other bean is needed yet.
 */
@Component
public class StartupChecks implements BeanFactoryPostProcessor, EnvironmentAware {

    private static final Set<String> MODES = Set.of("in-process", "remote");
    private static final int MIN_TIMEOUT_MS = 100;
    private static final int MAX_TIMEOUT_MS = 10_000;

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        check(environment.getProperty("ordertown.fulfilment.mode"), environment.getProperty("ordertown.fulfilment.url"),
                timeout("ordertown.fulfilment.connect-timeout-ms"), timeout("ordertown.fulfilment.read-timeout-ms"),
                environment.getProperty("server.address"));
    }

    /** Reads a timeout; a missing value stays null, a non-numeric one becomes -1 (refused by {@link #check}). */
    private Integer timeout(String key) {
        String raw = environment.getProperty(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(raw.strip());
        } catch (NumberFormatException e) {
            return Integer.valueOf(-1);
        }
    }

    /**
     * Runs every rule; the first violation throws.
     *
     * @param mode             the value of {@code ordertown.fulfilment.mode}
     * @param url              the value of {@code ordertown.fulfilment.url}
     * @param connectTimeoutMs the value of {@code ordertown.fulfilment.connect-timeout-ms}
     * @param readTimeoutMs    the value of {@code ordertown.fulfilment.read-timeout-ms}
     * @param serverAddress    the value of {@code server.address}
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String mode, String url, Integer connectTimeoutMs, Integer readTimeoutMs, String serverAddress) {
        require(mode != null && MODES.contains(mode), "ordertown.fulfilment.mode must be in-process or remote");
        if ("remote".equals(mode)) {
            require(url != null && !url.isBlank(), "ordertown.fulfilment.url is required when ordertown.fulfilment.mode=remote");
            require(isLoopbackHttpUrl(url),
                    "ordertown.fulfilment.url must be http://127.0.0.1:<port> or http://localhost:<port> "
                            + "(loopback only, no user info, no path)");
        }
        require(inRange(connectTimeoutMs), "ordertown.fulfilment.connect-timeout-ms must be between 100 and 10000");
        require(inRange(readTimeoutMs), "ordertown.fulfilment.read-timeout-ms must be between 100 and 10000");
        require("127.0.0.1".equals(serverAddress), "server.address must be 127.0.0.1: OrderTown is a local lab");
    }

    /**
     * Tells whether a URL is exactly a loopback HTTP base URL: scheme {@code http}, host {@code 127.0.0.1} or
     * {@code localhost}, an explicit port 1..65535, no user info, path empty or {@code /}, no query, no fragment.
     *
     * @param url the candidate, may be null
     * @return true when acceptable
     */
    static boolean isLoopbackHttpUrl(String url) {
        if (url == null) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return false;
        }
        String host = uri.getHost();
        String path = uri.getRawPath();
        return "http".equalsIgnoreCase(uri.getScheme())
                && host != null
                && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host))
                && uri.getRawUserInfo() == null
                && uri.getPort() >= 1 && uri.getPort() <= 65_535
                && (path == null || path.isEmpty() || "/".equals(path))
                && uri.getRawQuery() == null
                && uri.getRawFragment() == null;
    }

    private static boolean inRange(Integer timeout) {
        return timeout != null && timeout >= MIN_TIMEOUT_MS && timeout <= MAX_TIMEOUT_MS;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
