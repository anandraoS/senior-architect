package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Every invalid input of the read endpoints (brief 3.1): parcel id (including look-alikes a sloppy regular expression would
 * accept), limit, cursor, status filter and the deadline header. Every rejection is the uniform error body with the exact
 * status and code, and a rejected ETA request never reaches the courier. Shared application context.
 */
@Timeout(120)
class ValidationTest extends AbstractMvcTest {

    /** Ids that are plainly not {@code ^PP-[0-9]{6}$}. */
    private static final List<String> BAD_IDS = List.of("PP-00001", "PP-0000001", "pp-000001", "XX-000001", "PP-00000A",
            "PP_000001", "PP--00001", "P-000001", "PP-000001x", "xPP-000001");

    /** Look-alikes: trailing space, leading space, trailing newline (what '$' accepts), Arabic-Indic digits (what \d accepts). */
    private static final List<String> LOOK_ALIKE_IDS = List.of("PP-000001%20", "%20PP-000001", "PP-000001%0A",
            "PP-" + "%D9%A0".repeat(6));

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void anInvalidParcelIdIs400OnEveryParcelEndpoint() {
        // Proves: invalid_parcel_id 400 (before any 404) for tracking, history and eta, for plain bad ids.
        for (String id : BAD_IDS) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Asserts.error(http.get(path), 400, "invalid_parcel_id");
            }
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void lookAlikeParcelIdsAreRejectedToo() {
        // Proves: the id check is an exact match: trailing newline, spaces and non-ASCII digits are 400, never 200 or 404.
        for (String id : LOOK_ALIKE_IDS) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Response response = http.get(path);
                assertEquals(400, response.status(), path + " -> " + response.body());
            }
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void aWellFormedUnknownParcelIs404() {
        // Proves: parcel_not_found 404 for ids of the right format outside the fixture, on every parcel endpoint.
        for (String id : List.of("PP-000101", "PP-000000", "PP-999999")) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Asserts.error(http.get(path), 404, "parcel_not_found");
            }
        }
        assertEquals(0, FAKE.requests(), "an unknown parcel never reaches the courier");
    }

    @Test
    void anInvalidLimitIs400OnHistoryAndList() {
        // Proves: invalid_limit for 0, 101, text, negative, a fraction and a number beyond int.
        for (String limit : List.of("0", "101", "abc", "-1", "1.5", "2147483648")) {
            Asserts.error(http.get(historyPath("PP-000050") + "?limit=" + limit), 400, "invalid_limit");
            Asserts.error(http.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit");
        }
    }

    @Test
    void theLimitBoundariesOneAndOneHundredAreAccepted() {
        // Proves: limit 1 and limit 100 are the inclusive bounds; the effective limit is echoed.
        JsonNode one = Json.tree(http.get(historyPath("PP-000050") + "?limit=1").body());
        assertEquals(1, one.path("items").size());
        assertEquals(1, Json.num(one, "limit"));
        JsonNode hundred = Json.tree(http.get(historyPath("PP-000050") + "?limit=100").body());
        assertEquals(45, hundred.path("items").size());
        assertEquals(100, Json.num(hundred, "limit"));
        assertEquals(1, Json.tree(http.get("/api/v1/parcels?limit=1").body()).path("items").size());
        assertEquals(100, Json.tree(http.get("/api/v1/parcels?limit=100").body()).path("items").size());
    }

    @Test
    void anInvalidHistoryCursorIs400() {
        // Proves: invalid_cursor for garbage, a wrong prefix, a non-numeric, zero or negative seq, and a list cursor.
        String listCursor = Json.str(Json.tree(http.get("/api/v1/parcels?limit=5").body()), "nextCursor");
        for (String cursor : List.of("garbage", "!!!", base64Url("h1:abc"), base64Url("h1:0"), base64Url("h1:-3"),
                base64Url("h1:"), base64Url("x1:5"), base64Url("l1:PP-000001"), listCursor)) {
            Asserts.error(http.get(historyPath("PP-000050") + "?cursor=" + cursor), 400, "invalid_cursor");
        }
    }

    @Test
    void anInvalidListCursorIs400() {
        // Proves: invalid_cursor for garbage, a wrong prefix and a history cursor used on the list.
        String historyCursor = Json.str(Json.tree(http.get(historyPath("PP-000050") + "?limit=5").body()), "nextCursor");
        for (String cursor : List.of("garbage", "!!!", base64Url("h1:5"), base64Url("zz"), base64Url("l1"), historyCursor)) {
            Asserts.error(http.get("/api/v1/parcels?cursor=" + cursor), 400, "invalid_cursor");
        }
    }

    @Test
    void anInvalidStatusFilterIs400() {
        // Proves: invalid_status for unknown names, wrong case, a hyphen and a trailing space (exact upper-case names only).
        for (String status : List.of("LOST", "in_transit", "In_Transit", "IN-TRANSIT", "CREATED%20", "1")) {
            Asserts.error(http.get("/api/v1/parcels?status=" + status), 400, "invalid_status");
        }
    }

    @Test
    void anInvalidDeadlineHeaderIs400AndNeverCallsTheCourier() {
        // Proves: invalid_deadline for 0, above 5000, text, negative, a fraction, an exponent and a huge number.
        for (String value : List.of("0", "5001", "abc", "-1", "1.5", "1e3", "99999999999")) {
            Asserts.error(eta("PP-000050", value), 400, "invalid_deadline");
        }
        assertEquals(0, FAKE.requests(), "a rejected deadline never reaches the courier");
    }

    @Test
    void theDeadlineUpperBoundOf5000IsAccepted() {
        // Proves: 5000 is the inclusive maximum of X-Deadline-Ms (the courier answers at once, so the call is 200).
        Response response = eta("PP-000050", "5000");
        assertEquals(200, response.status(), response.body());
        assertEquals(1, FAKE.requests());
    }

    @Test
    void validationErrorsOfAllKindsUseTheSameBodyShape() {
        // Proves: brief 3.1 error body {status, error, message} with a request id, for one example of every read-side code.
        Asserts.error(http.get(trackingPath("PP-1")), 400, "invalid_parcel_id");
        Asserts.error(http.get(historyPath("PP-000001") + "?limit=0"), 400, "invalid_limit");
        Asserts.error(http.get(historyPath("PP-000001") + "?cursor=garbage"), 400, "invalid_cursor");
        Asserts.error(http.get("/api/v1/parcels?status=LOST"), 400, "invalid_status");
        Asserts.error(http.get(etaPath("PP-000001"), Map.of("X-Deadline-Ms", "0")), 400, "invalid_deadline");
        Asserts.error(http.get(trackingPath("PP-000101")), 404, "parcel_not_found");
    }
}
