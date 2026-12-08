package com.senior.coinledger.crud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the secure default of the CRUD baseline: with {@code coinledger.lab.enabled=false} (the
 * shipped default) EVERY method on {@code /lab/**} answers 404 {@code not_found}, as if the endpoints did not exist. The flag
 * check comes BEFORE the lab guard, so even a request that the guard would reject (a POST without the lab header) is a plain
 * 404 and the guard's messages reveal nothing. The lab-on behaviour cannot be tested in the same context (one property set
 * per context), hence this separate small class. UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"coinledger.lab.enabled=false"})
@Timeout(60)
class CrudLabOffTest {

    private static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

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
        assertNotFound(client.post("/lab/edit-transaction?member=M1&version=1&points=5", null, LAB),
                "POST /lab/edit-transaction");
        assertNotFound(client.post("/lab/projection/pause", null, LAB), "POST /lab/projection/pause");
        assertNotFound(client.get("/lab/info"), "GET /lab/info");
        assertNotFound(client.get("/lab/consistency"), "GET /lab/consistency");
        assertNotFound(client.get("/lab/events"), "GET /lab/events");
    }

    @Test
    void labPostWithoutTheHeaderIsStillAPlain404BecauseTheFlagIsCheckedBeforeTheGuard() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, Map.of()), "POST /lab/reset without header");
        assertNotFound(client.post("/lab/edit-transaction?member=M1&version=1&points=5", null, Map.of()),
                "POST /lab/edit-transaction without header");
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

        ContractClient.Response members = client.get("/api/v1/members");
        assertEquals(200, members.status(), members.body());
        assertTrue(Json.tree(members.body()).path("members").isArray());

        // no reset is possible with the lab off: use a member id of this class only and assert nothing about other members
        ContractClient.Response earn = client.post("/api/v1/members/M777777/earn",
                "{\"commandId\":\"laboff-1\",\"points\":5}", Map.of());
        assertEquals(201, earn.status(), earn.body());
        assertEquals("M777777", Json.str(Json.tree(earn.body()), "memberId"));
        assertEquals(200, client.get("/api/v1/members/M777777/wallet").status());
    }
}
