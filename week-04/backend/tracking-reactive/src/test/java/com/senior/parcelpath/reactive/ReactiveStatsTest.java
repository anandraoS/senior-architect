package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

import tools.jackson.databind.JsonNode;

/**
 * The lab statistics of the WebFlux runtime (brief 3.7): the JSON shape, the flat {@code path=value} format, the reset, the
 * fixture reset, the effective configuration, and the rule that lab and actuator calls are not counted.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveStatsTest extends AbstractReactiveTest {

    private static final String TRACKING = "/api/v1/parcels/" + PARCEL + "/tracking";

    @Test
    void theJsonShapeMatchesTheBrief() {
        // Proves: /lab/stats has the sections and keys of brief 3.7 with the reactive values (mode reactive, no virtual
        // threads, tomcatMaxThreads null, grpc.calls 0 and an empty grpc.byCode) and counts two 200 and one 404.
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(404, http.get("/api/v1/parcels/PP-999999/tracking").status());

        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));
        JsonNode json = response.json();

        JsonNode runtime = json.get("runtime");
        assertEquals("reactive", runtime.get("mode").asString());
        assertTrue(runtime.get("virtualThreads").isBoolean() && !runtime.get("virtualThreads").booleanValue(), response.body());
        assertNotNull(runtime.get("tomcatMaxThreads"), "tomcatMaxThreads must be present as null: " + response.body());
        assertTrue(runtime.get("tomcatMaxThreads").isNull(), response.body());
        assertEquals(1000, runtime.get("deadlineDefaultMs").intValue());
        assertFalse(runtime.get("unboundedCourier").booleanValue());

        JsonNode requests = json.get("requests");
        assertEquals(3, requests.get("total").intValue(), response.body());
        assertTrue(requests.get("maxInFlight").intValue() >= 1, response.body());
        assertEquals(2, requests.get("byStatus").get("200").intValue(), response.body());
        assertEquals(1, requests.get("byStatus").get("404").intValue(), response.body());
        assertTrue(requests.has("inFlight"), response.body());

        assertTrue(json.get("connections").get("distinctRemotePorts").intValue() >= 1, response.body());
        assertTrue(json.get("threads").get("distinctHandlerThreads").intValue() >= 1, response.body());
        assertEquals(0, json.get("threads").get("virtualHandlerThreads").intValue());

        JsonNode courier = json.get("courier");
        for (String key : new String[] {"calls", "ok", "timeouts", "unavailable", "cancelled"}) {
            assertNotNull(courier.get(key), "courier." + key + " must be present: " + response.body());
            assertEquals(0, courier.get(key).intValue(), "courier." + key);
        }
        JsonNode grpc = json.get("grpc");
        assertEquals(0, grpc.get("calls").intValue());
        assertTrue(grpc.get("byCode").isObject(), response.body());
        assertEquals(0, grpc.get("byCode").get("OK").intValue(), "same keys as tracking-mvc: " + response.body());
    }

    @Test
    void theFlatFormatIsOnePathValueLinePerNumberOrString() {
        // Proves: ?format=flat is text/plain with path=value lines (null written as empty, empty objects write no line);
        // an unknown format value is a 400 invalid_request.
        assertEquals(200, http.get(TRACKING).status());
        Response flat = http.get("/lab/stats?format=flat");
        assertEquals(200, flat.status(), flat.body());
        assertTrue(flat.header("Content-Type").startsWith("text/plain"), flat.header("Content-Type"));
        for (String line : flat.body().split("\n")) {
            assertTrue(line.matches("[A-Za-z0-9.]+=.*"), "not a path=value line: '" + line + "'");
        }
        Map<String, String> values = flatStats();
        assertEquals("reactive", values.get("runtime.mode"));
        assertEquals("false", values.get("runtime.virtualThreads"));
        assertEquals("", values.get("runtime.tomcatMaxThreads"));
        assertEquals("false", values.get("runtime.unboundedCourier"));
        assertEquals("1", values.get("requests.total"));
        assertEquals("1", values.get("requests.byStatus.200"));
        assertEquals("0", values.get("courier.cancelled"));
        assertEquals("0", values.get("grpc.calls"));
        assertEquals("0", values.get("threads.virtualHandlerThreads"));
        assertEquals("0", values.get("grpc.byCode.OK"), "the same keys as tracking-mvc: " + values);
        // sorted by path, exactly like tracking-mvc
        String[] lines = flat.body().split("\n");
        for (int i = 1; i < lines.length; i++) {
            String previous = lines[i - 1].substring(0, lines[i - 1].indexOf('='));
            String current = lines[i].substring(0, lines[i].indexOf('='));
            assertTrue(previous.compareTo(current) < 0, "flat lines must be sorted by path: " + previous + " before " + current);
        }

        Response unknown = http.get("/lab/stats?format=xml");
        assertEquals(400, unknown.status(), unknown.body());
        assertEquals("invalid_request", unknown.errorCode(), unknown.body());
    }

    @Test
    void labAndActuatorCallsAreNotCounted() {
        // Proves: calls to /lab/** and /actuator/** change neither the total nor the ports or threads.
        http.get("/lab/stats");
        http.get("/lab/stats?format=flat");
        http.get("/lab/config");
        http.get("/actuator/health");
        Map<String, String> values = flatStats();
        assertEquals("0", values.get("requests.total"));
        assertEquals("0", values.get("connections.distinctRemotePorts"));
        assertEquals("0", values.get("threads.distinctHandlerThreads"));
    }

    @Test
    void resetClearsCountersPortsAndThreads() {
        // Proves: POST /lab/stats/reset answers {"status":"reset"} and zeroes total, status histogram, ports and threads.
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(404, http.get("/api/v1/parcels/PP-999999/tracking").status());
        assertEquals("2", flatStats().get("requests.total"));
        Response reset = http.post("/lab/stats/reset", "", Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("reset", reset.json().get("status").asString());
        Map<String, String> values = flatStats();
        assertEquals("0", values.get("requests.total"));
        assertEquals("0", values.get("requests.byStatus.200"));
        assertEquals("0", values.get("connections.distinctRemotePorts"));
        assertEquals("0", values.get("threads.distinctHandlerThreads"));
        assertFalse(values.containsKey("requests.byStatus.404"), "the histogram is cleared: " + values);
    }

    @Test
    void frameworkErrorsAreCountedUnderTheirStatus() {
        // Proves: statuses written by the global error handler (404 unknown path under /api/v1, 405 wrong method), which runs after the
        // filter chain, still reach the histogram (the status is recorded just before the response is committed).
        assertEquals(404, http.get("/api/v1/no/such/path").status());
        assertEquals(405, http.post("/api/v1/parcels", "{}", Map.of()).status());
        // Outside /api/v1/ nothing is counted (same rule as tracking-mvc).
        assertEquals(404, http.get("/no/such/path").status());
        Map<String, String> values = flatStats();
        assertEquals("2", values.get("requests.total"));
        assertEquals("1", values.get("requests.byStatus.404"));
        assertEquals("1", values.get("requests.byStatus.405"));
    }

    @Test
    void theFixtureResetAndTheConfigAreAvailableInLabMode() {
        // Proves: POST /lab/reset forgets courier events and answers the fixture totals; GET /lab/config shows the
        // effective settings and never the courier token.
        Response added = postEvent("PP-000001", eventBody("evt-stat-0001", "IN_TRANSIT", "Aster Hub", null));
        assertEquals(201, added.status(), added.body());
        assertEquals(384, trackingService.eventCount());
        Response reset = http.post("/lab/reset", "", Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\",\"parcels\":100,\"events\":383}", reset.body());
        assertEquals(383, trackingService.eventCount());

        Response config = http.get("/lab/config");
        assertEquals(200, config.status(), config.body());
        assertTrue(config.bodyContains("\"mode\":\"reactive\""), config.body());
        assertTrue(config.bodyContains("\"labEnabled\":true"), config.body());
        assertTrue(config.bodyContains("\"courierTokenConfigured\":true"), config.body());
        assertTrue(config.bodyContains(COURIER.baseUrl()), config.body());
        assertFalse(config.bodyContains(TOKEN), "the token must never be shown");
    }
}
