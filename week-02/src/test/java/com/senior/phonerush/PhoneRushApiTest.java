package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;
import com.senior.phonerush.support.HttpSupport.Response;

/**
 * End-to-end HTTP behaviour against a real server on a random loopback port and the real PostgreSQL (lab mode OFF, which is
 * the default of the shared context). The server clock is the test's {@code MutableClock}, fixed at 2031-01-01T00:00:00Z.
 * Bodies are checked by substring and regex (no JSON library). These tests share the schema {@code phonerush_test} with the
 * other classes and must not run in parallel.
 */
@Timeout(120)
class PhoneRushApiTest extends AbstractPhoneRushTest {

    private static final Pattern RESERVATION_ID = Pattern.compile("\"reservationId\":\"([0-9a-f-]{36})\"");
    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    /** One cheap request through the checkout path warms classes and connections so the burst tests are not timing luck. */
    @BeforeEach
    void warmUp() {
        Response warm = reserve("S999", "warm-up-key-1");
        assertEquals(404, warm.status(), warm.body());
    }

    private Response putCartLine(String shopperId, int qty) {
        return http.put("/carts/" + shopperId + "/items/" + SKU, "{\"qty\":" + qty + "}");
    }

    private Response reserve(String shopperId, String key) {
        return http.post("/checkout/" + shopperId + "/reserve", null, Map.of("Idempotency-Key", key));
    }

    private Response confirm(String id, String method) {
        return http.post("/reservations/" + id + "/confirm", "{\"paymentMethod\":\"" + method + "\"}", Map.of());
    }

    private static String reservationId(Response response) {
        Matcher matcher = RESERVATION_ID.matcher(response.body());
        assertTrue(matcher.find(), "no reservationId in: " + response.body());
        return matcher.group(1);
    }

