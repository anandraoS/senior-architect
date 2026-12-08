package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;

/**
 * The token-protected administration endpoints (token {@code test-token-not-a-secret}, an obviously fake test value). The
 * case "no token configured" lives in {@code AdminDisabledApiTest} because it needs its own context. These tests share the
 * schema {@code phonerush_test} with the other classes and must not run in parallel.
 */
@Timeout(120)
class AdminApiTest extends AbstractPhoneRushTest {

    private static final String WRONG_TOKEN = "wrong-token-not-real";
    private static final String CONFIRM = "confirm=RESET-PHONERUSH";

    private static Map<String, String> auth(String token) {
        return Map.of("X-Admin-Token", token);
    }

    private Response stats(String token) {
        return http.get("/admin/stats", token == null ? Map.of() : auth(token));
    }

    private Response reset(String query, String token) {
        return http.post("/admin/fixture/reset" + query, null, token == null ? Map.of() : auth(token));
    }

    @Test
    void aWrongTokenGives401AndAMissingTokenGives401() {
        Response wrong = stats(WRONG_TOKEN);
        assertEquals(401, wrong.status(), wrong.body());
        assertTrue(wrong.bodyContains("\"error\":\"unauthorized\""), wrong.body());
        Response missing = stats(null);
        assertEquals(401, missing.status(), missing.body());
        assertEquals(401, http.post("/admin/expire", null, auth(WRONG_TOKEN)).status());
        assertEquals(401, reset("?stock=5&" + CONFIRM, WRONG_TOKEN).status());
        assertEquals(401, reset("?stock=5&" + CONFIRM, null).status());
        // Nothing was changed by the refused calls.
        assertEquals(3, stock().total());
    }

    @Test
    void theCorrectTokenGives200() {
        Response response = stats(TOKEN);
        assertEquals(200, response.status(), response.body());
        assertEquals(200, http.post("/admin/expire", null, auth(TOKEN)).status());
    }

    @Test
    void resetWithoutTheConfirmationValueGives400AndChangesNothing() {
        putCart("S001", 1);
        for (String query : List.of("?stock=5", "?stock=5&confirm=yes", "?stock=5&confirm=reset-phonerush", "")) {
            Response response = reset(query, TOKEN);
            assertEquals(400, response.status(), query + " -> " + response.body());
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        assertEquals(3, stock().total());
        assertEquals(1, carts.lines("S001").size());
    }

    @Test
    void resetWithConfirmAndStockFiveSetsTotalAndAvailableAndEmptiesReservationsAndCarts() {
        putCart("S001", 1);
        checkoutService.reserve(new ReserveCommand("S001", "admin-key-0001"));
        assertEquals(1, reservationRepo.count());

        Response response = reset("?stock=5&" + CONFIRM, TOKEN);
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"sku\":\"PHONE-001\""), response.body());
        assertTrue(response.bodyContains("\"stock\":5"), response.body());
        assertTrue(response.bodyContains("\"shoppers\":10"), response.body());

        Response inventory = http.get("/inventory/" + SKU);
        assertTrue(inventory.bodyContains("\"total\":5"), inventory.body());
        assertTrue(inventory.bodyContains("\"available\":5"), inventory.body());
        assertTrue(inventory.bodyContains("\"reconciled\":true"), inventory.body());
        assertEquals(0, reservationRepo.count());
        assertTrue(carts.lines("S001").isEmpty());
        // The only stock event left is the RESET marker written by the reset itself.
        assertEquals(1L, eventsRepo.count());
        assertEquals(1L, countEvents("RESET"));
    }

    @Test
    void stockAboveOneThousandOrNegativeOrNotANumberGives400() {
        for (String stock : List.of("1001", "-1", "999999999999", "abc")) {
            Response response = reset("?stock=" + stock + "&" + CONFIRM, TOKEN);
            assertEquals(400, response.status(), "stock=" + stock + " -> " + response.body());
        }
        assertEquals(200, reset("?stock=1000&" + CONFIRM, TOKEN).status());
        assertEquals(1000, stock().total());
        assertEquals(200, reset("?stock=0&" + CONFIRM, TOKEN).status());
        assertEquals(0, stock().total());
    }

    @Test
    void expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock() {
        Response none = http.post("/admin/expire", null, auth(TOKEN));
        assertEquals(200, none.status(), none.body());
        assertTrue(none.bodyContains("{\"expired\":0}"), none.body());

        putCart("S001", 1);
        putCart("S002", 1);
        checkoutService.reserve(new ReserveCommand("S001", "admin-key-0001"));
        checkoutService.reserve(new ReserveCommand("S002", "admin-key-0002"));
        assertEquals(1, stock().available());

        Response notYet = http.post("/admin/expire", null, auth(TOKEN));
        assertTrue(notYet.bodyContains("{\"expired\":0}"), notYet.body());

        clock.advance(Duration.ofSeconds(121));
        Response due = http.post("/admin/expire", null, auth(TOKEN));
        assertEquals(200, due.status(), due.body());
        assertTrue(due.bodyContains("{\"expired\":2}"), due.body());
        assertEquals(3, stock().available());
        assertTrue(http.post("/admin/expire", null, auth(TOKEN)).bodyContains("{\"expired\":0}"));
    }

    @Test
    void statsListTheAdmissionLanesThePoolAndTheExpiryCounters() {
        Response response = stats(TOKEN);
        String body = response.body();
        assertTrue(body.contains("\"admission\":{"), body);
        assertTrue(body.contains("\"checkout\":{"), body);
        assertTrue(body.contains("\"read\":{"), body);
        assertTrue(body.contains("\"pool\":{"), body);
        assertTrue(body.contains("\"virtualThreads\":false"), body);
        assertTrue(body.contains("\"expiry\":{"), body);
        assertTrue(body.contains("\"workerEnabled\":false"), body);
        assertEquals(10, JsonText.intFieldInSection(body, "pool", "max"));
        assertEquals(4, JsonText.intFieldInSection(body, "checkout", "maxConcurrent"));
        assertEquals(4, JsonText.intFieldInSection(body, "read", "maxConcurrent"));
        assertEquals(8, JsonText.intFieldInSection(body, "read", "maxQueue"));
        assertTrue(body.contains("\"mode\":\"bounded\""), body);
    }

    @Test
    void theTokenIsNeverEchoedInAnyResponseBodyOrHeader() {
        List<Response> responses = new ArrayList<>();
        responses.add(stats(TOKEN));
        responses.add(stats(WRONG_TOKEN));
        responses.add(stats(null));
        responses.add(http.post("/admin/expire", null, auth(TOKEN)));
        responses.add(http.post("/admin/expire", null, auth(WRONG_TOKEN)));
        responses.add(reset("?stock=3&" + CONFIRM, TOKEN));
        responses.add(reset("?stock=3", TOKEN));
        responses.add(reset("?stock=3&" + CONFIRM, WRONG_TOKEN));
        for (Response response : responses) {
            assertFalse(response.bodyContains(TOKEN), response.body());
            assertFalse(response.bodyContains(WRONG_TOKEN), response.body());
            response.headers().forEach((name, values) -> values.forEach(value -> {
                assertFalse(value.contains(TOKEN), "header " + name);
                assertFalse(value.contains(WRONG_TOKEN), "header " + name);
            }));
        }
    }
}
