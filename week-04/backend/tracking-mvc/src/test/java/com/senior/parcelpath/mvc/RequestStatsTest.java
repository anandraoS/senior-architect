package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.FakeCourier;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.Waits;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The lab endpoints of brief 3.7 on a lab-enabled context: the shape of {@code /lab/stats} and its flat format, the request
 * counters by status, thread sets, courier and gRPC counters, the reset of the statistics and of the fixture. Shared
 * application context (platform threads).
 */
@Timeout(120)
class RequestStatsTest extends AbstractMvcTest {

    private static void assertHasObject(JsonNode parent, String name) {
        assertTrue(parent.has(name) && parent.get(name).isObject(), name + " must be an object: " + parent);
    }

    private static void assertHasKeys(JsonNode object, List<String> keys) {
        for (String key : keys) {
            assertTrue(object.has(key), "missing key " + key + " in " + object);
        }
    }

    @Test
    void theStatsJsonHasTheDocumentedShape() {
        // Proves: brief 3.7: sections runtime, requests, connections, threads, courier, grpc with their keys.
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("application/json"), response.headers().toString());
        JsonNode stats = Json.tree(response.body());
        for (String section : List.of("runtime", "requests", "connections", "threads", "courier", "grpc")) {
            assertHasObject(stats, section);
        }
        assertHasKeys(stats.path("runtime"), List.of("mode", "virtualThreads", "tomcatMaxThreads", "deadlineDefaultMs", "unboundedCourier"));
        assertHasKeys(stats.path("requests"), List.of("total", "inFlight", "maxInFlight", "byStatus"));
        assertHasObject(stats.path("requests"), "byStatus");
        assertHasKeys(stats.path("connections"), List.of("distinctRemotePorts"));
        assertHasKeys(stats.path("threads"), List.of("distinctHandlerThreads", "virtualHandlerThreads"));
        assertHasKeys(stats.path("courier"), List.of("calls", "ok", "timeouts", "unavailable", "cancelled"));
        assertHasKeys(stats.path("grpc"), List.of("calls", "byCode"));
        assertHasObject(stats.path("grpc"), "byCode");

