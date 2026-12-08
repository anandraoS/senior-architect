package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;
import com.senior.parcelpath.reactive.support.RawHttp;

/**
 * Every {@code invalid_*} answer of brief 3.1 and the courier event validation matrix: authorisation first (401/503), then id,
 * media type, body parsing, field rules and transitions, plus the body-size checks (411 with a raw chunked request, 413).
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveValidationTest extends AbstractReactiveTest {

    private static final String CREATED_PARCEL = "PP-000001";
    private static final String DELIVERED_PARCEL = "PP-000075";
    private static final String VALID_EVENT = eventBody("evt-test-0001", "IN_TRANSIT", "Aster Hub", "Scanned");

    private static void expect(Response response, int status, String code, String label) {
        assertEquals(status, response.status(), label + " -> " + response.body());
        assertEquals(code, response.errorCode(), label + " -> " + response.body());
        assertEquals(status, response.json().get("status").intValue(), label + " body status: " + response.body());
        assertNotNullMessage(response, label);
    }

    private static void assertNotNullMessage(Response response, String label) {
        assertTrue(response.json().get("message") != null && response.json().get("message").isString(),
                label + ": the error body needs a message: " + response.body());
    }

    private static String cursor(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private void expectInvalidRequest(String body, String label) {
        expect(postEvent(CREATED_PARCEL, body), 400, "invalid_request", label);
    }

    @Test
    void malformedParcelIdsAreRejectedOnEveryEndpoint() {
        // Proves: 400 invalid_parcel_id for tracking, history, eta and events, before any 404.
        for (String id : List.of("PP-00000A", "pp-000001", "PP-12345", "PP-1234567", "XX-000001")) {
            expect(http.get("/api/v1/parcels/" + id + "/tracking"), 400, "invalid_parcel_id", "tracking " + id);
            expect(http.get("/api/v1/parcels/" + id + "/history"), 400, "invalid_parcel_id", "history " + id);
            expect(http.get("/api/v1/parcels/" + id + "/eta"), 400, "invalid_parcel_id", "eta " + id);
            expect(postEvent(id, VALID_EVENT), 400, "invalid_parcel_id", "events " + id);
        }
    }

    @Test
    void unknownParcelsAre404ParcelNotFound() {
        // Proves: well-formed ids outside the fixture give 404 parcel_not_found on every endpoint.
        for (String id : List.of("PP-000101", "PP-999999", "PP-000000")) {
            expect(http.get("/api/v1/parcels/" + id + "/tracking"), 404, "parcel_not_found", "tracking " + id);
            expect(http.get("/api/v1/parcels/" + id + "/history"), 404, "parcel_not_found", "history " + id);
            expect(http.get("/api/v1/parcels/" + id + "/eta"), 404, "parcel_not_found", "eta " + id);
            expect(postEvent(id, VALID_EVENT), 404, "parcel_not_found", "events " + id);
        }
        assertEquals(0, COURIER.requests(), "an unknown parcel never reaches the courier");
    }

    @Test
    void limitMustBeBetweenOneAndOneHundred() {
        // Proves: invalid_limit for history and list (0, 101, negative, not a number, not an integer); 1 and 100 are accepted;
        // an empty limit means "absent" in the shared core rule (RequestValidation.limit treats blank as the default 20).
        for (String limit : List.of("0", "101", "-1", "abc", "1.5")) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/history?limit=" + limit), 400, "invalid_limit", "history limit=" + limit);
            expect(http.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit", "list limit=" + limit);
        }
        assertEquals(200, http.get("/api/v1/parcels/" + PARCEL + "/history?limit=1").status());
        assertEquals(200, http.get("/api/v1/parcels?limit=100").status());
        Response emptyLimit = http.get("/api/v1/parcels?limit=");
        assertEquals(200, emptyLimit.status(), emptyLimit.body());
        assertEquals(20, emptyLimit.json().get("limit").intValue(), emptyLimit.body());
    }

    @Test
    void cursorsMustBeWellFormedAndOfTheRightKind() {
        // Proves: invalid_cursor for garbage, a cursor of the other kind, a non-positive or non-numeric sequence number.
        for (String cursor : List.of("not-a-cursor", cursor("l1:PP-000001"), cursor("h1:0"), cursor("h1:-4"),
                cursor("h1:abc"), cursor("x1:5"))) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/history?cursor=" + cursor), 400, "invalid_cursor", "history cursor=" + cursor);
        }
        for (String cursor : List.of("not-a-cursor", cursor("h1:3"), cursor("x1:PP-000001"))) {
            expect(http.get("/api/v1/parcels?cursor=" + cursor), 400, "invalid_cursor", "list cursor=" + cursor);
        }
    }

    @Test
    void statusFilterMustBeAnExactUpperCaseName() {
        // Proves: invalid_status for an unknown or lower-case name; an empty status means no filter.
        expect(http.get("/api/v1/parcels?status=SHIPPED"), 400, "invalid_status", "status=SHIPPED");
        expect(http.get("/api/v1/parcels?status=in_transit"), 400, "invalid_status", "status=in_transit");
        assertEquals(200, http.get("/api/v1/parcels?status=").status());
        assertEquals(200, http.get("/api/v1/parcels?status=DELIVERED").status());
    }

    @Test
    void deadlineHeaderMustBeBetweenOneAndFiveThousand() {
        // Proves: invalid_deadline for 0, 5001, negative and non-numeric X-Deadline-Ms (checked before any courier call).
        for (String value : List.of("0", "5001", "-1", "abc", "1.5")) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", value)), 400, "invalid_deadline",
                    "X-Deadline-Ms: " + value);
        }
        assertEquals(0, COURIER.requests(), "an invalid deadline never reaches the courier");
    }

    @Test
    void theCourierTokenIsCheckedBeforeEverythingElse() {
        // Proves: a missing or wrong token is 401 unauthorized even with an invalid id or an invalid body; with the right
        // token the id is checked next.
        String path = "/api/v1/parcels/BAD-ID/events";
        expect(http.post(path, VALID_EVENT, Map.of()), 401, "unauthorized", "no token");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", "wrong-token-value-0000")), 401, "unauthorized", "wrong token");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", "x")), 401, "unauthorized", "short wrong token");
        expect(http.post("/api/v1/parcels/" + CREATED_PARCEL + "/events", "{not json", Map.of()), 401, "unauthorized",
                "no token, malformed body");
        expect(postEvent("BAD-ID", VALID_EVENT), 400, "invalid_parcel_id", "right token, bad id");
        assertEquals(383, trackingService.eventCount(), "no rejected request appended an event");
    }

    @Test
    void aValidEventIsCreatedThenReplayedWithoutAppending() {
        // Proves: 201 replayed false and the count grows by one; the same eventId with the same content is 200 replayed
        // true and appends nothing; the same eventId with other content is 409 event_id_reused.
        int before = http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue();
        Response created = postEvent(CREATED_PARCEL, VALID_EVENT);
        assertEquals(201, created.status(), created.body());
        assertFalse(created.json().get("replayed").booleanValue(), created.body());
        assertEquals("evt-test-0001", created.json().get("eventId").asString());
        assertEquals(before + 1, created.json().get("event").get("seq").intValue(), created.body());
        assertEquals(before + 1, http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue());

        Response replay = postEvent(CREATED_PARCEL, VALID_EVENT);
        assertEquals(200, replay.status(), replay.body());
        assertTrue(replay.json().get("replayed").booleanValue(), replay.body());
        assertEquals(before + 1, http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue());

        Response reused = postEvent(CREATED_PARCEL, eventBody("evt-test-0001", "IN_TRANSIT", "Birch Depot", "Scanned"));
        expect(reused, 409, "event_id_reused", "same eventId, different content");
    }

    @Test
    void fieldRuleViolationsAreInvalidRequest() {
        // Proves: missing, malformed, over-long and wrongly typed fields and unknown properties are 400 invalid_request.
        expectInvalidRequest("{\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}", "missing eventId");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"location\":\"Aster Hub\"}", "missing status");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\"}", "missing location");
        expectInvalidRequest(eventBody("abc", "IN_TRANSIT", "Aster Hub", null), "eventId too short");
        expectInvalidRequest(eventBody("bad id!!!!", "IN_TRANSIT", "Aster Hub", null), "eventId with other characters");
        expectInvalidRequest(eventBody("e".repeat(65), "IN_TRANSIT", "Aster Hub", null), "eventId too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "", null), "empty location");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Hub<script>", null), "location with markup characters");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "L".repeat(61), null), "location too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "n".repeat(201)), "note too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "bell\\u0007"), "note with a control character");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "line\\nbreak"), "note with a line break");
        expectInvalidRequest("{\"eventId\":12345678,\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}", "eventId is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":7,\"location\":\"Aster Hub\"}", "status is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":{\"a\":1},\"location\":\"Aster Hub\"}", "status is an object");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":null}", "location is null");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":5}",
                "note is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"extra\":\"x\"}",
                "unknown property");
        expectInvalidRequest("[]", "body is an array");
        expectInvalidRequest("\"text\"", "body is a string");
        expectInvalidRequest("42", "body is a number");
        expectInvalidRequest("null", "body is null");
        assertEquals(0, trackingService.eventCount() - 383, "no rejected request appended an event");
    }

    @Test
    void statusNamesAndTransitionsAreChecked() {
        // Proves: an unknown or lower-case status name is 400 invalid_status; a valid name that may not follow is 409
        // invalid_transition (CREATED to DELIVERED, anything after DELIVERED).
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0003", "TELEPORTED", "Aster Hub", null)), 400, "invalid_status",
                "unknown status");
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0003", "in_transit", "Aster Hub", null)), 400, "invalid_status",
                "lower-case status");
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0004", "DELIVERED", "Aster Hub", null)), 409, "invalid_transition",
                "CREATED to DELIVERED");
        expect(postEvent(DELIVERED_PARCEL, eventBody("evt-test-0005", "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition",
                "after DELIVERED");
    }

    @Test
    void malformedJsonIsRejected() {
        // Proves: syntax errors and trailing garbage are 400 malformed_json (not invalid_request).
        expect(postEvent(CREATED_PARCEL, "{\"eventId\":"), 400, "malformed_json", "truncated");
        expect(postEvent(CREATED_PARCEL, "{not json}"), 400, "malformed_json", "not json");
        expect(postEvent(CREATED_PARCEL, VALID_EVENT + " trailing"), 400, "malformed_json", "trailing garbage");
        expect(postEvent(CREATED_PARCEL, VALID_EVENT + VALID_EVENT), 400, "malformed_json", "two documents");
        expect(postEvent(CREATED_PARCEL, "{\"eventId\":\"evt-test-0001\",\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\","
                + "\"location\":\"Aster Hub\"}"), 400, "malformed_json", "duplicate key (as in the MVC runtime)");
        expect(postEvent(CREATED_PARCEL, ""), 400, "malformed_json", "empty body");
    }

    @Test
    void onlyApplicationJsonIsAccepted() {
        // Proves: other media types are 415 unsupported_media_type (after the token and id checks); application/json with
        // a charset parameter is accepted.
        String path = "/api/v1/parcels/" + CREATED_PARCEL + "/events";
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "text/plain")), 415,
                "unsupported_media_type", "text/plain");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/xml")), 415,
                "unsupported_media_type", "application/xml");
        expect(http.post(path, VALID_EVENT, Map.of("Content-Type", "text/plain")), 401, "unauthorized", "415 comes after 401");
        expect(http.post("/api/v1/parcels/BAD-ID/events", VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "text/plain")),
                400, "invalid_parcel_id", "415 comes after the id check");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/json; charset=ISO-8859-1")),
                415, "unsupported_media_type", "a charset other than UTF-8");
        Response accepted = http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void aChunkedBodyWithoutContentLengthIs411() throws IOException {
        // Proves: a POST under /api/v1/ without Content-Length (chunked transfer, raw socket) is 411 length_required.
        String request = "POST /api/v1/parcels/" + CREATED_PARCEL + "/events HTTP/1.1\r\n"
                + "Host: 127.0.0.1\r\n"
                + "X-Courier-Token: " + TOKEN + "\r\n"
                + "Content-Type: application/json\r\n"
                + "Transfer-Encoding: chunked\r\n"
                + "\r\n"
                + "5\r\nhello\r\n0\r\n\r\n";
        String response = RawHttp.roundTrip(port, request, 5_000);
        assertEquals(411, RawHttp.statusOf(response), response);
        assertTrue(response.contains("length_required"), response);
        assertTrue(response.toLowerCase().contains("x-request-id:"), response);
    }

    @Test
    void theBodyLimitIsExactlySixteenKilobytes() {
        // Proves: a declared length of 16385 bytes is 413 payload_too_large (even without a token: the limit is checked
        // first); a body of exactly 16384 bytes passes the limit and is then judged on content (note too long: 400).
        String prefix = "{\"eventId\":\"evt-test-0006\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"";
        String exact = prefix + "a".repeat(16384 - prefix.length() - 2) + "\"}";
        assertEquals(16384, exact.length());
        String over = prefix + "a".repeat(16385 - prefix.length() - 2) + "\"}";
        assertEquals(16385, over.length());

        expect(postEvent(CREATED_PARCEL, over), 413, "payload_too_large", "16385 bytes");
        expect(http.post("/api/v1/parcels/" + CREATED_PARCEL + "/events", over, Map.of()), 413, "payload_too_large",
                "16385 bytes without token");
        expect(postEvent(CREATED_PARCEL, exact), 400, "invalid_request", "16384 bytes pass the limit");
    }
}
