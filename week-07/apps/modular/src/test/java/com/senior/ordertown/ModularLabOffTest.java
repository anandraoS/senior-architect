package com.senior.ordertown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.ContractClient;
import com.senior.ordertown.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the secure default of the modular app: with {@code ordertown.lab.enabled=false} (the
 * production default) EVERY method on {@code /lab/**} answers 404 {@code not_found}, as if the endpoints did not exist.
 * The flag check comes BEFORE the lab guard, so even a request that the guard would reject (a POST without the lab
 * header) is a plain 404 and the guard's messages reveal nothing. The lab-on behaviour cannot be tested in the same
 * context (one property set per context), hence this separate small class. UNVERIFIED (C-01): the package of
 * {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"ordertown.lab.enabled=false"})
@Timeout(60)
class ModularLabOffTest {

    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");

    @LocalServerPort
    int port;

    private ContractClient client() {
        return new ContractClient("http://127.0.0.1:" + port);
    }

    private static void assertNotFound(ContractClient.Response response, String what) {
        assertEquals(404, response.status(), what + ": " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("not_found", Json.str(body, "error"), what);
        assertEquals(404L, Json.num(body, "status"), what);
        assertEquals(List.of("status", "error", "message"), Json.names(body), what);
    }

    @Test
    void everyLabEndpointAnswers404WithTheLabHeaderPresent() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, LAB), "POST /lab/reset");
        assertNotFound(client.post("/lab/fail?listener=none", null, LAB), "POST /lab/fail");
        assertNotFound(client.post("/lab/redeliver?eventId=EVT-000001", null, LAB), "POST /lab/redeliver");
        assertNotFound(client.post("/lab/redeliver-failed", null, LAB), "POST /lab/redeliver-failed");
        assertNotFound(client.get("/lab/info"), "GET /lab/info");
        assertNotFound(client.get("/lab/consistency"), "GET /lab/consistency");
        assertNotFound(client.get("/lab/events"), "GET /lab/events");
    }

    @Test
    void labPostWithoutTheHeaderIsStillAPlain404BecauseTheFlagIsCheckedBeforeTheGuard() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, Map.of()), "POST /lab/reset without header");
        assertNotFound(client.post("/lab/fail?listener=billing", null, Map.of()), "POST /lab/fail without header");
    }

    @Test
    void otherMethodsAndUnknownLabPathsAreAlso404() {
        ContractClient client = client();
        assertNotFound(client.send("PUT", "/lab/info", null, LAB), "PUT /lab/info");
        assertNotFound(client.send("DELETE", "/lab/events", null, LAB), "DELETE /lab/events");
        assertNotFound(client.send("GET", "/lab/does-not-exist", null, Map.of()), "GET /lab/does-not-exist");
        assertNotFound(client.send("GET", "/lab", null, Map.of()), "GET /lab");
    }

    @Test
    void theBusinessApiAndTheHealthEndpointStillWorkWithTheLabOff() {
        ContractClient client = client();
        ContractClient.Response health = client.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));

        ContractClient.Response products = client.get("/api/v1/products");
        assertEquals(200, products.status(), products.body());
        assertEquals(2, Json.tree(products.body()).path("products").size());

        // no reset is possible with the lab off, so this class only reads and asserts no exact stock number
        ContractClient.Response stock = client.get("/api/v1/stock/P2");
        assertEquals(200, stock.status(), stock.body());
        assertTrue(Json.num(Json.tree(stock.body()), "onHand") >= 0L);
    }
}
