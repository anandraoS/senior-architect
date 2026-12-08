package com.senior.parcelpath.mvc.support;

import com.senior.parcelpath.mvc.ParcelPathMvcApplication;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts an additional application context from a test, for the cases that need a different configuration than the shared
 * test context (empty courier token, refused startup, a courier on a closed port).
 *
 * <p>Every override is a {@code --key=value} command-line argument, which has the HIGHEST precedence:
 * {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest precedence), so
 * {@code application.properties} would silently win and a flawed choice would never reach the check. Each key appears once
 * (two arguments with the same name are joined into one comma separated value), therefore the overrides are merged into a
 * map first. The caller must close the returned context.
 */
public final class StandaloneApp {

    private StandaloneApp() {
    }

    /**
     * Test defaults plus {@code overrides} ({@code "key=value"}): no banner, port 0, loopback, gRPC on an ephemeral port,
     * platform threads and the test courier token.
     */
    public static ConfigurableApplicationContext start(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("server.address", "127.0.0.1");
        args.put("parcelpath.grpc.port", "0");
        args.put("spring.threads.virtual.enabled", "false");
        args.put("parcelpath.courier-token", AbstractMvcTest.COURIER_TOKEN);
        return run(type, args, overrides);
    }

    /**
     * Like {@link #start} but WITHOUT the loopback and token overrides, so the values of the packaged
     * {@code application.properties} are what the context sees (only the port is made ephemeral).
     */
    public static ConfigurableApplicationContext startWithPackagedDefaults(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("parcelpath.grpc.port", "0");
        return run(type, args, overrides);
    }

    /** The REST port the started web context is bound to. */
    public static int restPort(ConfigurableApplicationContext context) {
        return context.getBean(RuntimeInfo.class).restPort();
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
        return new SpringApplicationBuilder(ParcelPathMvcApplication.class).web(type).run(commandLine);
    }
}
