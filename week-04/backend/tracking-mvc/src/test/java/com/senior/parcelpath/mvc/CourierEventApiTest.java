package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.RawHttp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The courier event endpoint {@code POST /api/v1/parcels/{id}/events} (brief 3.1): the order of the checks (token, id, body,
 * fields, transition), every rejection with its exact status and code, idempotent replays by eventId, the transition rules,
 * and the 411 and 413 body-size rules. The 503 case (token not configured) is in SecureDefaultsTest. Shared application
 * context; the state is reset before every test.
 */
@Timeout(120)
class CourierEventApiTest extends AbstractMvcTest {

    private static final String EVENTS_PATH = eventsPath("PP-000001");

    private Response post(String parcelId, String body, Map<String, String> headers) {
        return http.post(eventsPath(parcelId), body, headers);
    }

    private static Map<String, String> tokenAnd(String name, String value) {
        return Map.of("X-Courier-Token", COURIER_TOKEN, name, value);
    }

    private void assertEventCount(String parcelId, int expected, String when) {
        assertEquals(expected, Json.num(tracking(parcelId), "eventCount"), "eventCount of " + parcelId + " " + when);
    }

    @Test
    void aMissingTokenIs401() {
        // Proves: unauthorized 401 without X-Courier-Token, and nothing is stored.
        Response response = post("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "x"), Map.of());
        Asserts.error(response, 401, "unauthorized");
        assertEventCount("PP-000001", 1, "after the refused event");
    }

    @Test
    void aWrongTokenIs401() {
        // Proves: unauthorized 401 for a wrong token, including one of the right length and a one-character token.
        for (String token : List.of("test-courier-token-0002", "x", "test-courier-token-0001-extra", " ")) {
            Response response = post("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "x"),
                    Map.of("X-Courier-Token", token));
            Asserts.error(response, 401, "unauthorized");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void authorisationIsCheckedBeforeTheIdAndTheBody() {
        // Proves: order of checks: 401 beats an invalid id, a malformed body and a wrong media type.
        Asserts.error(post("PP-1", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null), Map.of()), 401, "unauthorized");
        Asserts.error(post("PP-000001", "{\"eventId\":", Map.of()), 401, "unauthorized");
        Asserts.error(post("PP-000001", "x", Map.of("Content-Type", "text/plain")), 401, "unauthorized");
    }

    @Test
    void theIdIsCheckedBeforeTheBody() {
        // Proves: order of checks: an invalid id is 400 invalid_parcel_id even when the body is malformed; an unknown id is 404.
        Asserts.error(post("PP-1", "{\"eventId\":", tokenAnd("X-Probe", "1")), 400, "invalid_parcel_id");
        Asserts.error(postEvent("PP-000101", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 404, "parcel_not_found");
    }

    @Test
    void aWrongMediaTypeIs415() {
        // Proves: unsupported_media_type 415 for text/plain and application/xml; JSON with a charset is accepted.
        String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
        for (String type : List.of("text/plain", "application/xml")) {
            Asserts.error(post("PP-000001", body, tokenAnd("Content-Type", type)), 415, "unsupported_media_type");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
        Response accepted = post("PP-000001", body, tokenAnd("Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void malformedJsonIs400MalformedJson() {
        // Proves: malformed_json 400 for a truncated document and for text that is not JSON at all.
        for (String body : List.of("{\"eventId\":", "not json", "{'eventId':'single quotes'}")) {
            Asserts.error(postEvent("PP-000001", body), 400, "malformed_json");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void anUnknownPropertyIs400InvalidRequest() {
        // Proves: the strict reader (ADR-012): a property that is not part of the body is rejected, nothing is stored.
        String body = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\","
                + "\"priority\":1}";
        Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        assertEventCount("PP-000001", 1, "after the refused event");
    }

    @Test
    void missingRequiredPropertiesAre400InvalidRequest() {
        // Proves: eventId, status and location are required; an empty object and a JSON array are not events.
        String id = uniqueEventId();
        List<String> bodies = List.of(
                "{\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\"}",
                "{}",
                "[]");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
    }

    @Test
    void wrongPropertyTypesAre400InvalidRequest() {
        // Proves: no lenient coercion: a number or an object where text is required is invalid_request.
        String id = uniqueEventId();
        List<String> bodies = List.of(
                "{\"eventId\":12345678,\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":123}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":[\"Aster Hub\"]}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":42}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":{\"name\":\"Aster Hub\"}}");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
    }

    @Test
    void fieldRuleViolationsAre400InvalidRequest() {
        // Proves: eventId ^[A-Za-z0-9._-]{8,64}$, location ^[A-Za-z0-9 .,'-]{1,60}$, note at most 200 characters without
        // control characters.
        String ok = uniqueEventId();
        List<String> bodies = List.of(
                eventJson("short", "IN_TRANSIT", "Aster Hub", null),
                eventJson("x".repeat(65), "IN_TRANSIT", "Aster Hub", null),
                eventJson("bad id with spaces!", "IN_TRANSIT", "Aster Hub", null),
                eventJson(ok, "IN_TRANSIT", "", null),
                eventJson(ok, "IN_TRANSIT", "L".repeat(61), null),
                eventJson(ok, "IN_TRANSIT", "<script>", null),
                eventJson(ok, "IN_TRANSIT", "Aster Hub", "n".repeat(201)),
                "{\"eventId\":\"" + ok + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"bell\\u0007here\"}");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void theLimitsOfTheFieldRulesAreAccepted() {
        // Proves: the inclusive bounds: eventId of 8 and of 64 characters, location of 60, note of 200 characters.
        assertEquals(201, postEvent("PP-000001", eventJson("a".repeat(8), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson("b".repeat(64), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "L".repeat(60), "n".repeat(200))).status());
        assertEventCount("PP-000001", 4, "after three accepted events");
    }

    @Test
    void anUnknownStatusNameIs400InvalidStatus() {
        // Proves: invalid_status 400 for a name that is not a status; the names are exact upper case.
        for (String status : List.of("LOST", "in_transit", "ARRIVED")) {
            Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), status, "Aster Hub", null)), 400, "invalid_status");
        }
    }

    @Test
    void createdCannotBePostedAsAnEvent() {
        // Proves: CREATED is a valid status name that may never follow anything: 409 invalid_transition.
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "CREATED", "Aster Hub", null)), 409, "invalid_transition");
        Asserts.error(postEvent("PP-000050", eventJson(uniqueEventId(), "CREATED", "Aster Hub", null)), 409, "invalid_transition");
    }

    @Test
    void aValidEventIs201AndTheReplayIs200WithoutAppending() {
        // Proves: ADR-014: 201 replayed=false, then the identical request 200 replayed=true; the count grows only once.
        String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "left the origin hub");
        Response created = postEvent("PP-000001", body);
        assertEquals(201, created.status(), created.body());
        JsonNode createdBody = Json.tree(created.body());
        assertEquals(false, createdBody.path("replayed").booleanValue(), created.body());
        assertNotNull(Json.str(createdBody, "eventId"));
        JsonNode event = createdBody.path("event");
        assertEquals(2, Json.num(event, "seq"));
        assertEquals("IN_TRANSIT", Json.str(event, "status"));
        assertEquals("Aster Hub", Json.str(event, "location"));
        assertEquals("left the origin hub", Json.str(event, "note"));
        assertNotNull(Json.str(event, "occurredAt"));
        assertEventCount("PP-000001", 2, "after the first post");

        Response replay = postEvent("PP-000001", body);
        assertEquals(200, replay.status(), replay.body());
        JsonNode replayBody = Json.tree(replay.body());
        assertEquals(true, replayBody.path("replayed").booleanValue(), replay.body());
        assertEquals(2, Json.num(replayBody.path("event"), "seq"), "the replay returns the stored event");
        assertEventCount("PP-000001", 2, "after the replay");
    }

