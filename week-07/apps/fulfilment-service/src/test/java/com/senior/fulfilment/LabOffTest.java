package com.senior.fulfilment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.fulfilment.support.TestHttp;

/**
 * Context test with the lab DISABLED (the default, stated explicitly): every method on every {@code /lab} path answers 404
 * {@code not_found}, and the flag is judged BEFORE the guard, so even a request without the lab header gets the 404 and not
 * the guard's 400. The business API is unaffected. UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"fulfilment.lab.enabled=false"})
class LabOffTest {

    private static String requestFor(String orderId) {
        return "{\"orderId\":\"" + orderId + "\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}";
    }

    @LocalServerPort
    int port;

    private TestHttp http;

    @BeforeEach
    void setUp() {
        http = new TestHttp("http://127.0.0.1:" + port);
    }

    private static void assertNotFound(TestHttp.Reply reply, String what) {
        assertEquals(404, reply.status(), what);
        assertTrue(reply.body().startsWith("{\"status\":404,\"error\":\"not_found\",\"message\":\""), what + " " + reply.body());
    }

    @Test
    void everyMethodOnEveryLabPathIs404NotFound() {
        String[] paths = {"/lab", "/lab/", "/lab/reset", "/lab/mode", "/lab/mode?name=FAIL", "/lab/info", "/lab/unknown",
                "/lab/a/b"};
        String[] methods = {"GET", "POST", "PUT", "DELETE", "PATCH"};
        for (String method : methods) {
            for (String path : paths) {
                assertNotFound(http.send(method, path, null, TestHttp.LAB), method + " " + path);
            }
        }
    }

    @Test
    void theFlagIsJudgedBeforeTheGuardSoAPostWithoutTheLabHeaderIsStill404() {
        assertNotFound(http.send("POST", "/lab/reset", null, Map.of()), "POST /lab/reset without the lab header");
        assertNotFound(http.send("POST", "/lab/mode?name=FAIL", null, Map.of("X-OrderTown-Lab", "0")), "POST with a wrong header value");
        assertNotFound(http.get("/lab/info"), "GET /lab/info");
    }

    @Test
    void aRefusedLabModeRequestDidNotChangeTheServiceBehaviour() {
        assertNotFound(http.postLab("/lab/mode?name=FAIL"), "POST /lab/mode?name=FAIL");
        TestHttp.Reply created = http.postJson("/api/v1/shipments", requestFor("ORD-000003"));
        assertEquals(201, created.status(), created.body());
    }

    @Test
    void theBusinessApiAndHealthWorkWithTheLabOff() {
        // the lab is off, so there is no reset: this test uses its own order id and does not assume an empty store
        TestHttp.Reply created = http.postJson("/api/v1/shipments", requestFor("ORD-000004"));
        assertEquals(201, created.status());
        assertTrue(created.body().startsWith("{\"shipmentId\":\"SHP-"), created.body());
        assertTrue(created.body().contains("\"orderId\":\"ORD-000004\",\"carrier\":\"SIMPOST\",\"trackingCode\":\"TRK-"),
                created.body());
        assertTrue(created.body().endsWith("\"status\":\"SHIPPED\"}"), created.body());
        TestHttp.Reply fetched = http.get("/api/v1/shipments/ORD-000004");
        assertEquals(200, fetched.status());
        assertEquals(created.body(), fetched.body());
        TestHttp.Reply health = http.get("/actuator/health");
        assertEquals(200, health.status());
        assertTrue(health.body().contains("\"status\":\"UP\""), health.body());
    }
}
