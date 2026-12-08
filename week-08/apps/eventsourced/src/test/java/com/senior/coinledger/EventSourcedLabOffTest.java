package com.senior.coinledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;
import com.senior.coinledger.support.LedgerHttp;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the secure default of the event-sourced app: with {@code coinledger.lab.enabled=false}
 * (the production default) EVERY method on {@code /lab/**} answers 404 {@code not_found}, as if the endpoints did not
 * exist. The flag check comes BEFORE the lab guard, so a request the guard would reject (a POST without the lab header)
 * is also a plain 404 and the guard's messages reveal nothing. The lab-on behaviour needs another property set and so
 * another context (see {@code EventSourcedBehaviourTest}). The business API and the health endpoint are not affected.
 * UNVERIFIED (C-01): the package of {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=false",
        "coinledger.projection.mode=manual"})
@Timeout(60)
class EventSourcedLabOffTest {

    private static final Map<String, String> LAB = LedgerHttp.LAB;

    @LocalServerPort
    int port;

    private ContractClient client() {
        return new ContractClient("http://127.0.0.1:" + port);
    }

    private static void assertNotFound(ContractClient.Response response, String what) {
        LedgerHttp.assertError(response, 404, "not_found");
        assertTrue(response.body().startsWith("{\"status\":404,\"error\":\"not_found\""), what + ": " + response.body());
    }

    @Test
    void everyLabPostAnswers404EvenWithTheLabHeader() {
        ContractClient client = client();
        for (String path : new String[] {
                "/lab/reset",
                "/lab/append-legacy?member=M1&type=PointsEarned&amount=5",
                "/lab/projection/pause",
                "/lab/projection/resume",
                "/lab/projection/step?max=10",
                "/lab/projection/inject?eventId=EV-000001",
                "/lab/projection/rebuild",
                "/lab/projection/corrupt?member=M1&balance=999",
                "/lab/snapshot/take?member=M1",
                "/lab/snapshot/corrupt?member=M1&balance=999",
                "/lab/snapshot/delete?member=all"}) {
            assertNotFound(client.post(path, null, LAB), "POST " + path);
        }
    }

    @Test
    void everyLabGetAnswers404() {
        ContractClient client = client();
        for (String path : new String[] {
                "/lab/info",
                "/lab/events",
                "/lab/events?member=M1",
                "/lab/projection/status",
                "/lab/snapshot?member=M1",
                "/lab/reconcile"}) {
            assertNotFound(client.get(path), "GET " + path);
        }
    }

    @Test
    void labPostWithoutTheHeaderIsAPlain404BecauseTheFlagIsCheckedBeforeTheGuard() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, Map.of()), "POST /lab/reset without header");
        assertNotFound(client.post("/lab/projection/step", null, Map.of("X-CoinLedger-Lab", "0")),
                "POST /lab/projection/step with a wrong header");
        assertNotFound(client.post("/lab/snapshot/delete?member=all", null, Map.of()), "POST /lab/snapshot/delete without header");
    }

    @Test
    void otherMethodsAndUnknownLabPathsAreAlso404() {
        ContractClient client = client();
        assertNotFound(client.send("PUT", "/lab/info", null, LAB), "PUT /lab/info");
        assertNotFound(client.send("DELETE", "/lab/events", null, LAB), "DELETE /lab/events");
        assertNotFound(client.send("PUT", "/lab/reset", null, LAB), "PUT /lab/reset");
        assertNotFound(client.send("GET", "/lab/does-not-exist", null, Map.of()), "GET /lab/does-not-exist");
        assertNotFound(client.send("GET", "/lab", null, Map.of()), "GET /lab");
        assertNotFound(client.send("GET", "/lab/", null, Map.of()), "GET /lab/");
    }

    @Test
    void theBusinessApiAndTheHealthEndpointStillWorkWithTheLabOff() {
        ContractClient client = client();
        ContractClient.Response health = client.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));

        // no reset exists with the lab off: this is the only test of the class that writes, with an id of its own
        LedgerHttp http = new LedgerHttp("http://127.0.0.1:" + port);
        ContractClient.Response earn = http.earn("M77", "off-1", 100);
        assertEquals(201, earn.status(), earn.body());
        ContractClient.Response replay = http.earn("M77", "off-1", 100);
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"));

        JsonNode wallet = http.getJson("/api/v1/members/M77/wallet");
        assertEquals(100L, Json.num(wallet, "balance"));
        assertEquals(1L, Json.num(wallet, "version"));
        assertTrue(http.getJson("/api/v1/members").path("members").size() >= 1);
    }
}
