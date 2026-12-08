package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The REST contract of brief 3.1 on the happy paths: exact tracking fields of three fixture parcels (brief 4), the v1.1
 * additions, caching and request-id headers, unknown paths and wrong methods, and the parcel list with its filters.
 * Shared application context.
 */
@Timeout(120)
class RestApiTest extends AbstractMvcTest {

    private static final List<String> HUBS = List.of("Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub",
            "Fern Depot", "Gale Hub", "Heath Depot", "Iris Hub", "Juniper Depot", "Kestrel Hub", "Linden Depot");

    @Test
    void trackingOfCreatedParcelHasTheExactFields() {
        // Proves: PP-000001 (i=1): CREATED, Eastmere -> Highfield, 237 g, CR-02, one event, estimate createdAt + 72 h.
        Response response = http.get(trackingPath("PP-000001"));
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("application/json"), response.headers().toString());
        JsonNode body = Json.tree(response.body());
        assertEquals("PP-000001", Json.str(body, "parcelId"));
        assertEquals("CREATED", Json.str(body, "status"));
        assertEquals("Eastmere", Json.str(body, "origin"));
        assertEquals("Highfield", Json.str(body, "destination"));
        assertEquals(237, Json.num(body, "weightGrams"));
        assertEquals(1, Json.num(body, "eventCount"));
        assertEquals("CR-02", Json.str(body, "courierId"));
        assertEquals("2026-01-04T00:00:00Z", Json.str(body, "estimatedDelivery"));
        JsonNode last = body.path("lastEvent");
        assertEquals(1, Json.num(last, "seq"));
        assertEquals("CREATED", Json.str(last, "status"));
        assertEquals("Eastmere", Json.str(last, "location"));
        assertEquals("Label created", Json.str(last, "note"));
        assertEquals("2026-01-01T00:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingOfTheSpecialParcelHasFortyFiveEvents() {
        // Proves: PP-000050 (i=50): IN_TRANSIT, Southgate -> Lakeside, 2050 g, CR-01, 45 events, last event 22 h after creation.
        JsonNode body = tracking("PP-000050");
        assertEquals("PP-000050", Json.str(body, "parcelId"));
        assertEquals("IN_TRANSIT", Json.str(body, "status"));
        assertEquals("Southgate", Json.str(body, "origin"));
        assertEquals("Lakeside", Json.str(body, "destination"));
        assertEquals(2050, Json.num(body, "weightGrams"));
        assertEquals(45, Json.num(body, "eventCount"));
        assertEquals("CR-01", Json.str(body, "courierId"));
        // createdAt = 2026-01-01T00:00:00Z + 49 h
        assertEquals("2026-01-06T01:00:00Z", Json.str(body, "estimatedDelivery"));
        JsonNode last = body.path("lastEvent");
        assertEquals(45, Json.num(last, "seq"));
        assertEquals("IN_TRANSIT", Json.str(last, "status"));
        assertEquals("Scanned at hub", Json.str(last, "note"));
        assertTrue(HUBS.contains(Json.str(last, "location")), "the location is one of the hubs: " + Json.str(last, "location"));
        // event 45 (k = 44) is 44 * 30 minutes = 22 h after createdAt 2026-01-03T01:00:00Z
        assertEquals("2026-01-03T23:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingOfADeliveredParcelHasNullEstimateAndKeepsTheCourier() {
        // Proves: v1.1 additions: courierId is present, estimatedDelivery is the JSON null (property kept) for DELIVERED.
        Response response = http.get(trackingPath("PP-000100"));
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"estimatedDelivery\":null"), "the property is kept with a null value: " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("DELIVERED", Json.str(body, "status"));
        assertEquals("Highfield", Json.str(body, "origin"));
        assertEquals("Riverton", Json.str(body, "destination"));
        assertEquals(3900, Json.num(body, "weightGrams"));
        assertEquals("CR-01", Json.str(body, "courierId"));
        assertTrue(body.path("estimatedDelivery").isNull(), response.body());
        assertEquals(3, Json.num(body, "eventCount"));
        JsonNode last = body.path("lastEvent");
        assertEquals(3, Json.num(last, "seq"));
        assertEquals("DELIVERED", Json.str(last, "status"));
        assertEquals("Riverton", Json.str(last, "location"));
        assertEquals("Delivered to recipient", Json.str(last, "note"));
        assertEquals("2026-01-05T04:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingPropertiesAreWrittenInRecordComponentOrder() {
        // Proves: JSON property order is the record component order of TrackingView (brief 3.1).
        String body = http.get(trackingPath("PP-000050")).body();
        List<String> order = List.of("parcelId", "status", "origin", "destination", "weightGrams", "eventCount", "lastEvent",
                "courierId", "estimatedDelivery");
        int previous = -1;
        for (String property : order) {
            int position = body.indexOf("\"" + property + "\":");
            assertTrue(position > previous, property + " must come after the previous property in " + body);
            previous = position;
        }
    }

    @Test
    void trackingAndHistoryAreNeverCached() {
        // Proves: Cache-Control: no-store on tracking and history (brief 3.1).
        assertEquals("no-store", http.get(trackingPath("PP-000001")).header("Cache-Control"));
        assertEquals("no-store", http.get(historyPath("PP-000001")).header("Cache-Control"));
    }

    @Test
    void aRequestIdIsGeneratedWhenNoneIsSent() {
        // Proves: every response carries X-Request-Id; without an incoming one it is a UUID (success and error responses).
        String uuid = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
        String ok = http.get(trackingPath("PP-000001")).header("X-Request-Id");
        String error = http.get(trackingPath("PP-000101")).header("X-Request-Id");
        assertNotNull(ok);
        assertNotNull(error);
        assertTrue(ok.matches(uuid), "a generated id is a UUID: " + ok);
        assertTrue(error.matches(uuid), "a generated id is a UUID: " + error);
        assertNotEquals(ok, error, "two requests get two ids");
    }

    @Test
    void aValidIncomingRequestIdIsEchoed() {
        // Proves: an incoming X-Request-Id of 1-64 characters [A-Za-z0-9_-] is echoed, at both ends of the length range.
        String longest = "a1_-".repeat(16);
        assertEquals(64, longest.length());
        for (String id : List.of("r", "req-2026_ABC-0001", longest)) {
            Response response = http.get(trackingPath("PP-000001"), Map.of("X-Request-Id", id));
            assertEquals(200, response.status(), response.body());
            assertEquals(id, response.header("X-Request-Id"));
        }
    }

    @Test
    void anInvalidIncomingRequestIdIsReplaced() {
        // Proves: 65 characters or a character outside [A-Za-z0-9_-] is not echoed (no header injection, no log forging).
        for (String id : List.of("x".repeat(65), "has space", "semi;colon", "dot.dot", "slash/slash")) {
            Response response = http.get(trackingPath("PP-000001"), Map.of("X-Request-Id", id));
            assertEquals(200, response.status(), response.body());
            String answered = response.header("X-Request-Id");
            assertNotNull(answered, "the response still carries an id for '" + id + "'");
            assertNotEquals(id, answered, "'" + id + "' must be replaced");
            assertEquals(36, answered.length(), "the replacement is a UUID: " + answered);
        }
    }

    @Test
    void anUnknownPathIs404NotFound() {
        // Proves: unknown path 404 not_found with the uniform error body (not a Spring white label page).
        Asserts.error(http.get("/api/v1/nothing-here"), 404, "not_found");
        Asserts.error(http.get("/nowhere"), 404, "not_found");
        Asserts.error(http.get("/api/v1/parcels/PP-000001/unknown"), 404, "not_found");
    }

    @Test
    void aWrongMethodIs405MethodNotAllowed() {
        // Proves: a mapped path with the wrong method answers 405 method_not_allowed.
        Asserts.error(http.send("POST", trackingPath("PP-000001"), "{}", Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("DELETE", trackingPath("PP-000001"), null, Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("PUT", "/api/v1/parcels", "{}", Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("GET", eventsPath("PP-000001"), null, Map.of()), 405, "method_not_allowed");
    }

    @Test
    void theHealthEndpointIsUp() {
        // Proves: GET /actuator/health answers 200 {"status":"UP"}.
        Response response = http.get("/actuator/health");
        assertEquals(200, response.status(), response.body());
        assertEquals("UP", Json.str(Json.tree(response.body()), "status"));
    }

    @Test
    void theHistoryOfAOneEventParcelIsOnePageWithoutCursor() {
        // Proves: history shape: parcelId, items oldest first, nextCursor null, limit echoes the default 20.
        Response response = http.get(historyPath("PP-000001"));
        assertEquals(200, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("PP-000001", Json.str(body, "parcelId"));
        assertEquals(1, body.path("items").size());
        assertEquals(1, Json.num(body.path("items").get(0), "seq"));
        assertEquals("CREATED", Json.str(body.path("items").get(0), "status"));
        assertTrue(body.path("nextCursor").isNull(), "nextCursor is the JSON null on the last page: " + response.body());
        assertTrue(response.bodyContains("\"nextCursor\":null"), response.body());
        assertEquals(20, Json.num(body, "limit"));
    }

    @Test
    void theListReturnsTheFirstPageOfTwentyInIdOrder() {
        // Proves: GET /api/v1/parcels: ascending id, default limit 20, a cursor because more parcels follow.
        Response response = http.get("/api/v1/parcels");
        assertEquals(200, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        JsonNode items = body.path("items");
        assertEquals(20, items.size());
        assertEquals(20, Json.num(body, "limit"));
        assertNotNull(Json.str(body, "nextCursor"), "a cursor is expected: " + response.body());
        assertEquals("PP-000001", Json.str(items.get(0), "parcelId"));
        assertEquals("PP-000020", Json.str(items.get(19), "parcelId"));
        JsonNode first = items.get(0);
        assertEquals("CREATED", Json.str(first, "status"));
        assertEquals("Eastmere", Json.str(first, "origin"));
        assertEquals("Highfield", Json.str(first, "destination"));
    }

    @Test
    void theListSummaryHasOnlyTheFourSummaryProperties() {
        // Proves: ParcelSummary carries parcelId, status, origin, destination in this order and nothing else.
        String body = http.get("/api/v1/parcels?limit=1").body();
        assertTrue(body.startsWith("{\"items\":[{\"parcelId\":\"PP-000001\",\"status\":\"CREATED\",\"origin\":\"Eastmere\","
                + "\"destination\":\"Highfield\"}],\"nextCursor\":\""), body);
    }

    @Test
    void aLimitOfOneHundredReturnsAllParcelsInOnePage() {
        // Proves: brief 4: limit=100 returns the 100 fixture parcels, nextCursor null.
        JsonNode body = Json.tree(http.get("/api/v1/parcels?limit=100").body());
        assertEquals(100, body.path("items").size());
        assertTrue(body.path("nextCursor").isNull());
        assertEquals(100, Json.num(body, "limit"));
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            ids.add(Json.str(body.path("items").get(i), "parcelId"));
        }
        assertEquals(100, ids.size(), "no duplicates");
        assertEquals("PP-000100", Json.str(body.path("items").get(99), "parcelId"));
    }

    @Test
    void theStatusFilterSelectsThirtyFortyAndThirtyParcels() {
        // Proves: brief 4 fixture counts through the status filter: 30 CREATED, 40 IN_TRANSIT, 30 DELIVERED.
        Map<String, Integer> expected = Map.of("CREATED", 30, "IN_TRANSIT", 40, "DELIVERED", 30);
        for (Map.Entry<String, Integer> entry : expected.entrySet()) {
            Response response = http.get("/api/v1/parcels?status=" + entry.getKey() + "&limit=100");
            assertEquals(200, response.status(), response.body());
            JsonNode items = Json.tree(response.body()).path("items");
            assertEquals(entry.getValue().intValue(), items.size(), entry.getKey());
            for (int i = 0; i < items.size(); i++) {
                assertEquals(entry.getKey(), Json.str(items.get(i), "status"));
            }
        }
    }

    @Test
    void anEmptyStatusFilterAndAMissingOneBehaveTheSame() {
        // Proves: RequestValidation.statusFilter: null or empty means no filter.
        JsonNode none = Json.tree(http.get("/api/v1/parcels?limit=100").body());
        JsonNode empty = Json.tree(http.get("/api/v1/parcels?status=&limit=100").body());
        assertEquals(none, empty);
        assertFalse(empty.path("items").size() == 0);
        assertNull(Json.str(empty, "nextCursor"));
    }
}
