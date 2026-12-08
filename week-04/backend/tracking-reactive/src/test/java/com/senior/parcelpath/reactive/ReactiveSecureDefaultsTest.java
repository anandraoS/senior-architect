package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.parcelpath.reactive.api.LabController;
import com.senior.parcelpath.reactive.api.LabDisabledController;
import com.senior.parcelpath.reactive.support.HttpSupport;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The secure defaults, on a context with lab mode OFF and NO courier token: lab endpoints do not exist, only {@code health}
 * and {@code metrics} are exposed by the actuator, the server is bound to loopback, error bodies leak nothing internal and the
 * courier update endpoint is disabled (503). The startup checks start extra web-less application contexts through
 * {@link SpringApplicationBuilder} and expect the flawed choices to be refused with an {@link IllegalStateException}. Own
 * context, closed after the class.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"parcelpath.lab.enabled=false", "parcelpath.courier-token="})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class ReactiveSecureDefaultsTest {

    private static final String VALID_EVENT =
            "{\"eventId\":\"evt-sec-0001\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}";

    @LocalServerPort
    private int port;

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    private HttpSupport http() {
        return new HttpSupport(port);
    }

    /**
     * Command-line arguments of a second, web-less application context. Every override is a {@code --key=value} argument,
     * which has the HIGHEST precedence: {@code SpringApplicationBuilder.properties(...)} would only set default properties
     * (lowest precedence) and {@code application.properties} would silently win, and so would its
     * {@code spring.main.web-application-type=reactive} over the builder's {@code web(NONE)}. Each key appears once.
     */
    private static String[] standaloneArguments(String... extra) {
        List<String> all = new ArrayList<>(List.of(
                "spring.main.banner-mode=off",
                "spring.main.web-application-type=none",
                "parcelpath.courier-token="));
        all.addAll(List.of(extra));
        String[] arguments = new String[all.size()];
        for (int i = 0; i < arguments.length; i++) {
            arguments[i] = "--" + all.get(i);
        }
        return arguments;
    }

    private static ConfigurableApplicationContext start(String... extra) {
        return new SpringApplicationBuilder(ParcelPathReactiveApplication.class)
                .web(WebApplicationType.NONE)
                .run(standaloneArguments(extra));
    }

    /** The IllegalStateException in the cause chain of a startup failure whose message contains the fragment. */
    private static IllegalStateException illegalState(Throwable failure, String fragment) {
        int depth = 0;
        for (Throwable t = failure; t != null && depth < 32; t = t.getCause(), depth++) {
            if (t instanceof IllegalStateException e && e.getMessage() != null
                    && e.getMessage().toLowerCase(Locale.ROOT).contains(fragment)) {
                return e;
            }
        }
        throw new AssertionError("no IllegalStateException mentioning '" + fragment + "' in the cause chain of " + failure, failure);
    }

    @Test
    void labEndpointsAre404ForEveryMethodWhenLabModeIsOff() {
        // Proves: with parcelpath.lab.enabled=false the whole /lab/** family is 404 not_found for GET, POST, PUT and DELETE
        // (LabDisabledController), exactly like any other unknown path.
        HttpSupport http = http();
        for (String path : List.of("/lab/stats", "/lab/stats?format=flat", "/lab/config", "/lab/nothing", "/lab")) {
            Response response = http.get(path);
            assertEquals(404, response.status(), "GET " + path + " -> " + response.body());
            assertEquals("not_found", response.errorCode(), response.body());
        }
        for (String path : List.of("/lab/reset", "/lab/stats/reset")) {
            Response response = http.post(path, "", Map.of());
            assertEquals(404, response.status(), "POST " + path + " -> " + response.body());
            assertEquals("not_found", response.errorCode(), response.body());
        }
        assertEquals(404, http.send("PUT", "/lab/config", "{}", Map.of()).status());
        assertEquals(404, http.send("DELETE", "/lab/stats", null, Map.of()).status());
    }

    @Test
    void theLabBeansDoNotExistWhenLabModeIsOff() {
        // Proves: the real LabController is absent and the 404 controller is present in this context.
        assertEquals(0, context.getBeansOfType(LabController.class).size());
        assertEquals(1, context.getBeansOfType(LabDisabledController.class).size());
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump and the other sensitive endpoints are 404.
        HttpSupport http = http();
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers", "shutdown")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }

    @Test
    void errorBodiesNeverContainJavaOrFrameworkInternals() {
        // Proves: eight forced failures answer the 3-key contract body without class names, packages or stack traces.
        HttpSupport http = http();
        List<Response> errors = List.of(
                http.get("/api/v1/parcels/PP-00000A/tracking"),
                http.get("/api/v1/parcels/PP-999999/tracking"),
                http.get("/api/v1/parcels/PP-000001/history?limit=abc"),
                http.get("/api/v1/parcels/PP-000001/history?cursor=zzz"),
                http.get("/no/such/path"),
                http.send("DELETE", "/api/v1/parcels/PP-000001/tracking", null, Map.of()),
                http.get("/api/v1/parcels/PP-000050/eta", Map.of("X-Deadline-Ms", "abc")),
                http.post("/api/v1/parcels/PP-000001/events", "{\"eventId\":", Map.of("X-Courier-Token", "irrelevant")));
        assertEquals(8, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400, "an error status: " + response.status() + " " + response.body());
            assertEquals(3, response.json().size(), "exactly status, error and message: " + response.body());
            for (String forbidden : List.of("Exception", "java.", "javax.", "jakarta.", "org.springframework", "reactor", "netty",
                    "com.senior", "\tat ", "at com.", "stackTrace", "trace", "Caused by")) {
                assertFalse(response.bodyContains(forbidden), "error body leaks '" + forbidden + "': " + response.body());
            }
        }
    }

    @Test
    void anEmptyCourierTokenDisablesCourierUpdates() {
        // Proves: with no token configured POST .../events is 503 courier_updates_disabled for everyone, with or without a
        // token header (even a non-empty one), and even for an invalid id (the authorisation check is first).
        HttpSupport http = http();
        for (Map<String, String> headers : List.<Map<String, String>>of(Map.of(), Map.of("X-Courier-Token", "anything-at-all"))) {
            Response response = http.post("/api/v1/parcels/PP-000001/events", VALID_EVENT, headers);
            assertEquals(503, response.status(), response.body());
            assertEquals("courier_updates_disabled", response.errorCode(), response.body());
        }
        Response badId = http.post("/api/v1/parcels/BAD-ID/events", VALID_EVENT, Map.of("X-Courier-Token", "anything-at-all"));
        assertEquals(503, badId.status(), badId.body());
        assertEquals("courier_updates_disabled", badId.errorCode(), badId.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 (no external exposure of the API and of the lab surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void unboundedCourierWithoutLabModeFailsStartup() {
        // Proves: parcelpath.lab.unbounded-courier=true (the flawed baseline without a courier timeout) is refused while
        // lab mode is off.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("parcelpath.lab.enabled=false", "parcelpath.lab.unbounded-courier=true").close());
        assertNotNull(illegalState(failure, "lab"));
    }

    @Test
    void theSameFlawedBaselineStartsWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only; with lab on the same property is accepted and really reaches the
        // application (the effective values are read back from the environment of the extra context).
        ConfigurableApplicationContext started = start("parcelpath.lab.enabled=true", "parcelpath.lab.unbounded-courier=true");
        try {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.enabled"));
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
            assertEquals(1, started.getBeansOfType(LabController.class).size());
        } finally {
            started.close();
        }
    }

    @Test
    void anOutOfRangeDeadlineSettingFailsStartup() {
        // Proves: the ranges are validated at startup: a default budget above the maximum is refused.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("parcelpath.lab.enabled=false", "parcelpath.deadline.default-ms=6000").close());
        assertNotNull(illegalState(failure, "deadline"));
    }
}
