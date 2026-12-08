package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The secure defaults, on a context with lab mode OFF (like Week 03's SecureDefaultsTest): the lab endpoints do not exist,
 * only {@code health} and {@code metrics} are exposed by the actuator, the server is bound to loopback and error bodies leak
 * nothing internal. Two further tests start an additional application context: one with an EMPTY courier token (events are
 * disabled, 503) and one that reads the packaged {@code application.properties} to check the loopback default. Own context,
 * closed after the class; the statistics are not reset because the lab endpoints are off.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_OFF,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class SecureDefaultsTest extends AbstractMvcTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    @Override
    protected boolean labEnabled() {
        return false;
    }

    @Test
    void labEndpointsAnswer404NotFoundWhenLabModeIsOff() {
        // Proves: brief 3.7: every method on /lab/** is 404 not_found without parcelpath.lab.enabled=true.
        Asserts.error(http.get("/lab/stats"), 404, "not_found");
        Asserts.error(http.get("/lab/stats?format=flat"), 404, "not_found");
        Asserts.error(http.get("/lab/config"), 404, "not_found");
        Asserts.error(http.post("/lab/reset", null, Map.of()), 404, "not_found");
        Asserts.error(http.post("/lab/stats/reset", null, Map.of()), 404, "not_found");
        Asserts.error(http.send("DELETE", "/lab/anything", null, Map.of()), 404, "not_found");
        // and the 404 did not reset anything
        assertEquals(1, Json.num(tracking("PP-000001"), "eventCount"));
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump, shutdown and the other sensitive endpoints are 404.
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
        Response shutdown = http.post("/actuator/shutdown", null, Map.of());
        assertTrue(shutdown.status() == 404 || shutdown.status() == 405, "shutdown must not exist: " + shutdown.status());
        // and the application is still serving
        assertEquals(200, http.get(trackingPath("PP-000001")).status());
    }

    @Test
    void healthShowsNoDetails() {
        // Proves: management.endpoint.health.show-details=never: the body is only the status.
        Response response = http.get("/actuator/health");
        assertEquals(200, response.status(), response.body());
        assertEquals("UP", Json.str(Json.tree(response.body()), "status"));
        assertFalse(response.bodyContains("components"), response.body());
        assertFalse(response.bodyContains("diskSpace"), response.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 in the running context (no external exposure of the lab and event surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void thePackagedDefaultIsLoopbackToo() {
        // Proves: the loopback binding is the default of application.properties, not only a test override: a second,
        // web-less context that does not override server.address reads 127.0.0.1 and has lab mode off and the TLS connector off.
        try (ConfigurableApplicationContext started = StandaloneApp.startWithPackagedDefaults(WebApplicationType.NONE,
                "parcelpath.courier-token=")) {
            assertEquals("127.0.0.1", started.getEnvironment().getProperty("server.address"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.lab.enabled"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.tls.enabled"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
        }
    }

    @Test
    void errorBodiesOfNineForcedErrorPathsLeakNothing() {
        // Proves: clients never see class names, packages, stack traces or SQL on nine forced error paths (not found, bad id,
        // bad limit, bad cursor, unknown path, wrong method, malformed JSON, missing token, bad deadline).
        Map<String, String> token = Map.of("X-Courier-Token", COURIER_TOKEN);
        List<Response> errors = List.of(
                http.get(trackingPath("PP-000101")),
                http.get(trackingPath("PP-1")),
                http.get(historyPath("PP-000050") + "?limit=abc"),
                http.get(historyPath("PP-000050") + "?cursor=garbage"),
                http.get("/no/such/path"),
                http.send("POST", trackingPath("PP-000001"), "{}", Map.of()),
                http.post(eventsPath("PP-000001"), "{\"eventId\":", token),
                http.post(eventsPath("PP-000001"), eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null), Map.of()),
                http.get(etaPath("PP-000050"), Map.of("X-Deadline-Ms", "abc")));
        assertEquals(9, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, "a client error: " + response.status() + " " + response.body());
            Asserts.noInternals(response);
        }
    }

    @Test
    void anEmptyCourierTokenDisablesCourierUpdatesWith503() {
        // Proves: brief 3.1: with parcelpath.courier-token empty the endpoint answers 503 courier_updates_disabled instead of
        // accepting any token (secure default: no token, no updates). A second, full web context is started for it.
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET,
                "parcelpath.courier-token=", "parcelpath.lab.enabled=false")) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.restPort(other));
            String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
            Asserts.error(otherHttp.post(eventsPath("PP-000001"), body, Map.of("X-Courier-Token", "anything-at-all")), 503,
                    "courier_updates_disabled");
            Asserts.error(otherHttp.post(eventsPath("PP-000001"), body, Map.of()), 503, "courier_updates_disabled");
            // reading still works
            assertEquals(200, otherHttp.get(trackingPath("PP-000001")).status());
        }
    }
}
