package com.senior.payplay.support;

import com.senior.payplay.PayPlayApplication;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts an additional application context from a test, for the cases that need a different configuration than the shared
 * test context (refused startups, an empty admin token, the packaged defaults).
 *
 * <p>Every override is a {@code --key=value} command-line argument, which has the HIGHEST precedence:
 * {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest precedence), so
 * {@code application.properties} would silently win and a flawed choice would never reach the check. Each key appears once
 * (two arguments with the same name are joined into one comma separated value), therefore the overrides are merged into a map
 * first. The caller must close the returned context.
 */
public final class StandaloneApp {

    private StandaloneApp() {
    }

    /**
     * Test defaults plus {@code overrides} ({@code "key=value"}): no banner, ephemeral port, loopback, lab mode off, and the
     * per-JVM random secrets of {@link AbstractPayPlayTest}.
     *
     * @param type      the web application type
     * @param overrides {@code key=value} overrides (a value may be empty)
     * @return the started context
     */
    public static ConfigurableApplicationContext start(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("server.address", "127.0.0.1");
        args.put("payplay.lab.enabled", "false");
        args.put("payplay.webhook-secret", AbstractPayPlayTest.WEBHOOK_SECRET);
        args.put("payplay.admin-token", AbstractPayPlayTest.ADMIN_TOKEN);
        return run(type, args, overrides);
    }

    /** The port the started web context is bound to. */
    public static int port(ConfigurableApplicationContext context) {
        Integer port = context.getEnvironment().getProperty("local.server.port", Integer.class);
        if (port == null) {
            throw new IllegalStateException("local.server.port is not set: the web server did not start");
        }
        return port;
    }

    private static ConfigurableApplicationContext run(WebApplicationType type, Map<String, String> args, String[] overrides) {
        for (String override : overrides) {
            int eq = override.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("override must be key=value: " + override);
            }
            args.put(override.substring(0, eq), override.substring(eq + 1));
        }
        String[] commandLine = new String[args.size()];
        int i = 0;
        for (Map.Entry<String, String> entry : args.entrySet()) {
            commandLine[i++] = "--" + entry.getKey() + "=" + entry.getValue();
        }
        return new SpringApplicationBuilder(PayPlayApplication.class).web(type).run(commandLine);
    }
}