        JsonNode runtime = stats.path("runtime");
        assertEquals("mvc-platform", Json.str(runtime, "mode"));
        assertEquals(false, runtime.path("virtualThreads").booleanValue());
        assertTrue(Json.num(runtime, "tomcatMaxThreads") > 0, runtime.toString());
        assertEquals(1000, Json.num(runtime, "deadlineDefaultMs"));
        assertEquals(false, runtime.path("unboundedCourier").booleanValue());
    }

    @Test
    void theFlatFormatIsOnePathValueLinePerNumberOrString() {
        // Proves: ?format=flat is text/plain with path=value lines that shell scripts can read; after a reset the counters are 0.
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("text/plain"), response.headers().toString());
        for (String line : response.body().split("\\R")) {
            if (!line.isBlank()) {
                assertTrue(line.matches("[A-Za-z0-9._-]+=.*"), "not a path=value line: '" + line + "'");
            }
        }
        Map<String, String> flat = flatStats();
        assertEquals("mvc-platform", flat.get("runtime.mode"));
        assertEquals("false", flat.get("runtime.virtualThreads"));
        assertEquals("0", flat.get("requests.total"));
        assertEquals("0", flat.get("courier.cancelled"));
        assertEquals("0", flat.get("grpc.calls"));
        assertNotNull(flat.get("connections.distinctRemotePorts"));
    }

    @Test
    void requestsAreCountedByStatus() {
        // Proves: requests.total and requests.byStatus follow the known calls: three 200, two 400 and one 404.
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get(trackingPath("PP-000001")).status());
        }
        for (int i = 0; i < 2; i++) {
            assertEquals(400, http.get(trackingPath("PP-1")).status());
        }
        assertEquals(404, http.get(trackingPath("PP-000101")).status());
        // Waiting for a counter that another thread updates when the request ends.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") == 6, () -> flatStats().toString());
        assertEquals(3, flatInt("requests.byStatus.200"));
        assertEquals(2, flatInt("requests.byStatus.400"));
        assertEquals(1, flatInt("requests.byStatus.404"));
        JsonNode byStatus = labStats().path("requests").path("byStatus");
        assertEquals(3, byStatus.path("200").intValue());
        assertEquals(0, flatInt("requests.inFlight"));
    }

    @Test
    void theLabEndpointsThemselvesAreNotCounted() {
        // Proves: brief 3.7: reading the statistics does not change them.
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get("/lab/stats").status());
            assertEquals(200, http.get("/lab/stats?format=flat").status());
        }
        assertEquals(0, flatInt("requests.total"));
    }

    @Test
    void handlerThreadsAreCounted() {
        // Proves: after requests distinctHandlerThreads >= 1; with platform threads virtualHandlerThreads stays 0.
        for (int i = 0; i < 5; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status());
        }
        Waits.until(Duration.ofSeconds(3), () -> flatInt("threads.distinctHandlerThreads") >= 1, () -> flatStats().toString());
        assertEquals(0, flatInt("threads.virtualHandlerThreads"));
        assertTrue(flatInt("connections.distinctRemotePorts") >= 1, "one client connection at least");
    }

    @Test
    void theStatsResetZeroesEverything() {
        // Proves: POST /lab/stats/reset clears counters, ports and thread sets.
        for (int i = 0; i < 4; i++) {
            assertEquals(200, http.get(trackingPath("PP-000001")).status());
        }
        assertEquals(200, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") >= 5, () -> flatStats().toString());
        assertTrue(flatInt("courier.calls") >= 1);

        Response reset = http.post("/lab/stats/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        Map<String, String> flat = flatStats();
        for (String key : List.of("requests.total", "requests.maxInFlight", "connections.distinctRemotePorts",
                "threads.distinctHandlerThreads", "threads.virtualHandlerThreads", "courier.calls", "courier.ok", "grpc.calls")) {
            assertEquals("0", flat.get(key), key + " after the reset: " + flat);
        }
        assertFalse(flat.containsKey("requests.byStatus.200") && !"0".equals(flat.get("requests.byStatus.200")),
                "requests.byStatus.200 after the reset: " + flat);
    }

    @Test
    void courierCountersFollowTheEtaOutcomes() {
        // Proves: courier.calls/ok/unavailable/timeouts count a success, a 500 of the courier and a timeout.
        // The outcome counter is incremented by the thread that completes the courier future, a moment after the handler
        // thread was released and answered: wait (bounded) for each counter instead of reading it at once.
        assertEquals(200, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.ok") == 1, () -> flatStats().toString());
        assertEquals(1, flatInt("courier.calls"));

        FAKE.mode(FakeCourier.Mode.HTTP_500);
        assertEquals(502, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.unavailable") == 1, () -> flatStats().toString());
        assertEquals(2, flatInt("courier.calls"));

        FAKE.mode(FakeCourier.Mode.OK);
        FAKE.delayMs(1500);
        assertEquals(504, eta("PP-000050", "300").status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.timeouts") == 1, () -> flatStats().toString());
        assertEquals(3, flatInt("courier.calls"));
        assertEquals(1, flatInt("courier.ok"), "the successful call count is unchanged");
    }

    @Test
    void grpcCountersFollowTheCalls() {
        // Proves: grpc.calls and grpc.byCode count one OK and one NOT_FOUND call.
        ParcelTrackingBlockingStub stub = blockingStub();
        stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000001").build());
        try {
            stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000101").build());
        } catch (StatusRuntimeException expected) {
            // NOT_FOUND is the point of this call
        }
        // Waiting for a counter that the server updates when the call closes, possibly after the client has its answer.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("grpc.calls") == 2, () -> flatStats().toString());
        assertEquals(1, flatInt("grpc.byCode.OK"));
        assertEquals(1, flatInt("grpc.byCode.NOT_FOUND"));
    }

    @Test
    void theFixtureResetRestoresTheOriginalState() {
        // Proves: POST /lab/reset calls TrackingService.reset(): 200 {"status":"reset","parcels":100,"events":383}.
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(2, Json.num(tracking("PP-000001"), "eventCount"));

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals("reset", Json.str(body, "status"));
        assertEquals(100, Json.num(body, "parcels"));
        assertEquals(383, Json.num(body, "events"));
        assertEquals(1, Json.num(tracking("PP-000001"), "eventCount"), "the courier event is forgotten");
        assertEquals("CREATED", Json.str(tracking("PP-000001"), "status"));
    }

    @Test
    void theLabConfigDescribesTheEffectiveSettings() {
        // Proves: GET /lab/config answers 200 with a non-empty JSON object (its keys are not part of the contract).
        Response response = http.get("/lab/config");
        assertEquals(200, response.status(), response.body());
        JsonNode config = Json.tree(response.body());
        assertTrue(config.isObject() && config.size() > 0, response.body());
    }
}
