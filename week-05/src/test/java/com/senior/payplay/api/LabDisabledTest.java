package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.StandaloneApp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The secure defaults on a context with lab mode OFF: every method on {@code /lab/**} answers 404 {@code not_found}, only
 * {@code health} is exposed by the actuator, the API itself keeps working, and with no admin token configured the reconcile
 * endpoint answers 503 (a second, standalone context is started for that case). Own context, closed after the class.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_OFF
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class LabDisabledTest extends AbstractPayPlayTest {

    @Test
    void everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff() {
        // Proves: brief 3.6: without payplay.lab.enabled=true no /lab/** request is served, whatever the method or the depth.
        List<String> paths = List.of("/lab", "/lab/", "/lab/stats", "/lab/stats?format=flat", "/lab/config", "/lab/reset",
                "/lab/patterns", "/lab/vendors", "/lab/vendors/cardco/mode?mode=DOWN", "/lab/listeners/faulty?enabled=true",
                "/lab/deep/unknown/path");
        for (String path : paths) {
            for (String method : List.of("GET", "POST", "PUT", "DELETE", "PATCH")) {
                Response response = http.send(method, path, null, Map.of());
                Asserts.error(response, 404, "not_found");
            }
        }
        // and the 404s did not change or reset anything
        assertEquals(201, pay(newKey(), cardBody("tok_card_ok_001")).status());
        assertEquals(404, http.post("/lab/reset", null, Map.of()).status());
        assertEquals("SUCCEEDED", statusOf("PAY-000001"));
    }

    @Test
    void theApiKeepsWorkingAndOnlyHealthIsExposed() {
        assertEquals(200, http.get("/api/v1/providers").status());
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));
        assertFalse(health.bodyContains("components"), health.body());
        for (String endpoint : List.of("env", "beans", "metrics", "mappings", "configprops", "heapdump", "loggers")) {
            assertEquals(404, http.get("/actuator/" + endpoint).status(), endpoint);
        }
    }

    @Test
    void withoutAnAdminTokenReconcileIs503AndNothingElseChanges() {
        // Proves: brief 3.1: a blank payplay.admin-token disables the endpoint (503 admin_disabled), with or without a header.
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET, "payplay.admin-token=")) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.port(other));
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of()), 503, "admin_disabled");
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of("X-Admin-Token", "anything-at-all-123")), 503,
                    "admin_disabled");
            Asserts.error(otherHttp.post("/api/v1/admin/reconcile", "", Map.of("X-Admin-Token", ADMIN_TOKEN)), 503, "admin_disabled");
            // reading still works and lab mode is off here too
            assertEquals(200, otherHttp.get("/api/v1/providers").status());
            assertEquals(404, otherHttp.get("/lab/stats").status());
            assertTrue(otherHttp.get("/lab/stats").bodyContains("not_found"));
        }
    }
}