    @Test
    void anAcceptedEventChangesTheStatusTheCountAndTheLastEvent() {
        // Proves: the parcel view follows the events: CREATED -> IN_TRANSIT -> DELIVERED, count and last event updated.
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Birch Depot", "scanned")).status());
        JsonNode inTransit = tracking("PP-000001");
        assertEquals("IN_TRANSIT", Json.str(inTransit, "status"));
        assertEquals(2, Json.num(inTransit, "eventCount"));
        assertEquals("Birch Depot", Json.str(inTransit.path("lastEvent"), "location"));
        assertEquals(2, Json.num(inTransit.path("lastEvent"), "seq"));
        assertEquals("CR-02", Json.str(inTransit, "courierId"));

        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", "handed over")).status());
        JsonNode delivered = tracking("PP-000001");
        assertEquals("DELIVERED", Json.str(delivered, "status"));
        assertEquals(3, Json.num(delivered, "eventCount"));
        assertEquals("DELIVERED", Json.str(delivered.path("lastEvent"), "status"));

        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition");
        assertEventCount("PP-000001", 3, "after the refused transition");
    }

    @Test
    void aNullOrMissingNoteIsStoredAsAnEmptyString() {
        // Proves: brief 3.1: note is optional and null is stored as the empty string (in the reply and in the history).
        Response omitted = postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null));
        assertEquals(201, omitted.status(), omitted.body());
        assertEquals("", Json.str(Json.tree(omitted.body()).path("event"), "note"), omitted.body());
        String explicitNull = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":null}";
        Response nulled = postEvent("PP-000001", explicitNull);
        assertEquals(201, nulled.status(), nulled.body());
        assertEquals("", Json.str(Json.tree(nulled.body()).path("event"), "note"), nulled.body());
        JsonNode items = Json.tree(http.get(historyPath("PP-000001")).body()).path("items");
        assertEquals(3, items.size());
        assertEquals("", Json.str(items.get(2), "note"));
    }

    @Test
    void anAcceptedEventIsVisibleInTheHistory() {
        // Proves: the event is appended at the end of the history with the next seq and the posted values.
        assertEquals(201, postEvent("PP-000050", eventJson(uniqueEventId(), "IN_TRANSIT", "Gale Hub", "extra scan")).status());
        JsonNode page = Json.tree(http.get(historyPath("PP-000050") + "?limit=100").body());
        JsonNode items = page.path("items");
        assertEquals(46, items.size());
        JsonNode last = items.get(45);
        assertEquals(46, Json.num(last, "seq"));
        assertEquals("IN_TRANSIT", Json.str(last, "status"));
        assertEquals("Gale Hub", Json.str(last, "location"));
        assertEquals("extra scan", Json.str(last, "note"));
    }

    @Test
    void theSameEventIdWithDifferentContentIs409EventIdReused() {
        // Proves: ADR-014: same eventId but another location, note or status is event_id_reused 409; the count is unchanged.
        String id = uniqueEventId();
        assertEquals(201, postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Aster Hub", "first")).status());
        Asserts.error(postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Birch Depot", "first")), 409, "event_id_reused");
        Asserts.error(postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Aster Hub", "second")), 409, "event_id_reused");
        Asserts.error(postEvent("PP-000001", eventJson(id, "DELIVERED", "Aster Hub", "first")), 409, "event_id_reused");
        assertEventCount("PP-000001", 2, "after the refused reuses");
    }

    @Test
    void aDeliveredParcelRefusesFurtherEvents() {
        // Proves: DELIVERED -> nothing: IN_TRANSIT and DELIVERED after DELIVERED are invalid_transition 409.
        Asserts.error(postEvent("PP-000100", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition");
        Asserts.error(postEvent("PP-000100", eventJson(uniqueEventId(), "DELIVERED", "Riverton", null)), 409, "invalid_transition");
        assertEventCount("PP-000100", 3, "after the refused events");
    }

    @Test
    void aCreatedParcelCannotBeDeliveredDirectlyAndDeliveryHappensOnce() {
        // Proves: the transition table: CREATED -> DELIVERED is refused, CREATED -> IN_TRANSIT -> DELIVERED is accepted,
        // and a further DELIVERED (with a new event id) is refused.
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)), 409, "invalid_transition");
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)).status());
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)), 409, "invalid_transition");
    }

    @Test
    void aRequestWithoutContentLengthIs411() throws IOException {
        // Proves: length_required 411 for a chunked request (no Content-Length); sent on a raw socket because
        // java.net.http always sets the length. The check C-15 is the BodyLimitFilter.
        String json = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
        int length = json.getBytes(StandardCharsets.UTF_8).length;
        String request = "POST " + EVENTS_PATH +" HTTP/1.1\r\n"
                + "Host: 127.0.0.1:" + runtimeInfo.restPort() + "\r\n"
                + "X-Courier-Token: " + COURIER_TOKEN + "\r\n"
                + "Content-Type: application/json\r\n"
                + "Transfer-Encoding: chunked\r\n"
                + "Connection: close\r\n\r\n"
                + Integer.toHexString(length) + "\r\n" + json + "\r\n0\r\n\r\n";
        String raw = RawHttp.roundTrip(runtimeInfo.restPort(), request, Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(raw), raw);
        assertTrue(raw.contains("\"error\":\"length_required\""), raw);
        assertEventCount("PP-000001", 1, "after the refused request");
    }

    @Test
    void aBodyOverTheLimitIs413() {
        // Proves: payload_too_large 413 for a body of 16385 bytes (limit 16384), nothing stored.
        Response response = postEvent("PP-000001", bodyOfExactly(16385));
        Asserts.error(response, 413, "payload_too_large");
        assertEventCount("PP-000001", 1, "after the refused request");
    }

    @Test
    void aBodyExactlyAtTheLimitIsNotTooLarge() {
        // Proves: the limit is "over 16384 bytes": a body of exactly 16384 bytes is read and then fails the field rule on
        // the 16 KB note (400 invalid_request), not 413.
        Response response = postEvent("PP-000001", bodyOfExactly(16384));
        assertFalse(response.status() == 413, "16384 bytes are allowed: " + response.body());
        Asserts.error(response, 400, "invalid_request");
    }

    /** A JSON event body whose note makes the UTF-8 size exactly {@code bytes}. */
    private static String bodyOfExactly(int bytes) {
        String prefix = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"";
        String suffix = "\"}";
        int padding = bytes - prefix.getBytes(StandardCharsets.UTF_8).length - suffix.length();
        String body = prefix + "a".repeat(padding) + suffix;
        assertEquals(bytes, body.getBytes(StandardCharsets.UTF_8).length);
        return body;
    }
}
