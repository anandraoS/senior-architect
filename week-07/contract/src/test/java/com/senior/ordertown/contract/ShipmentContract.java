package com.senior.ordertown.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.ordertown.contract.ContractClient.Response;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Shared black-box contract suite of the extracted fulfilment service (role: the executable definition of the HTTP
 * contract of brief section 3.2, run against {@code apps/fulfilment-service} with {@code fulfilment.lab.enabled=true}).
 *
 * <p>Like {@link OrderTownContract} it uses only HTTP ({@link ContractClient}) and has no Spring import. Every test
 * starts from an empty service in mode {@code NORMAL} ({@code @BeforeEach}: {@code POST /lab/reset}, then
 * {@code POST /lab/mode?name=NORMAL}) and {@code @AfterEach} sets the mode back to {@code NORMAL}, so a sticky
 * {@code FAIL}, {@code SLOW} or {@code EVOLVED} mode can never leak into the next test.
 *
 * <p>The {@code SLOW} mode is tested for CORRECTNESS ONLY: its delay is the service property
 * {@code fulfilment.lab.slow-ms}, which this suite cannot set, so no elapsed-time bound is asserted (the bounded
 * timeout of the monolith's client is covered by scenario S07-10 and by {@code LabModesTest}). GENERATED / NOT
 * EXECUTED.
 */
public abstract class ShipmentContract {

    private static final String SHIPMENTS = "/api/v1/shipments";
    /** The header every lab POST must carry (brief section 3.2, same lab guard as the monolith). */
    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");

    private static final Pattern SHIPMENT_ID = Pattern.compile("^SHP-[0-9]{6}$");
    private static final Pattern TRACKING = Pattern.compile("^TRK-[0-9]{6}$");

    private static final List<String> ERROR_FIELDS = List.of("status", "error", "message");
    private static final List<String> SHIPMENT_FIELDS = List.of("shipmentId", "orderId", "carrier", "trackingCode",
            "status");
    private static final List<String> EVOLVED_FIELDS = List.of("shipmentId", "orderId", "carrier", "trackingCode",
            "status", "estimatedDeliveryDays");

    private ContractClient http;

    /** Base URL of the service under test, for example {@code http://127.0.0.1:20703}. */
    protected abstract String baseUrl();

    @BeforeEach
    protected void resetService() {
        http = new ContractClient(baseUrl());
        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), "POST /lab/reset must answer 200 (is lab mode enabled?): " + reset.body());
        assertEquals("NORMAL", setMode("NORMAL"), "the mode must be NORMAL at the start of a test");
    }

    @AfterEach
    protected void restoreNormalMode() {
        if (http != null) {
            http.post("/lab/mode?name=NORMAL", null, LAB);
        }
    }

    // ------------------------------------------------------------------------------------------ create and read

    @Test
    void createAnswers201WithTheExactBodyInContractOrder() {
        Response r = create("ORD-000001", line("P1", 2));
        assertEquals(201, r.status(), r.body());
        assertNotEquals("true", r.header("Idempotent-Replay"), "a first creation is not a replay");
        JsonNode body = Json.tree(r.body());
        assertEquals(SHIPMENT_FIELDS, Json.names(body), "shipment body fields and their order");
        assertRawOrder(r.body(), SHIPMENT_FIELDS, "shipment fields in the raw text");
        assertEquals("SHP-000001", Json.str(body, "shipmentId"));
        assertEquals("ORD-000001", Json.str(body, "orderId"));
        assertEquals("SIMPOST", Json.str(body, "carrier"));
        assertEquals("TRK-000001", Json.str(body, "trackingCode"));
        assertEquals("SHIPPED", Json.str(body, "status"));
    }

    @Test
    void idsAndTrackingCodesFollowTheSequence() {
        JsonNode first = Json.tree(create("ORD-000001", line("P1", 1)).body());
        JsonNode second = Json.tree(create("ORD-000002", line("P2", 1)).body());
        String firstId = Json.str(first, "shipmentId");
        String tracking = Json.str(first, "trackingCode");
        assertNotNull(firstId);
        assertNotNull(tracking);
        assertTrue(SHIPMENT_ID.matcher(firstId).matches(), "shipmentId must match ^SHP-[0-9]{6}$ but was " + firstId);
        assertTrue(TRACKING.matcher(tracking).matches(), "trackingCode must match ^TRK-[0-9]{6}$ but was " + tracking);
        assertEquals("SHP-000001", firstId, "the first shipment after a reset");
        assertEquals("SHP-000002", Json.str(second, "shipmentId"), "the second shipment");
        assertEquals("TRK-000002", Json.str(second, "trackingCode"), "tracking code carries the shipment digits");
    }

    @Test
    void getAnswers200WithTheCreatedObject() {
        Response created = create("ORD-000007", line("P1", 2));
        assertEquals(201, created.status(), created.body());
        Response r = http.get(SHIPMENTS + "/ORD-000007");
        assertEquals(200, r.status(), r.body());
        assertEquals(Json.tree(created.body()), Json.tree(r.body()), "GET returns the same object");
        assertRawOrder(r.body(), SHIPMENT_FIELDS, "stored shipment fields in the raw text");
    }

    @Test
    void getOfAnUnknownOrderAnswers404ShipmentNotFound() {
        assertError(http.get(SHIPMENTS + "/ORD-999999"), 404, "shipment_not_found", "no shipment for the order");
    }

    // ------------------------------------------------------------------------------------------ idempotency

    @Test
    void replayAnswers200WithTheSameBodyTheHeaderAndNoNewShipment() {
        Response first = create("ORD-000001", line("P1", 2));
        assertEquals(201, first.status(), first.body());
        Response replay = create("ORD-000001", line("P1", 2));
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "a replay returns the SAME body");
        Response next = create("ORD-000002", line("P1", 1));
        assertEquals("SHP-000002", Json.str(Json.tree(next.body()), "shipmentId"),
                "the replay created no shipment, so the next id is 2");
    }

    @Test
    void replayIsDecidedByTheLinesNotByTheRequestText() {
        Response first = create("ORD-000001", line("P1", 2), line("P2", 1));
        assertEquals(201, first.status(), first.body());
        String reordered = "{ \"lines\" : [ {\"quantity\":2,\"productId\":\"P1\"},\n {\"quantity\":1,\"productId\":\"P2\"} ],"
                + " \"orderId\":\"ORD-000001\" }";
        Response replay = http.post(SHIPMENTS, reordered, Map.of());
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "same lines, different text: still the stored body");

        // Lines are compared as a multiset: the same lines in another order are still a replay.
        Response swapped = create("ORD-000001", line("P2", 1), line("P1", 2));
        assertEquals(200, swapped.status(), swapped.body());
        assertEquals("true", swapped.header("Idempotent-Replay"), "replay header for the swapped lines");
        assertEquals(first.body(), swapped.body(), "same lines in another order: still the stored body");
    }

    @Test
    void sameOrderWithDifferentLinesAnswers409ShipmentConflict() {
        Response first = create("ORD-000001", line("P1", 2));
        assertEquals(201, first.status(), first.body());
        assertError(create("ORD-000001", line("P1", 3)), 409, "shipment_conflict", "other quantity");
        assertError(create("ORD-000001", line("P2", 2)), 409, "shipment_conflict", "other product");
        assertError(create("ORD-000001", line("P1", 2), line("P2", 1)), 409, "shipment_conflict", "one more line");
        Response stored = http.get(SHIPMENTS + "/ORD-000001");
        assertEquals(first.body(), stored.body(), "a conflict leaves the stored shipment alone");
        Response next = create("ORD-000002", line("P1", 1));
        assertEquals("SHP-000002", Json.str(Json.tree(next.body()), "shipmentId"), "a conflict creates no shipment");
    }

    // ------------------------------------------------------------------------------------ request validation

    @Test
    void nonJsonMediaTypeAnswers415() {
        String body = shipmentBody("ORD-000001", line("P1", 1));
        assertError(http.post(SHIPMENTS, body, Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                "text/plain");
        assertError(http.post(SHIPMENTS, body, Map.of("Content-Type", "application/xml")), 415,
                "unsupported_media_type", "application/xml");
        assertError(http.post(SHIPMENTS, body, Map.of("Content-Type", "application/json; charset=ISO-8859-1")), 415,
                "unsupported_media_type", "charset other than UTF-8");
        assertError(http.post(SHIPMENTS, "{bad", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                "the media type is judged before the body");
        assertError(http.get(SHIPMENTS + "/ORD-000001"), 404, "shipment_not_found", "nothing was created");
    }

    @Test
    void malformedAndNonObjectBodiesAnswer400InvalidRequest() {
        String valid = shipmentBody("ORD-000001", line("P1", 1));
        assertInvalidRequest("truncated object", "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\"");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", valid.substring(0, valid.length() - 1) + ",}");
        assertInvalidRequest("second object after the first", valid + " {}");
        assertInvalidRequest("garbage after the object", valid + " x");
        assertInvalidRequest("empty body", "");
        assertInvalidRequest("whitespace only body", "   ");
        assertInvalidRequest("array body", "[]");
        assertInvalidRequest("null body", "null");
        assertInvalidRequest("string body", "\"text\"");
        assertNothingCreated("malformed bodies");
    }

    @Test
    void unknownAndDuplicateAndMissingPropertiesAnswer400InvalidRequest() {
        assertInvalidRequest("extra top-level property",
                "{\"orderId\":\"ORD-000001\",\"lines\":[" + line("P1", 1) + "],\"note\":\"hi\"}");
        assertInvalidRequest("extra property inside a line",
                "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"price\":1}]}");
        assertInvalidRequest("duplicate orderId",
                "{\"orderId\":\"ORD-000001\",\"orderId\":\"ORD-000002\",\"lines\":[" + line("P1", 1) + "]}");
        assertInvalidRequest("duplicate quantity inside a line",
                "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"quantity\":1}]}");
        assertInvalidRequest("no orderId", "{\"lines\":[" + line("P1", 1) + "]}");
        assertInvalidRequest("no lines", "{\"orderId\":\"ORD-000001\"}");
        assertInvalidRequest("no productId", "{\"orderId\":\"ORD-000001\",\"lines\":[{\"quantity\":1}]}");
        assertInvalidRequest("no quantity", "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\"}]}");
        assertInvalidRequest("empty object", "{}");
        assertNothingCreated("unknown, duplicate or missing properties");
    }

    @Test
    void wronglyTypedValuesAnswer400InvalidRequest() {
        assertInvalidRequest("string quantity", rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "\"2\"") + "]"));
        assertInvalidRequest("fractional quantity", rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "2.5") + "]"));
        assertInvalidRequest("quantity beyond int",
                rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "2147483648") + "]"));
        assertInvalidRequest("huge quantity",
                rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "99999999999999999999") + "]"));
        assertInvalidRequest("boolean quantity", rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "true") + "]"));
        assertInvalidRequest("null quantity", rawBody("\"ORD-000001\"", "[" + rawLine("\"P1\"", "null") + "]"));
        assertInvalidRequest("numeric orderId", rawBody("5", "[" + line("P1", 1) + "]"));
        assertInvalidRequest("null orderId", rawBody("null", "[" + line("P1", 1) + "]"));
        assertInvalidRequest("lines is an object", rawBody("\"ORD-000001\"", "{}"));
        assertInvalidRequest("lines is null", rawBody("\"ORD-000001\"", "null"));
        assertInvalidRequest("a line is a number", rawBody("\"ORD-000001\"", "[5]"));
        assertNothingCreated("wrongly typed values");
    }

    @Test
    void orderIdThatDoesNotMatchItsRegexAnswers400InvalidRequest() {
        for (String id : List.of("", "abc", "ORD-12345", "ORD-1234567", "ord-000001", "ORD-00000a", "ORD-000001\\n")) {
            assertInvalidRequest("orderId '" + id + "'", rawBody("\"" + id + "\"", "[" + line("P1", 1) + "]"));
        }
        for (String product : List.of("", "bad_id", "P 1", "A".repeat(33))) {
            assertInvalidRequest("productId '" + product + "'",
                    rawBody("\"ORD-000001\"", "[" + rawLine("\"" + product + "\"", "1") + "]"));
        }
        assertNothingCreated("invalid order or product ids");
    }

    @Test
    void noLinesOrMoreThanFiveLinesAnswer422InvalidLines() {
        assertError(create("ORD-000001"), 422, "invalid_lines", "empty lines array");
        assertError(create("ORD-000001", line("P1", 1), line("P2", 1), line("P3", 1), line("P4", 1), line("P5", 1),
                line("P6", 1)), 422, "invalid_lines", "six lines");
        assertNothingCreated("invalid lines");
        Response five = create("ORD-000001", line("P1", 1), line("P2", 1), line("P3", 1), line("P4", 1), line("P5", 1));
        assertEquals(201, five.status(), "exactly five lines are allowed: " + five.body());
    }

    @Test
    void quantityIsLimitedToOneThroughHundred() {
        for (int quantity : new int[] {0, -1, 101}) {
            assertError(create("ORD-000001", line("P1", quantity)), 422, "invalid_lines", "quantity " + quantity);
        }
        assertError(create("ORD-000001", line("P1", 1), line("P1", 2)), 422, "invalid_lines", "repeated productId");
        assertNothingCreated("quantities out of range or repeated product");
        Response low = create("ORD-000001", line("P1", 1));
        assertEquals(201, low.status(), "quantity 1 is valid: " + low.body());
        Response high = create("ORD-000002", line("P1", 100));
        assertEquals(201, high.status(), "quantity 100 is valid: " + high.body());
    }

    // -------------------------------------------------------------------------------------- http level and shape

    @Test
    void errorBodiesHaveExactlyStatusErrorMessageAnd404And405ShapesAndHealthIsUp() {
        assertEquals(201, create("ORD-000001", line("P1", 1)).status());
        List<Response> errors = List.of(
                http.get(SHIPMENTS + "/ORD-999999"),
                http.post(SHIPMENTS, "{bad", Map.of()),
                http.post(SHIPMENTS, shipmentBody("ORD-000001", line("P1", 1)), Map.of("Content-Type", "text/plain")),
                create("ORD-000002"),
                create("ORD-000001", line("P1", 5)),
                http.get("/api/v1/no-such-path"),
                http.get("/no-such-root"),
                http.send("DELETE", SHIPMENTS, null, Map.of()),
                http.send("PUT", SHIPMENTS + "/ORD-000001", "{}", Map.of()),
                http.post(SHIPMENTS + "/ORD-000001", "{}", Map.of()));
        for (Response r : errors) {
            assertTrue(r.status() >= 400, "expected an error status but got " + r.status() + " " + r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(ERROR_FIELDS, Json.names(body), "error body fields for status " + r.status() + ": " + r.body());
            assertRawOrder(r.body(), ERROR_FIELDS, "error fields in the raw text for status " + r.status());
            assertEquals((long) r.status(), Json.num(body, "status"), "body status equals the HTTP status: " + r.body());
            String message = Json.str(body, "message");
            assertNotNull(message, "message present: " + r.body());
            assertFalse(message.isBlank(), "message not blank: " + r.body());
            assertFalse(r.body().contains("Exception"), "no exception class in the body: " + r.body());
        }
        assertEquals("not_found", Json.str(Json.tree(errors.get(5).body()), "error"), "unknown path under the API");
        assertEquals(404, errors.get(6).status(), "unknown root path");
        assertEquals("method_not_allowed", Json.str(Json.tree(errors.get(7).body()), "error"), "DELETE collection");
        assertEquals(405, errors.get(8).status(), "PUT one shipment");
        assertEquals(405, errors.get(9).status(), "POST one shipment");

        Response r = http.get("/actuator/health");
        assertEquals(200, r.status(), r.body());
        assertEquals("UP", Json.str(Json.tree(r.body()), "status"), "health status");
    }

    // ----------------------------------------------------------------------------------------- lab behaviour

    @Test
    void labResetRestartsTheSequenceAndClearsTheShipments() {
        assertEquals("SHP-000001", Json.str(Json.tree(create("ORD-000001", line("P1", 1)).body()), "shipmentId"));
        assertEquals("FAIL", setMode("FAIL"));

        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status"), Json.names(body), "reset body fields");
        assertEquals("reset", Json.str(body, "status"));
        assertEquals("NORMAL", Json.str(info(), "mode"), "reset restores the mode NORMAL");
        assertError(http.get(SHIPMENTS + "/ORD-000001"), 404, "shipment_not_found", "reset deletes the shipments");

        Response again = create("ORD-000001", line("P1", 1));
        assertEquals(201, again.status(), "after a reset the order id is new again: " + again.body());
        assertEquals("SHP-000001", Json.str(Json.tree(again.body()), "shipmentId"), "the sequence restarts at 1");
    }

    @Test
    void labModeAndInfoHaveThePinnedShapesAndRejectUnknownModes() {
        JsonNode info = info();
        assertEquals(List.of("service", "mode", "labEnabled"), Json.names(info), "lab info fields and their order");
        assertEquals("fulfilment", Json.str(info, "service"));
        assertEquals("NORMAL", Json.str(info, "mode"));
        assertTrue(Json.bool(info, "labEnabled"), "labEnabled");

        for (String mode : List.of("EVOLVED", "SLOW", "FAIL", "NORMAL")) {
            Response r = labPost("/lab/mode?name=" + mode);
            assertEquals(200, r.status(), r.body());
            assertEquals(List.of("mode"), Json.names(Json.tree(r.body())), "mode body fields");
            assertEquals(mode, Json.str(Json.tree(r.body()), "mode"));
            assertEquals(mode, Json.str(info(), "mode"), "info reflects " + mode);
        }
        assertError(labPost("/lab/mode?name=BOGUS"), 400, "invalid_request", "name=BOGUS");
        assertEquals("NORMAL", Json.str(info(), "mode"), "an invalid name leaves the mode alone");

        assertError(http.post("/lab/mode?name=FAIL", null, Map.of()), 400, "lab_header_required",
                "mode without the header");
        assertError(http.post("/lab/reset", null, Map.of()), 400, "lab_header_required", "reset without the header");
        assertEquals("NORMAL", Json.str(info(), "mode"), "a refused request changes nothing");
    }

    @Test
    void failModeAnswers503ForEveryShipmentRequestWhileHealthStaysUp() {
        assertEquals(201, create("ORD-000001", line("P1", 1)).status());
        assertEquals("FAIL", setMode("FAIL"));

        assertError(create("ORD-000002", line("P1", 1)), 503, "service_unavailable", "POST in FAIL mode");
        assertError(http.get(SHIPMENTS + "/ORD-000001"), 503, "service_unavailable", "GET in FAIL mode");
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), "health is unaffected by the lab mode: " + health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));
        assertEquals(200, http.get("/lab/info").status(), "the lab itself keeps answering in FAIL mode");

        assertEquals("NORMAL", setMode("NORMAL"));
        assertEquals(200, http.get(SHIPMENTS + "/ORD-000001").status(), "NORMAL restores reads");
        assertError(http.get(SHIPMENTS + "/ORD-000002"), 404, "shipment_not_found", "the failed POST created nothing");
        Response recovered = create("ORD-000002", line("P1", 1));
        assertEquals(201, recovered.status(), "NORMAL restores writes: " + recovered.body());
        assertEquals("SHP-000002", Json.str(Json.tree(recovered.body()), "shipmentId"), "no id was burnt by FAIL");
    }

    @Test
    void evolvedModeAddsEstimatedDeliveryDaysAfterStatusAndKeepsTheRequiredFields() {
        Response before = create("ORD-000001", line("P1", 1));
        assertEquals(201, before.status(), before.body());
        assertEquals("EVOLVED", setMode("EVOLVED"));

        Response created = create("ORD-000002", line("P2", 1));
        assertEquals(201, created.status(), created.body());
        JsonNode body = Json.tree(created.body());
        assertEquals(EVOLVED_FIELDS, Json.names(body), "evolved fields: the extra field comes last, after status");
        assertRawOrder(created.body(), EVOLVED_FIELDS, "evolved fields in the raw text");
        assertEquals(2L, Json.num(body, "estimatedDeliveryDays"));
        assertEquals("SHP-000002", Json.str(body, "shipmentId"));
        assertEquals("SIMPOST", Json.str(body, "carrier"));
        assertEquals("SHIPPED", Json.str(body, "status"));

        // Backward compatibility: a shipment created before the evolution keeps its required fields and values.
        JsonNode old = Json.tree(http.get(SHIPMENTS + "/ORD-000001").body());
        assertEquals(EVOLVED_FIELDS, Json.names(old), "an earlier shipment is also shown in the evolved shape");
        JsonNode original = Json.tree(before.body());
        for (String field : SHIPMENT_FIELDS) {
            assertEquals(Json.str(original, field), Json.str(old, field), "required field " + field + " is unchanged");
        }
        assertEquals(2L, Json.num(old, "estimatedDeliveryDays"));

        // A replay body carries the extra field too (create, replay and GET all show the evolved shape).
        Response replay = create("ORD-000002", line("P2", 1));
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(EVOLVED_FIELDS, Json.names(Json.tree(replay.body())), "replay body in the evolved shape");
        assertEquals(2L, Json.num(Json.tree(replay.body()), "estimatedDeliveryDays"));

        assertEquals("NORMAL", setMode("NORMAL"));
        JsonNode normal = Json.tree(http.get(SHIPMENTS + "/ORD-000002").body());
        assertEquals(SHIPMENT_FIELDS, Json.names(normal), "NORMAL removes the extra field again");
    }

    @Test
    @Timeout(120)
    void slowModeStillAnswersCorrectly() {
        // Correctness only: the delay (fulfilment.lab.slow-ms) cannot be set from here, so no timing is asserted.
        assertEquals("SLOW", setMode("SLOW"));
        Response created = create("ORD-000001", line("P1", 2));
        assertEquals(201, created.status(), created.body());
        JsonNode body = Json.tree(created.body());
        assertEquals(SHIPMENT_FIELDS, Json.names(body), "the SLOW answer has the normal shape");
        assertEquals("SHP-000001", Json.str(body, "shipmentId"));
        assertEquals("TRK-000001", Json.str(body, "trackingCode"));
        Response read = http.get(SHIPMENTS + "/ORD-000001");
        assertEquals(200, read.status(), read.body());
        assertEquals(created.body(), read.body(), "GET returns the same object in SLOW mode");
        assertEquals("NORMAL", setMode("NORMAL"));
        assertEquals(200, http.get(SHIPMENTS + "/ORD-000001").status(), "NORMAL answers again");
    }

    // --------------------------------------------------------------------------------------------- helpers

    private Response labPost(String path) {
        return http.post(path, null, LAB);
    }

    private String setMode(String name) {
        Response r = labPost("/lab/mode?name=" + name);
        assertEquals(200, r.status(), "POST /lab/mode?name=" + name + ": " + r.body());
        return Json.str(Json.tree(r.body()), "mode");
    }

    private JsonNode info() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body());
    }

    /** One shipment line as JSON text. */
    private static String line(String productId, int quantity) {
        return "{\"productId\":\"" + productId + "\",\"quantity\":" + quantity + "}";
    }

    private static String shipmentBody(String orderId, String... lines) {
        return "{\"orderId\":\"" + orderId + "\",\"lines\":[" + String.join(",", lines) + "]}";
    }

    /** A line with raw JSON values (the caller quotes strings), used to build wrongly typed requests. */
    private static String rawLine(String productJson, String quantityJson) {
        return "{\"productId\":" + productJson + ",\"quantity\":" + quantityJson + "}";
    }

    /** A body with raw JSON values for the order id and the whole lines value. */
    private static String rawBody(String orderIdJson, String linesJson) {
        return "{\"orderId\":" + orderIdJson + ",\"lines\":" + linesJson + "}";
    }

    private Response create(String orderId, String... lines) {
        return http.post(SHIPMENTS, shipmentBody(orderId, lines), Map.of());
    }

    /** POST with a valid media type must answer 400 invalid_request. */
    private void assertInvalidRequest(String label, String body) {
        assertError(http.post(SHIPMENTS, body, Map.of()), 400, "invalid_request", label);
    }

    /** No shipment exists for the order ids used by the rejected requests of the test. */
    private void assertNothingCreated(String context) {
        assertError(http.get(SHIPMENTS + "/ORD-000001"), 404, "shipment_not_found", context + ": nothing created");
    }

    /** Asserts HTTP status and error code, and that the body has exactly status, error, message in that order. */
    private static void assertError(Response r, int status, String code, String context) {
        assertEquals(status, r.status(), context + ": HTTP status (body " + r.body() + ")");
        JsonNode body = Json.tree(r.body());
        assertEquals(ERROR_FIELDS, Json.names(body), context + ": error body fields (body " + r.body() + ")");
        assertEquals((long) status, Json.num(body, "status"), context + ": status field equals the HTTP status");
        assertEquals(code, Json.str(body, "error"), context + ": error code (body " + r.body() + ")");
        String message = Json.str(body, "message");
        assertNotNull(message, context + ": message present");
        assertFalse(message.isBlank(), context + ": message not blank");
    }

    /** The keys must appear in the raw text in the given order (the contract fixes the field order). */
    private static void assertRawOrder(String raw, List<String> keys, String context) {
        int last = -1;
        for (String key : keys) {
            int index = raw.indexOf("\"" + key + "\"", last + 1);
            assertTrue(index > last, context + ": key '" + key + "' missing or out of order in " + raw);
            last = index;
        }
    }
}
