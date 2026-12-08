package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.core.contract.ContractChecker;
import com.senior.parcelpath.core.contract.HttpContractSuite;
import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

import tools.jackson.databind.JsonNode;

/**
 * The happy paths and the framework-level answers of the REST contract on the WebFlux runtime: tracking, history and list,
 * the request id rules, 404 {@code not_found} and 405 {@code method_not_allowed} bodies, the shared core
 * {@link HttpContractSuite} and the consumer-driven v1 contract files.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveRestApiTest extends AbstractReactiveTest {

    @Test
    void trackingReturnsTheParcelWithLastEventAndNoStore() {
        // Proves: GET tracking answers 200 JSON with the TrackingView fields, Cache-Control no-store and a request id.
        Response response = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));
        assertEquals("no-store", response.header("Cache-Control"));
        assertNotNull(response.header("X-Request-Id"));
        JsonNode json = response.json();
        assertEquals(PARCEL, json.get("parcelId").asString());
        assertEquals("IN_TRANSIT", json.get("status").asString());
        assertEquals(45, json.get("eventCount").intValue());
        assertTrue(json.get("courierId").asString().startsWith("CR-"), response.body());
        JsonNode last = json.get("lastEvent");
        assertNotNull(last, response.body());
        assertTrue(last.isObject(), response.body());
        assertEquals(45, last.get("seq").intValue());
        assertEquals("IN_TRANSIT", last.get("status").asString());
    }

    @Test
    void aDeliveredParcelKeepsItsNullEstimateInTheBody() {
        // Proves: nulls are written as null (the property stays in the JSON), brief 3.1.
        Response response = http.get("/api/v1/parcels/PP-000075/tracking");
        assertEquals(200, response.status(), response.body());
        assertEquals("DELIVERED", response.json().get("status").asString());
        JsonNode estimate = response.json().get("estimatedDelivery");
        assertNotNull(estimate, "estimatedDelivery must be present: " + response.body());
        assertTrue(estimate.isNull(), response.body());
    }

    @Test
    void historyWalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: keyset pagination over the 45-event parcel: 20 + 20 + 5 events, seq 1..45 without gaps or duplicates,
        // the last page has a null nextCursor and limit echoes the effective limit; history carries no-store.
        List<Integer> sizes = new ArrayList<>();
        List<Integer> seqs = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            String path = "/api/v1/parcels/" + PARCEL + "/history?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Response response = http.get(path);
            assertEquals(200, response.status(), response.body());
            assertEquals("no-store", response.header("Cache-Control"));
            JsonNode json = response.json();
            assertEquals(20, json.get("limit").intValue());
            JsonNode items = json.get("items");
            sizes.add(items.size());
            for (int i = 0; i < items.size(); i++) {
                seqs.add(items.get(i).get("seq").intValue());
            }
            JsonNode next = json.get("nextCursor");
            assertNotNull(next, "nextCursor must always be present: " + response.body());
            cursor = next.isNull() ? null : next.asString();
            pages++;
        } while (cursor != null && pages < 10);
        assertEquals(List.of(20, 20, 5), sizes);
        List<Integer> expected = new ArrayList<>();
        for (int seq = 1; seq <= 45; seq++) {
            expected.add(seq);
        }
        assertEquals(expected, seqs);
    }

    @Test
    void listReturnsAllParcelsInOnePageAndFiltersByStatus() {
        // Proves: limit=100 returns all 100 parcels in ascending id order with a null nextCursor; limit=20 gives five pages;
        // status=IN_TRANSIT filters to the 40 fixture parcels.
        Response all = http.get("/api/v1/parcels?limit=100");
        assertEquals(200, all.status(), all.body());
        JsonNode items = all.json().get("items");
        assertEquals(100, items.size());
        assertEquals("PP-000001", items.get(0).get("parcelId").asString());
        assertEquals("PP-000100", items.get(99).get("parcelId").asString());
        assertTrue(all.json().get("nextCursor").isNull(), all.body());

        int pages = 0;
        int total = 0;
        String cursor = null;
        do {
            Response page = http.get("/api/v1/parcels?limit=20" + (cursor == null ? "" : "&cursor=" + cursor));
            assertEquals(200, page.status(), page.body());
            total += page.json().get("items").size();
            JsonNode next = page.json().get("nextCursor");
            cursor = next.isNull() ? null : next.asString();
            pages++;
        } while (cursor != null && pages < 10);
        assertEquals(5, pages);
        assertEquals(100, total);

        Response inTransit = http.get("/api/v1/parcels?status=IN_TRANSIT&limit=100");
        assertEquals(200, inTransit.status(), inTransit.body());
        JsonNode filtered = inTransit.json().get("items");
        assertEquals(40, filtered.size());
        for (int i = 0; i < filtered.size(); i++) {
            assertEquals("IN_TRANSIT", filtered.get(i).get("status").asString());
        }
    }

    @Test
    void requestIdsAreEchoedOnlyWhenTheyMatchTheRule() {
        // Proves: X-Request-Id of 1-64 characters [A-Za-z0-9_-] is echoed; anything else (too long, other characters)
        // or no header gives a fresh UUID; error responses carry the header too.
        String path = "/api/v1/parcels/" + PARCEL + "/tracking";
        assertEquals("req-abc_123", http.get(path, Map.of("X-Request-Id", "req-abc_123")).header("X-Request-Id"));
        String longest = "a".repeat(64);
        assertEquals(longest, http.get(path, Map.of("X-Request-Id", longest)).header("X-Request-Id"));
        String tooLong = "a".repeat(65);
        String uuidPattern = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
        String replaced = http.get(path, Map.of("X-Request-Id", tooLong)).header("X-Request-Id");
        assertTrue(replaced.matches(uuidPattern), "a 65 character id must be replaced by a UUID: " + replaced);
        String badChars = http.get(path, Map.of("X-Request-Id", "bad id;x")).header("X-Request-Id");
        assertTrue(badChars.matches(uuidPattern), "an id with other characters must be replaced by a UUID: " + badChars);
        String first = http.get(path).header("X-Request-Id");
        String second = http.get(path).header("X-Request-Id");
        assertTrue(first.matches(uuidPattern), first);
        assertNotEquals(first, second, "generated ids are unique");
        Response notFound = http.get("/api/v1/parcels/PP-999999/tracking", Map.of("X-Request-Id", "err-id-1"));
        assertEquals(404, notFound.status(), notFound.body());
        assertEquals("err-id-1", notFound.header("X-Request-Id"));
    }

    @Test
    void unknownPathsAnswerTheContractNotFoundBody() {
        // Proves: an unknown path is 404 not_found in the contract error shape for GET and for POST (no 405 from a
        // static resource handler), never a framework error page.
        for (String path : List.of("/no/such/path", "/api/v1/unknown", "/api/v1/parcels/PP-000001/nothing")) {
            Response get = http.get(path);
            assertEquals(404, get.status(), path + " -> " + get.body());
            assertEquals("not_found", get.errorCode(), get.body());
            assertEquals(404, get.json().get("status").intValue());
            assertNotNull(get.json().get("message"), get.body());
            assertNotNull(get.header("X-Request-Id"));
        }
        Response post = http.post("/no/such/path", "{}", Map.of());
        assertEquals(404, post.status(), post.body());
        assertEquals("not_found", post.errorCode(), post.body());
    }

    @Test
    void aWrongMethodAnswersMethodNotAllowed() {
        // Proves: a known path with the wrong method is 405 method_not_allowed in the contract error shape.
        Response delete = http.send("DELETE", "/api/v1/parcels/PP-000001/tracking", null, Map.of());
        assertEquals(405, delete.status(), delete.body());
        assertEquals("method_not_allowed", delete.errorCode(), delete.body());
        Response put = http.send("PUT", "/api/v1/parcels/PP-000001/history", "{}", Map.of());
        assertEquals(405, put.status(), put.body());
        assertEquals("method_not_allowed", put.errorCode(), put.body());
        Response post = http.post("/api/v1/parcels", "{}", Map.of());
        assertEquals(405, post.status(), post.body());
        assertEquals("method_not_allowed", post.errorCode(), post.body());
    }

    @Test
    void healthIsUpAndNotCounted() {
        // Proves: /actuator/health answers {"status":"UP"} and, like /lab/**, is not part of the request statistics.
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertTrue(health.bodyContains("\"status\":\"UP\""), health.body());
        assertNotNull(health.header("X-Request-Id"));
        assertEquals(0, stat("requests.total"), "health and lab calls are not counted");
        http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(1, stat("requests.total"));
    }

    @Test
    void theSharedHttpContractSuitePasses() {
        // Proves: every REST behaviour of brief section 3, as written once in the core suite, holds on WebFlux too.
        List<String> failures = HttpContractSuite.run(http.baseUrl(), TOKEN);
        assertTrue(failures.isEmpty(), "contract failures: " + failures);
    }

    @Test
    void theConsumerV1ContractsHoldForTrackingAndHistory() throws Exception {
        // Proves: the consumer-driven v1 contract files are satisfied by PP-000050 tracking and history (tolerant reader:
        // extra v1.1 fields are fine).
        String dir = System.getProperty("parcelpath.contracts.dir");
        assertNotNull(dir, "surefire must pass -Dparcelpath.contracts.dir (system property)");
        String trackingContract = Files.readString(Path.of(dir).resolve("consumer-v1-tracking.json"));
        String historyContract = Files.readString(Path.of(dir).resolve("consumer-v1-history.json"));
        Response tracking = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        Response history = http.get("/api/v1/parcels/" + PARCEL + "/history");
        assertEquals(200, tracking.status(), tracking.body());
        assertEquals(200, history.status(), history.body());
        List<String> trackingFailures = ContractChecker.check(trackingContract, tracking.body());
        List<String> historyFailures = ContractChecker.check(historyContract, history.body());
        assertTrue(trackingFailures.isEmpty(), "tracking contract: " + trackingFailures);
        assertTrue(historyFailures.isEmpty(), "history contract: " + historyFailures);
        assertFalse(tracking.body().isEmpty());
    }
}
