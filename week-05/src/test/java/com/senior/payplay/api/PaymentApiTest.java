package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.Waits;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST/GET /api/v1/payments} over real HTTP: the three payment methods, the status mapping 201/202/200, the replay and
 * location headers, the order guard, the explicit UNKNOWN state, the validation error codes the engine produces and the
 * read endpoints (payment, list, events, providers).
 */
@Timeout(120)
class PaymentApiTest extends AbstractPayPlayTest {

    private static final String ISO_SECONDS = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z";

    @Test
    void cardPaymentIs201WithTheContractShapeAndHeaders() {
        // Proves: brief 3.1: a synchronous card payment is 201 final (SUCCEEDED), Location, no-store, request id, exact property order.
        Response response = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, response.status(), response.body());
        assertEquals("/api/v1/payments/PAY-000001", response.header("Location"));
        assertEquals("no-store", response.header("Cache-Control"));
        assertNotNull(response.header("X-Request-Id"));
        assertNull(response.header("Idempotent-Replay"));
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));

        JsonNode body = Json.tree(response.body());
        assertEquals(List.of("paymentId", "orderId", "amount", "currency", "method", "instrumentMask", "provider", "fee",
                "status", "refundedAmount", "failureCode", "createdAt", "updatedAt"), Json.names(body));
        assertEquals("PAY-000001", Json.str(body, "paymentId"));
        assertEquals("O1", Json.str(body, "orderId"));
        assertEquals(99_900, Json.num(body, "amount"));
        assertEquals("INR", Json.str(body, "currency"));
        assertEquals("CARD", Json.str(body, "method"));
        assertEquals("***001", Json.str(body, "instrumentMask"));
        assertEquals("cardco", Json.str(body, "provider"));
        assertEquals(1_998, Json.num(body, "fee"));
        assertEquals("SUCCEEDED", Json.str(body, "status"));
        assertEquals(0, Json.num(body, "refundedAmount"));
        assertNull(Json.str(body, "failureCode"));
        assertTrue(Json.str(body, "createdAt").matches(ISO_SECONDS), Json.str(body, "createdAt"));
        assertFalse(response.bodyContains("tok_card_ok_001"), "the raw instrument must never be echoed");
    }

    @Test
    void declinedCardIsStill201WithTheOutcomeInTheStatus() {
        // Proves: a DECLINED payment is a created resource (201); the business outcome and the vendor code are in the body.
        Response response = pay(newKey(), cardBody("tok_card_decline_001"));
        assertEquals(201, response.status(), response.body());
        assertEquals("DECLINED", Json.str(Json.tree(response.body()), "status"));
        assertEquals("insufficient_funds", Json.str(Json.tree(response.body()), "failureCode"));
        // a declined attempt does not block a new attempt for the same order
        Response retry = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, retry.status(), retry.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(retry.body()), "status"));
    }

    @Test
    void upiPaymentIs202ThenConfirmedByTheAsynchronousWebhook() {
        // Proves: brief 3.3/3.1: UPI answers ACCEPTED_PENDING (202 PENDING), the in-process webhook confirms after ~200 ms.
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "ok001@payplay"));
        assertEquals(202, response.status(), response.body());
        assertNotNull(response.header("Location"));
        JsonNode body = Json.tree(response.body());
        assertEquals("PENDING", Json.str(body, "status"));
        assertEquals("upinet", Json.str(body, "provider"));
        assertEquals(0, Json.num(body, "fee"));
        assertEquals("***001@payplay", Json.str(body, "instrumentMask"));

        String id = Json.str(body, "paymentId");
        awaitStatus(id, "SUCCEEDED", 5_000);
        // the confirmation went through the same webhook path: counted as applied (written by another thread: bounded poll)
        Waits.until(3_000, () -> Json.num(labStats().path("webhooks"), "applied") == 1, () -> labStats().path("webhooks").toString());
        assertEquals(0, Json.num(labStats().path("webhooks"), "rejected"));
    }

    @Test
    void upiWithWaitMsAnswers201WhenTheConfirmationArrivesInTime() {
        // Proves: waitMs turns the asynchronous provider into a synchronous answer (and shows what that costs a request thread).
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "ok001@payplay"), "waitMs=3000");
        assertEquals(201, response.status(), response.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(response.body()), "status"));
    }

    @Test
    void walletPaymentIs201WithItsOwnProviderAndFee() {
        Response response = pay(newKey(), payBody("O1", 99_900, "WALLET", "wal_ok_001"));
        assertEquals(201, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("walletly", Json.str(body, "provider"));
        assertEquals(999, Json.num(body, "fee"));
        assertEquals("***001", Json.str(body, "instrumentMask"));
        assertEquals("SUCCEEDED", Json.str(body, "status"));
    }

    @Test
    void sameKeyAndBodyIsAReplayWithOneCharge() {
        // Proves: brief 3.1: 200 + Idempotent-Replay: true for the same key and fingerprint; the vendor charged exactly once.
        String key = newKey();
        Response first = pay(key, cardBody("tok_card_ok_001"));
        Response second = pay(key, cardBody("tok_card_ok_001"));
        assertEquals(201, first.status(), first.body());
        assertEquals(200, second.status(), second.body());
        assertEquals("true", second.header("Idempotent-Replay"));
        assertEquals(paymentId(first), paymentId(second));
        assertEquals(1, vendor("cardco").path("charges").intValue());
        assertEquals(1, labStats().path("idempotency").path("replays").intValue());
    }

    @Test
    void sameKeyWithAnotherBodyIs422AndASecondPaymentOfAPaidOrderIs409() {
        String key = newKey();
        assertEquals(201, pay(key, cardBody("tok_card_ok_001")).status());
        Asserts.error(pay(key, cardBody("tok_card_ok_002")), 422, "idempotency_key_reused");
        Asserts.error(pay(newKey(), cardBody("tok_card_ok_003")), 409, "order_already_paid");
        assertEquals(1, vendor("cardco").path("charges").intValue());
    }

    @Test
    void aProviderTimeoutIsTheExplicitUnknownState() {
        // Proves: brief 3.1/3.3: the late card answer (1500 ms) exceeds the 800 ms budget: 202 UNKNOWN, the vendor DID charge,
        // and a second attempt for the order is blocked while the outcome is unknown.
        long start = System.nanoTime();
        Response response = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(202, response.status(), response.body());
        assertTrue(Waits.elapsedMs(start) < 2_500, "the gateway must answer before the vendor does: " + Waits.elapsedMs(start));
        assertEquals("UNKNOWN", Json.str(Json.tree(response.body()), "status"));
        assertEquals(1, vendor("cardco").path("charges").intValue());
        Asserts.error(pay(newKey(), cardBody("tok_card_ok_001")), 409, "payment_in_progress");
    }

    @Test
    void theEngineRejectsInvalidPaymentsWithTheContractCodes() {
        // Proves: brief 3.1 order of checks and codes: unknown order, currency, amount range, amount mismatch, method, instrument, provider.
        Asserts.error(pay(newKey(), payBody("O9", 99_900, "CARD", "tok_card_ok_001")), 404, "unknown_order");
        Asserts.error(pay(newKey(), payBody("O1", 100, "CARD", "tok_card_ok_001")), 422, "amount_mismatch");
        Asserts.error(pay(newKey(), payBody("O1", 0, "CARD", "tok_card_ok_001")), 400, "invalid_request");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001").replace("INR", "USD")), 400, "invalid_currency");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CASH", "tok_card_ok_001")), 400, "unsupported_method");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "card", "tok_card_ok_001")), 400, "unsupported_method");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_nope_001")), 400, "invalid_instrument");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "UPI", "tok_card_ok_001")), 400, "invalid_instrument");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "nopay")), 400, "unsupported_provider");
        // zenpay exists as a blueprint but is not enabled in the default configuration
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "zenpay")), 400, "unsupported_provider");
        Asserts.error(pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "upinet")), 422, "provider_not_capable");
        assertEquals(0, labStats().path("payments").path("total").intValue(), "no rejected request may create a payment");
    }

    @Test
    void aProviderHintRoutesToThatProvider() {
        Response response = pay(newKey(), payBody("O1", 99_900, "CARD", "tok_card_ok_001", "cardco"));
        assertEquals(201, response.status(), response.body());
        assertEquals("cardco", Json.str(Json.tree(response.body()), "provider"));
    }

    @Test
    void readEndpointsReturnPaymentsListAndEventsInOrder() {
        // Proves: GET payment, GET list ascending by id, GET events with seq from 1 and the exact wrapper shapes.
        String declined = paymentId(pay(newKey(), cardBody("tok_card_decline_001")));
        String paid = paymentId(pay(newKey(), cardBody("tok_card_ok_001")));
        assertEquals("PAY-000001", declined);
        assertEquals("PAY-000002", paid);

        assertEquals("SUCCEEDED", Json.str(payment(paid), "status"));

        Response list = http.get("/api/v1/payments?orderId=O1");
        assertEquals(200, list.status(), list.body());
        JsonNode listBody = Json.tree(list.body());
        assertEquals(List.of("items"), Json.names(listBody));
        assertEquals(2, listBody.path("items").size());
        assertEquals("PAY-000001", Json.str(listBody.path("items").get(0), "paymentId"));
        assertEquals("DECLINED", Json.str(listBody.path("items").get(0), "status"));
        assertEquals("PAY-000002", Json.str(listBody.path("items").get(1), "paymentId"));
        assertEquals(0, Json.tree(http.get("/api/v1/payments?orderId=O2").body()).path("items").size());

        Response events = http.get("/api/v1/payments/" + paid + "/events");
        assertEquals(200, events.status(), events.body());
        JsonNode eventBody = Json.tree(events.body());
        assertEquals(List.of("paymentId", "items"), Json.names(eventBody));
        assertEquals(paid, Json.str(eventBody, "paymentId"));
        JsonNode items = eventBody.path("items");
        assertEquals(2, items.size());
        assertEquals(List.of("seq", "from", "to", "trigger", "detail", "at"), Json.names(items.get(0)));
        assertEquals(1, Json.num(items.get(0), "seq"));
        assertEquals("CREATED", Json.str(items.get(0), "from"));
        assertEquals("PENDING", Json.str(items.get(0), "to"));
        assertEquals("SENT", Json.str(items.get(0), "trigger"));
        assertEquals(2, Json.num(items.get(1), "seq"));
        assertEquals("SUCCEEDED", Json.str(items.get(1), "to"));
        assertEquals("PROVIDER_SUCCESS", Json.str(items.get(1), "trigger"));
    }

    @Test
    void readEndpointsRejectBadIdsAndUnknownResources() {
        Asserts.error(http.get("/api/v1/payments/PAY-1"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments/pay-000001"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments/PAY-000999"), 404, "payment_not_found");
        Asserts.error(http.get("/api/v1/payments/PAY-000999/events"), 404, "payment_not_found");
        Asserts.error(http.get("/api/v1/payments/PAY-12/events"), 400, "invalid_payment_id");
        Asserts.error(http.get("/api/v1/payments"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=o1"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=O1%27%20OR%201"), 400, "invalid_order_id");
        Asserts.error(http.get("/api/v1/payments?orderId=O9"), 404, "unknown_order");
    }

    @Test
    void providersListsOnlyTheEnabledProvidersAscending() {
        // Proves: the Factory/registry made visible: three enabled providers, ascending, with methods, mode and fee text.
        Response response = http.get("/api/v1/providers");
        assertEquals(200, response.status(), response.body());
        JsonNode items = Json.tree(response.body()).path("items");
        assertEquals(3, items.size());
        assertEquals(List.of("cardco", "upinet", "walletly"),
                List.of(Json.str(items.get(0), "name"), Json.str(items.get(1), "name"), Json.str(items.get(2), "name")));
        assertEquals(List.of("name", "methods", "asynchronous", "fee"), Json.names(items.get(0)));
        assertEquals("CARD", Json.text(items.get(0).path("methods").get(0)));
        assertFalse(items.get(0).path("asynchronous").booleanValue());
        assertTrue(items.get(1).path("asynchronous").booleanValue());
        assertFalse(Json.str(items.get(2), "fee").isBlank());
    }

    @Test
    void anUnknownPathAndAWrongMethodUseTheContractBody() {
        Asserts.error(http.get("/api/v1/nothing-here"), 404, "not_found");
        Asserts.error(http.get("/nothing-here"), 404, "not_found");
        Response wrong = http.send("DELETE", "/api/v1/payments/PAY-000001", null, Map.of());
        Asserts.error(wrong, 405, "method_not_allowed");
        assertNotNull(wrong.header("Allow"), "a 405 keeps the Allow header");
        Asserts.error(http.post("/api/v1/providers", "{}", Map.of()), 405, "method_not_allowed");
    }
}
