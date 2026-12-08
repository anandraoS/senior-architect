package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.RawHttp;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The web layer's input hardening over real HTTP and raw sockets: idempotency key and waitMs grammar, the strict JSON reader
 * (syntax, duplicate key, trailing token, unknown property, wrong type, empty body), media types, the 411 and 413 body limits
 * (which answer before any token or JSON check), request id echo, no-store caching and the no-echo rule for instruments.
 */
@Timeout(120)
class InputHardeningTest extends AbstractPayPlayTest {

    private static final String VALID = cardBody("tok_card_ok_001");

    private Response payRaw(String body) {
        return pay(newKey(), body);
    }

    @Test
    void anInvalidIdempotencyKeyIs400() {
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of()), 400, "invalid_idempotency_key");
        for (String key : List.of("short", "bad key with spaces", "bad/key/with/slashes", "k".repeat(65), "k".repeat(7))) {
            Asserts.error(pay(key, VALID), 400, "invalid_idempotency_key");
        }
        assertEquals(0, labStats().path("payments").path("total").intValue(), "a rejected key must not create a payment");
        // the boundaries 8 and 64 are valid
        assertEquals(201, pay("k".repeat(8), VALID).status());
        reset();
        assertEquals(201, pay("k".repeat(64), VALID).status());
    }

    @Test
    void anInvalidWaitMsIs400AndTheBoundariesAreAccepted() {
        for (String wait : List.of("abc", "-1", "5001", "", "1.5", "99999", "1e3")) {
            Asserts.error(pay(newKey(), VALID, "waitMs=" + wait), 400, "invalid_wait");
        }
        assertEquals(201, pay(newKey(), VALID, "waitMs=0").status());
    }

    @Test
    void syntaxErrorsEmptyBodyDuplicateKeysAndTrailingTokensAreMalformedJson() {
        Asserts.error(payRaw("{\"orderId\":"), 400, "malformed_json");
        Asserts.error(payRaw("not json at all"), 400, "malformed_json");
        Asserts.error(payRaw(""), 400, "malformed_json");
        Asserts.error(payRaw("   "), 400, "malformed_json");
        Asserts.error(payRaw(VALID + " {}"), 400, "malformed_json");
        Asserts.error(payRaw(VALID + "x"), 400, "malformed_json");
        // duplicate key: the second orderId must not silently win
        Asserts.error(payRaw(VALID.replace("{", "{\"orderId\":\"O2\",")), 400, "malformed_json");
        assertEquals(0, labStats().path("payments").path("total").intValue());
    }

    @Test
    void wrongShapesUnknownPropertiesAndWrongTypesAreInvalidRequest() {
        Asserts.error(payRaw("[]"), 400, "invalid_request");
        Asserts.error(payRaw("\"text\""), 400, "invalid_request");
        Asserts.error(payRaw("null"), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("}", ",\"extra\":1}")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":\"99900\"")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":99900.5")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":99900000000000000000000")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"amount\":99900", "\"amount\":null")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace(",\"instrument\":\"tok_card_ok_001\"", "")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"currency\":\"INR\"", "\"currency\":356")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("\"orderId\":\"O1\"", "\"orderId\":null")), 400, "invalid_request");
        Asserts.error(payRaw(VALID.replace("}", ",\"provider\":7}")), 400, "invalid_request");
        assertEquals(0, labStats().path("payments").path("total").intValue());
    }

    @Test
    void onlyApplicationJsonWithUtf8IsAccepted() {
        String key = newKey();
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "text/plain")),
                415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "application/xml")),
                415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID,
                Map.of("Idempotency-Key", key, "Content-Type", "application/json; charset=ISO-8859-1")), 415, "unsupported_media_type");
        Asserts.error(http.post("/api/v1/payments", VALID, Map.of("Idempotency-Key", key, "Content-Type", "garbage")),
                415, "unsupported_media_type");
        // the media type is checked before the key and the JSON
        Asserts.error(http.post("/api/v1/payments", "not json", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type");
        Response ok = http.post("/api/v1/payments", VALID,
                Map.of("Idempotency-Key", key, "Content-Type", "application/json;charset=UTF-8"));
        assertEquals(201, ok.status(), ok.body());
    }

    @Test
    void aMissingContentLengthIs411BeforeAnyOtherCheck() throws IOException {
        // Proves: brief 3.1: no Content-Length (what a chunked client sends) is 411 length_required, even without a key or JSON.
        String raw = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(raw), raw);
        assertTrue(RawHttp.body(raw).contains("\"error\":\"length_required\""), raw);
        String refund = RawHttp.roundTrip(port(),
                RawHttp.postRequest(port(), "/api/v1/payments/PAY-000001/refunds", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(refund), refund);
        String webhook = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/webhooks/upinet", null, ""), Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(webhook), webhook);
    }

    @Test
    void anOversizeBodyIs413BeforeAnyTokenOrJsonCheck() throws IOException {
        // Proves: brief 3.1: more than 4096 bytes is 413 payload_too_large and is decided from the header, before the admin
        // token (401) or the JSON (400) are looked at; exactly 4096 bytes is not rejected by the filter.
        String big = "a".repeat(5_000);
        String payments = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(payments), payments);
        assertTrue(RawHttp.body(payments).contains("\"error\":\"payload_too_large\""), payments);

        String admin = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/admin/reconcile", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(admin), admin);

        String webhook = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/webhooks/upinet", "5000", big), Duration.ofSeconds(5));
        assertEquals(413, RawHttp.status(webhook), webhook);

        String atLimit = RawHttp.roundTrip(port(), RawHttp.postRequest(port(), "/api/v1/payments", "4096", "a".repeat(4_096)),
                Duration.ofSeconds(5));
        assertNotEquals(413, RawHttp.status(atLimit), atLimit);
        assertEquals(400, RawHttp.status(atLimit), "the filter lets it through, the strict reader rejects the content: " + atLimit);
    }

    @Test
    void theRequestIdIsEchoedWhenValidAndReplacedWhenNot() {
        Response echoed = http.get("/api/v1/providers", Map.of("X-Request-Id", "my-req_01"));
        assertEquals("my-req_01", echoed.header("X-Request-Id"));
        Response onError = http.get("/api/v1/payments/PAY-000999", Map.of("X-Request-Id", "err-77"));
        assertEquals("err-77", onError.header("X-Request-Id"));

        String uuid = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
        for (String bad : List.of("bad id with spaces", "x".repeat(65), "semi;colon")) {
            Response replaced = http.get("/api/v1/providers", Map.of("X-Request-Id", bad));
            assertNotEquals(bad, replaced.header("X-Request-Id"));
            assertTrue(replaced.header("X-Request-Id").matches(uuid), replaced.header("X-Request-Id"));
        }
        Response generated = http.get("/api/v1/providers");
        assertTrue(generated.header("X-Request-Id").matches(uuid), generated.header("X-Request-Id"));
    }

    @Test
    void everyApiAndWebhookResponseIsNoStore() {
        assertEquals("no-store", http.get("/api/v1/providers").header("Cache-Control"));
        assertEquals("no-store", http.get("/api/v1/payments/PAY-000999").header("Cache-Control"));
        assertEquals("no-store", pay(newKey(), "{").header("Cache-Control"));
        assertEquals("no-store", signedWebhook("upinet", webhookBody("evt-nostore-1", "PAY-000999", "payment.succeeded")).header("Cache-Control"));
        assertEquals("no-store", http.get("/api/v1/nothing-here").header("Cache-Control"));
    }

    @Test
    void aCardNumberLikeInstrumentIsRejectedAndNeverEchoed() {
        // Proves: brief S05-12: a 16-digit PAN-like instrument is invalid_instrument and appears in no body and no statistic.
        String pan = "4111111111111111";
        Response response = pay(newKey(), payBody("O1", 99_900, "CARD", pan));
        Asserts.error(response, 400, "invalid_instrument");
        assertFalse(response.body().contains(pan));
        assertFalse(response.body().contains("4111"));
        assertFalse(http.get("/lab/stats").body().contains(pan));
        assertFalse(http.get("/api/v1/payments?orderId=O1").body().contains(pan));
    }

    @Test
    void noErrorBodyLeaksInternals() {
        List<Response> errors = List.of(
                pay(newKey(), "{"),
                pay("bad", VALID),
                pay(newKey(), VALID, "waitMs=x"),
                http.get("/api/v1/payments/PAY-000999"),
                http.get("/api/v1/payments/zzz"),
                http.get("/api/v1/nothing-here"),
                http.send("PUT", "/api/v1/providers", "{}", Map.of()),
                reconcile(null),
                reconcile("wrong-token-value"),
                signedWebhook("upinet", "{}"));
        assertEquals(10, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, response.status() + " " + response.body());
            Asserts.noInternals(response);
            assertNotNull(Json.str(Json.tree(response.body()), "error"));
        }
    }

    private void reset() {
        labReset.resetAll();
    }
}
