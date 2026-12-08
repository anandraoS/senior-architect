package com.senior.fulfilment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.fulfilment.support.TestHttp;

/**
 * Context test of the sticky lab modes over real HTTP, with its OWN context (lab on, {@code fulfilment.lab.slow-ms=150}):
 * FAIL, SLOW, EVOLVED, reset, bad mode names and the guard on the real servlet stack. Every test resets the service before
 * and after, so the sticky mode never leaks into the next test. UNVERIFIED (C-01): the Boot 4 package of
 * {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"fulfilment.lab.enabled=true", "fulfilment.lab.slow-ms=150"})
class LabModesTest {

    private static final String REQUEST = "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}";
    private static final String NORMAL_BODY = "{\"shipmentId\":\"SHP-000001\",\"orderId\":\"ORD-000001\","
            + "\"carrier\":\"SIMPOST\",\"trackingCode\":\"TRK-000001\",\"status\":\"SHIPPED\"}";
    private static final String EVOLVED_BODY = "{\"shipmentId\":\"SHP-000001\",\"orderId\":\"ORD-000001\","
            + "\"carrier\":\"SIMPOST\",\"trackingCode\":\"TRK-000001\",\"status\":\"SHIPPED\",\"estimatedDeliveryDays\":2}";

    @LocalServerPort
    int port;

    private TestHttp http;

    @BeforeEach
    void setUp() {
        http = new TestHttp("http://127.0.0.1:" + port);
        assertEquals(200, http.postLab("/lab/reset").status());
    }

    @AfterEach
    void tearDown() {
        http.postLab("/lab/reset");
    }

    private void setMode(String name) {
        TestHttp.Reply reply = http.postLab("/lab/mode?name=" + name);
        assertEquals(200, reply.status(), reply.body());
        assertEquals("{\"mode\":\"" + name + "\"}", reply.body());
    }

    @Test
    void failModeAnswers503ServiceUnavailableOnShipmentRequestsWhileHealthStaysUp() {
        setMode("FAIL");
        TestHttp.Reply post = http.postJson("/api/v1/shipments", REQUEST);
        assertEquals(503, post.status());
        assertTrue(post.body().startsWith("{\"status\":503,\"error\":\"service_unavailable\",\"message\":\""), post.body());
        TestHttp.Reply get = http.get("/api/v1/shipments/ORD-000001");
        assertEquals(503, get.status());
        assertTrue(get.body().contains("\"error\":\"service_unavailable\""), get.body());
        TestHttp.Reply health = http.get("/actuator/health");
        assertEquals(200, health.status());
        assertTrue(health.body().contains("\"status\":\"UP\""), health.body());
        assertEquals(200, http.get("/lab/info").status());
    }

    @Test
    void failModeIsStickyUntilResetAndNothingWasCreatedWhileItLasted() {
        setMode("FAIL");
        assertEquals(503, http.postJson("/api/v1/shipments", REQUEST).status());
        assertEquals(503, http.postJson("/api/v1/shipments", REQUEST).status());
        assertEquals("{\"service\":\"fulfilment\",\"mode\":\"FAIL\",\"labEnabled\":true}", http.get("/lab/info").body());
        assertEquals(200, http.postLab("/lab/reset").status());
        TestHttp.Reply created = http.postJson("/api/v1/shipments", REQUEST);
        assertEquals(201, created.status());
        assertEquals(NORMAL_BODY, created.body());
    }

    @Test
    @Timeout(60)
    void slowModeSleepsTheConfiguredTimeAndStillAnswersCorrectly() {
        setMode("SLOW");
        long start = System.nanoTime();
        TestHttp.Reply created = http.postJson("/api/v1/shipments", REQUEST);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertTrue(elapsedMs >= 100, "SLOW with slow-ms=150 must take at least 100 ms, took " + elapsedMs);
        assertEquals(201, created.status());
        assertEquals(NORMAL_BODY, created.body());
        start = System.nanoTime();
        TestHttp.Reply replay = http.postJson("/api/v1/shipments", REQUEST);
        elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertTrue(elapsedMs >= 100, "every shipment answer is delayed, the replay took " + elapsedMs);
        assertEquals(200, replay.status());
        assertEquals("true", replay.header("Idempotent-Replay"));
        assertEquals(NORMAL_BODY, replay.body());
    }

    @Test
    void evolvedModeAppendsEstimatedDeliveryDaysAfterStatusOnCreateReplayAndGet() {
        setMode("EVOLVED");
        TestHttp.Reply created = http.postJson("/api/v1/shipments", REQUEST);
        assertEquals(201, created.status());
        assertEquals(EVOLVED_BODY, created.body());
        assertTrue(created.body().indexOf("\"status\"") < created.body().indexOf("\"estimatedDeliveryDays\""), created.body());
        TestHttp.Reply replay = http.postJson("/api/v1/shipments", REQUEST);
        assertEquals(200, replay.status());
        assertEquals("true", replay.header("Idempotent-Replay"));
        assertEquals(EVOLVED_BODY, replay.body());
        TestHttp.Reply fetched = http.get("/api/v1/shipments/ORD-000001");
        assertEquals(200, fetched.status());
        assertEquals(EVOLVED_BODY, fetched.body());
    }

    @Test
    void evolvedIsOnlyAnAdditionAndSwitchingBackToNormalRemovesTheField() {
        setMode("EVOLVED");
        assertEquals(EVOLVED_BODY, http.postJson("/api/v1/shipments", REQUEST).body());
        assertTrue(EVOLVED_BODY.startsWith(NORMAL_BODY.substring(0, NORMAL_BODY.length() - 1)),
                "every field of the old shape keeps its name, value and position");
        setMode("NORMAL");
        TestHttp.Reply fetched = http.get("/api/v1/shipments/ORD-000001");
        assertEquals(200, fetched.status());
        assertEquals(NORMAL_BODY, fetched.body());
    }

    @Test
    void unknownModeNamesAreRejectedWith400AndTheCurrentModeIsKept() {
        setMode("EVOLVED");
        for (String bad : new String[] {"evolved", "Fail", "BROKEN", "", "NORMAL%20"}) {
            TestHttp.Reply reply = http.postLab("/lab/mode?name=" + bad);
            assertEquals(400, reply.status(), bad);
            assertTrue(reply.body().startsWith("{\"status\":400,\"error\":\"invalid_request\",\"message\":\""), reply.body());
        }
        TestHttp.Reply missing = http.postLab("/lab/mode");
        assertEquals(400, missing.status());
        assertTrue(missing.body().contains("\"error\":\"invalid_request\""), missing.body());
        assertEquals("{\"service\":\"fulfilment\",\"mode\":\"EVOLVED\",\"labEnabled\":true}", http.get("/lab/info").body());
    }

    @Test
    void resetClearsTheShipmentsTheSequenceAndTheMode() {
        assertEquals(201, http.postJson("/api/v1/shipments", REQUEST).status());
        setMode("EVOLVED");
        TestHttp.Reply reset = http.postLab("/lab/reset");
        assertEquals(200, reset.status());
        assertEquals("{\"status\":\"reset\"}", reset.body());
        assertEquals("{\"service\":\"fulfilment\",\"mode\":\"NORMAL\",\"labEnabled\":true}", http.get("/lab/info").body());
        TestHttp.Reply gone = http.get("/api/v1/shipments/ORD-000001");
        assertEquals(404, gone.status());
        assertTrue(gone.body().contains("\"error\":\"shipment_not_found\""), gone.body());
        TestHttp.Reply again = http.postJson("/api/v1/shipments", REQUEST);
        assertEquals(201, again.status());
        assertEquals(NORMAL_BODY, again.body());
    }

    @Test
    void theGuardRunsOnTheRealStackAndTheLabHeaderIsRequiredOnlyForPost() {
        TestHttp.Reply noHeader = http.send("POST", "/lab/reset", null, java.util.Map.of());
        assertEquals(400, noHeader.status());
        assertTrue(noHeader.body().startsWith("{\"status\":400,\"error\":\"lab_header_required\",\"message\":\""), noHeader.body());
        TestHttp.Reply wrongValue = http.send("POST", "/lab/mode?name=FAIL", null, java.util.Map.of("X-OrderTown-Lab", "0"));
        assertEquals(400, wrongValue.status());
        // the refused request changed nothing
        assertEquals("{\"service\":\"fulfilment\",\"mode\":\"NORMAL\",\"labEnabled\":true}", http.get("/lab/info").body());
        TestHttp.Reply wrongMethod = http.get("/lab/reset");
        assertEquals(405, wrongMethod.status());
        assertTrue(wrongMethod.body().contains("\"error\":\"method_not_allowed\""), wrongMethod.body());
        TestHttp.Reply unknown = http.get("/lab/unknown");
        assertEquals(404, unknown.status());
        assertTrue(unknown.body().contains("\"error\":\"not_found\""), unknown.body());
        assertNull(unknown.header("Access-Control-Allow-Origin"));
    }
}
