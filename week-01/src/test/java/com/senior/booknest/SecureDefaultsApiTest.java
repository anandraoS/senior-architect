package com.senior.booknest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Proves the secure defaults: with no configuration beyond the packaged defaults, admin endpoints are disabled
 * (503), lab endpoints do not exist (404), the engine override is refused (400), sensitive actuator endpoints are
 * not exposed and the server is bound to the loopback address.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecureDefaultsApiTest {

    private record Response(int status, String body) {
    }

    @Value("${local.server.port}")
    private int port;

    @Value("${server.address}")
    private String serverAddress;

    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private Response send(String method, String path, String contentType, String token, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        if (token != null) {
            builder.header("X-Admin-Token", token);
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private Response get(String path) throws IOException, InterruptedException {
        return send("GET", path, null, null, "");
    }

    @Test
    void adminEndpointsAreDisabledWhenNoTokenIsConfigured() throws Exception {
        Response imported = send("POST", "/admin/import", "text/csv", null, "sku,title\n");
        assertEquals(503, imported.status());
        assertTrue(imported.body().contains("\"error\":\"admin_disabled\""), imported.body());
        assertEquals(503, send("POST", "/admin/cache/clear", "text/plain", null, "").status());
    }

    @Test
    void adminEndpointsStayClosedEvenWhenATokenIsPresented() throws Exception {
        assertEquals(503, send("POST", "/admin/cache/clear", "text/plain", "anything", "").status());
        assertEquals(503, send("POST", "/admin/import", "text/csv", "anything", "sku,title\n").status());
    }

    @Test
    void labEndpointsDoNotExistByDefault() throws Exception {
        assertEquals(404, get("/lab/allocate?kb=1&count=1").status());
        assertEquals(404, get("/lab/cpu?n=5").status());
        assertEquals(404, get("/lab/contend?holdMs=1").status());
    }

    @Test
    void theEngineOverrideIsRefusedWithoutLabMode() throws Exception {
        assertEquals(400, get("/books?q=garden&engine=linear").status());
        assertEquals(400, get("/books?q=garden&engine=indexed").status());
        assertEquals(200, get("/books?q=garden").status());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        assertEquals(404, get("/actuator/env").status());
        assertEquals(404, get("/actuator/heapdump").status());
        assertEquals(404, get("/actuator/threaddump").status());
        assertEquals(404, get("/actuator/beans").status());
    }

    @Test
    void healthIsExposedAndReportsUp() throws Exception {
        Response health = get("/actuator/health");
        assertEquals(200, health.status());
        assertTrue(health.body().contains("\"status\":\"UP\""), health.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        assertEquals("127.0.0.1", serverAddress);
    }
}