    /** Ten carts (all must be 200), then ten concurrent reserves with unique keys. */
    private List<Response> flashSale() {
        for (int i = 1; i <= 10; i++) {
            Response cart = putCartLine(shopper(i), 1);
            assertEquals(200, cart.status(), cart.body());
        }
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            String shopperId = shopper(i);
            tasks.add(() -> reserve(shopperId, "http-key-" + shopperId));
        }
        List<Response> responses = new ArrayList<>();
        for (Outcome<Response> outcome : Concurrent.runTogether(tasks)) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
            responses.add(outcome.value());
        }
        return responses;
    }

    @Test
    void tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock() {
        List<Response> responses = flashSale();
        long created = responses.stream().filter(r -> r.status() == 201).count();
        long rejected = responses.stream()
                .filter(r -> r.status() == 409 && r.bodyContains("\"error\":\"out_of_stock\"")).count();
        assertEquals(3, created, responses.toString());
        assertEquals(7, rejected, responses.toString());
    }

    @Test
    void afterTheFlashSaleTheInventoryShowsZeroAvailableAndIsReconciled() {
        flashSale();
        Response inventory = http.get("/inventory/" + SKU);
        assertEquals(200, inventory.status(), inventory.body());
        assertTrue(inventory.bodyContains("\"available\":0"), inventory.body());
        assertTrue(inventory.bodyContains("\"reconciled\":true"), inventory.body());
        assertTrue(inventory.bodyContains("\"total\":3"), inventory.body());
        assertTrue(inventory.bodyContains("\"reserved\":3"), inventory.body());
        assertTrue(inventory.bodyContains("\"confirmed\":0"), inventory.body());
    }

    @Test
    void aReservationResponseCarriesIdStatusAndExpiryFromTheInjectedClock() {
        assertEquals(200, putCartLine("S001", 1).status());
        Response response = reserve("S001", "shape-key-0001");
        assertEquals(201, response.status(), response.body());
        assertNotNull(reservationId(response));
        assertTrue(response.bodyContains("\"status\":\"RESERVED\""), response.body());
        assertTrue(response.bodyContains("\"shopperId\":\"S001\""), response.body());
        assertTrue(response.bodyContains("\"sku\":\"PHONE-001\""), response.body());
        assertTrue(response.bodyContains("\"qty\":1"), response.body());
        assertTrue(response.bodyContains("\"replayed\":false"), response.body());
        assertTrue(response.bodyContains("\"expiresAt\":\"2031-01-01T00:02:00Z\""), response.body());
    }

    @Test
    void replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation() {
        assertEquals(200, putCartLine("S001", 1).status());
        Response first = reserve("S001", "replay-key-0001");
        Response second = reserve("S001", "replay-key-0001");
        assertEquals(201, first.status(), first.body());
        assertEquals(200, second.status(), second.body());
        assertTrue(second.bodyContains("\"replayed\":true"), second.body());
        assertEquals(reservationId(first), reservationId(second));
        assertTrue(http.get("/inventory/" + SKU).bodyContains("\"available\":2"));
    }

    @Test
    void theSameKeyForAnotherShopperGives422IdempotencyKeyReused() {
        assertEquals(200, putCartLine("S001", 1).status());
        assertEquals(200, putCartLine("S002", 1).status());
        assertEquals(201, reserve("S001", "shared-key-0001").status());
        Response other = reserve("S002", "shared-key-0001");
        assertEquals(422, other.status(), other.body());
        assertTrue(other.bodyContains("\"error\":\"idempotency_key_reused\""), other.body());
        assertTrue(http.get("/inventory/" + SKU).bodyContains("\"available\":2"));
    }

    @Test
    void aSecondReservationWithANewKeyGives409AlreadyReserved() {
        assertEquals(200, putCartLine("S001", 1).status());
        assertEquals(201, reserve("S001", "first-key-0001").status());
        Response second = reserve("S001", "second-key-0001");
        assertEquals(409, second.status(), second.body());
        assertTrue(second.bodyContains("\"error\":\"already_reserved\""), second.body());
        assertTrue(http.get("/inventory/" + SKU).bodyContains("\"available\":2"));
    }

    @Test
    void aMissingIdempotencyKeyGives400() {
        assertEquals(200, putCartLine("S001", 1).status());
        Response response = http.post("/checkout/S001/reserve", null, Map.of());
        assertEquals(400, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        assertTrue(http.get("/inventory/" + SKU).bodyContains("\"available\":3"));
    }

    @Test
    void malformedIdempotencyKeysGive400() {
        assertEquals(200, putCartLine("S001", 1).status());
        for (String key : List.of("short", "has.dots.in.it", "bad key with spaces", "x".repeat(65), "semi;colon-key")) {
            Response response = reserve("S001", key);
            assertEquals(400, response.status(), "key '" + key + "': " + response.body());
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        assertEquals(201, reserve("S001", "x".repeat(64)).status());
    }

    @Test
    void anUnknownShopperWithoutACartGets404CartEmpty() {
        Response response = reserve("S777", "empty-key-0001");
        assertEquals(404, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"cart_empty\""), response.body());
    }

    @Test
    void badShopperIdsGive400OnCartAndCheckoutPaths() {
        assertEquals(400, reserve("bad%20id", "bad-id-key-01").status());
        assertEquals(400, reserve("S".repeat(33), "bad-id-key-02").status());
        assertEquals(400, http.put("/carts/bad%20id/items/" + SKU, "{\"qty\":1}").status());
        assertEquals(400, http.get("/carts/bad%20id").status());
        assertEquals(400, http.get("/carts/" + "S".repeat(33)).status());
    }

    @Test
    void cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack() {
        for (String body : List.of("{\"qty\":0}", "{\"qty\":3}", "{}", "{\"qty\":-1}")) {
            Response response = http.put("/carts/S001/items/" + SKU, body);
            assertEquals(400, response.status(), body + " -> " + response.body());
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        Response notJson = http.put("/carts/S001/items/" + SKU, "{\"qty\":\"two\"}");
        assertEquals(400, notJson.status(), notJson.body());
        assertTrue(http.get("/carts/S001").bodyContains("\"lines\":[]"));

        Response ok = putCartLine("S001", 2);
        assertEquals(200, ok.status(), ok.body());
        assertTrue(ok.bodyContains("\"qty\":2"), ok.body());
        Response read = http.get("/carts/S001");
        assertEquals(200, read.status());
        assertTrue(read.bodyContains("\"shopperId\":\"S001\""), read.body());
        assertTrue(read.bodyContains("\"sku\":\"PHONE-001\""), read.body());
    }

    @Test
    void addingToACartForAnUnknownSkuGives404UnknownSku() {
        Response response = http.put("/carts/S001/items/PHONE-999", "{\"qty\":1}");
        assertEquals(404, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"unknown_sku\""), response.body());
    }

    @Test
    void theProductEndpointReturnsThePriceAndCurrency() {
        Response response = http.get("/products/" + SKU);
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"sku\":\"PHONE-001\""), response.body());
        assertTrue(response.bodyContains("\"name\":\"PhoneRush X1\""), response.body());
        assertTrue(response.bodyContains("\"priceMinor\":4999900"), response.body());
        assertTrue(response.bodyContains("\"currency\":\"INR\""), response.body());
        assertTrue(response.bodyContains("\"available\":3"), response.body());
        Response missing = http.get("/products/PHONE-999");
        assertEquals(404, missing.status());
        assertTrue(missing.bodyContains("\"error\":\"unknown_sku\""), missing.body());
    }

    @Test
    void holdMsWithoutLabModeGives400LabOnly() {
        Response response = http.get("/products/" + SKU + "?holdMs=100");
        assertEquals(400, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"lab_only\""), response.body());
        assertEquals(200, http.get("/products/" + SKU + "?holdMs=0").status());
    }

    @Test
    void confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed() {
        assertEquals(200, putCartLine("S001", 1).status());
        String id = reservationId(reserve("S001", "confirm-key-0001"));
        Response first = confirm(id, "SIMULATED_OK");
        assertEquals(200, first.status(), first.body());
        assertTrue(first.bodyContains("\"status\":\"CONFIRMED\""), first.body());
        assertTrue(first.bodyContains("\"replayed\":false"), first.body());
        assertTrue(first.bodyContains("\"paymentRef\":\"SIM-"), first.body());
        Response again = confirm(id, "SIMULATED_OK");
        assertEquals(200, again.status(), again.body());
        assertTrue(again.bodyContains("\"status\":\"CONFIRMED\""), again.body());
        assertTrue(again.bodyContains("\"replayed\":true"), again.body());
        Response inventory = http.get("/inventory/" + SKU);
        assertTrue(inventory.bodyContains("\"confirmed\":1"), inventory.body());
        assertTrue(inventory.bodyContains("\"reconciled\":true"), inventory.body());
    }

    @Test
    void aDeclinedPaymentGives402AndLeavesTheReservationUnchanged() {
        assertEquals(200, putCartLine("S001", 1).status());
        String id = reservationId(reserve("S001", "decline-key-0001"));
        Response declined = confirm(id, "SIMULATED_DECLINE");
        assertEquals(402, declined.status(), declined.body());
        assertTrue(declined.bodyContains("\"error\":\"payment_declined\""), declined.body());
        Response current = http.get("/reservations/" + id);
        assertEquals(200, current.status(), current.body());
        assertTrue(current.bodyContains("\"status\":\"RESERVED\""), current.body());
        Response inventory = http.get("/inventory/" + SKU);
        assertTrue(inventory.bodyContains("\"available\":2"), inventory.body());
        assertTrue(inventory.bodyContains("\"reserved\":1"), inventory.body());
    }

    @Test
    void confirmWithAnUnknownMethodOrNoMethodGives400() {
        assertEquals(200, putCartLine("S001", 1).status());
        String id = reservationId(reserve("S001", "method-key-0001"));
        Response unknown = confirm(id, "BITCOIN");
        assertEquals(400, unknown.status(), unknown.body());
        assertTrue(unknown.bodyContains("\"error\":\"invalid_request\""), unknown.body());
        Response missing = http.post("/reservations/" + id + "/confirm", "{}", Map.of());
        assertEquals(400, missing.status(), missing.body());
        assertTrue(http.get("/reservations/" + id).bodyContains("\"status\":\"RESERVED\""));
    }

    @Test
    void confirmingARandomUuidGives404AndANonUuidGives400() {
        Response missing = confirm("3f2b7c1e-8a44-4d0b-9f55-0a1b2c3d4e5f", "SIMULATED_OK");
        assertEquals(404, missing.status(), missing.body());
        assertTrue(missing.bodyContains("\"error\":\"reservation_not_found\""), missing.body());
        Response malformed = confirm("not-a-uuid", "SIMULATED_OK");
        assertEquals(400, malformed.status(), malformed.body());
    }

    @Test
    void aReservationCanBeReadByIdAndAnUnknownIdGives404() {
        assertEquals(200, putCartLine("S001", 1).status());
        String id = reservationId(reserve("S001", "read-key-0001"));
        Response found = http.get("/reservations/" + id);
        assertEquals(200, found.status(), found.body());
        assertTrue(found.bodyContains("\"reservationId\":\"" + id + "\""), found.body());
        assertTrue(found.bodyContains("\"status\":\"RESERVED\""), found.body());
        Response missing = http.get("/reservations/3f2b7c1e-8a44-4d0b-9f55-0a1b2c3d4e5f");
        assertEquals(404, missing.status(), missing.body());
        assertEquals(400, http.get("/reservations/not-a-uuid").status());
    }

    @Test
    void aValidRequestIdIsEchoedAndAnInvalidOneIsReplacedByAGeneratedUuid() {
        Response valid = http.get("/products/" + SKU, Map.of("X-Request-Id", "my-request_123"));
        assertEquals(200, valid.status());
        assertEquals("my-request_123", valid.header("X-Request-Id"));

        for (String bad : List.of("bad id;with<stuff>", "a".repeat(65))) {
            Response replaced = http.get("/products/" + SKU, Map.of("X-Request-Id", bad));
            assertEquals(200, replaced.status());
            String echoed = replaced.header("X-Request-Id");
            assertNotNull(echoed);
            assertNotEquals(bad, echoed);
            assertTrue(UUID_TEXT.matcher(echoed).matches(), "not a generated UUID: " + echoed);
        }
        String generated = http.get("/products/" + SKU).header("X-Request-Id");
        assertNotNull(generated);
        assertTrue(UUID_TEXT.matcher(generated).matches(), generated);
    }

    @Test
    void anInvalidDeadlineHeaderGives400AndAValidOneIsAccepted() {
        for (String bad : List.of("abc", "0", "99999", "-1", "30001")) {
            Response response = http.get("/products/" + SKU, Map.of("X-Deadline-Ms", bad));
            assertEquals(400, response.status(), "X-Deadline-Ms: " + bad);
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        assertEquals(200, http.get("/products/" + SKU, Map.of("X-Deadline-Ms", "5000")).status());
        assertEquals(200, http.get("/products/" + SKU, Map.of("X-Deadline-Ms", "30000")).status());
    }

    @Test
    void anUnknownPathAndAWrongMethodUseTheApiErrorBodyShape() {
        Response unknown = http.get("/no/such/path");
        assertEquals(404, unknown.status(), unknown.body());
        assertTrue(unknown.bodyContains("\"status\":404"), unknown.body());
        assertTrue(unknown.bodyContains("\"error\":"), unknown.body());
        assertTrue(unknown.bodyContains("\"message\":"), unknown.body());

        Response wrongMethod = http.send("DELETE", "/products/" + SKU, null, Map.of());
        assertEquals(405, wrongMethod.status(), wrongMethod.body());
        assertTrue(wrongMethod.bodyContains("\"status\":405"), wrongMethod.body());
        assertTrue(wrongMethod.bodyContains("\"error\":"), wrongMethod.body());
        assertTrue(wrongMethod.bodyContains("\"message\":"), wrongMethod.body());
    }

    @Test
    void errorBodiesNeverContainExceptionNamesPackagesOrSql() {
        assertEquals(200, putCartLine("S001", 1).status());
        String id = reservationId(reserve("S001", "leak-key-0001"));
        List<Response> errors = new ArrayList<>();
        errors.add(http.post("/checkout/S001/reserve", null, Map.of()));
        errors.add(reserve("S777", "leak-key-0002"));
        errors.add(reserve("S001", "leak-key-0003"));
        errors.add(reserve("S001", "short"));
        errors.add(http.put("/carts/S001/items/" + SKU, "{\"qty\":0}"));
        errors.add(http.put("/carts/S001/items/" + SKU, "{not json"));
        errors.add(http.put("/carts/S001/items/PHONE-999", "{\"qty\":1}"));
        errors.add(http.get("/products/PHONE-999"));
        errors.add(http.get("/products/" + SKU + "?holdMs=5"));
        errors.add(http.get("/products/" + SKU + "?holdMs=abc"));
        errors.add(http.get("/reservations/not-a-uuid"));
        errors.add(http.get("/reservations/3f2b7c1e-8a44-4d0b-9f55-0a1b2c3d4e5f"));
        errors.add(confirm(id, "BITCOIN"));
        errors.add(confirm(id, "SIMULATED_DECLINE"));
        errors.add(http.get("/products/" + SKU, Map.of("X-Deadline-Ms", "abc")));
        errors.add(http.get("/nothing-here"));
        errors.add(http.send("DELETE", "/products/" + SKU, null, Map.of()));
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 600, response.toString());
            assertTrue(response.bodyContains("\"error\""), "no error field: " + response.body());
            assertFalse(response.bodyContains("Exception"), response.body());
            assertFalse(response.bodyContains("org."), response.body());
            assertFalse(response.bodyContains("SQL"), response.body());
            assertFalse(response.bodyContains("com.senior"), response.body());
            assertNotEquals(500, response.status(), response.body());
        }
    }
}
