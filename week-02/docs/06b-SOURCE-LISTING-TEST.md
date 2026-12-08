# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-02` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `src/test/java/com/senior/phonerush/AdminApiTest.java` | 172 | `73fa391ca370a19d8ce90dbc578a74fe574e6c79b950fc4e61410994c09d2944` |
| 2 | `src/test/java/com/senior/phonerush/AdminDisabledApiTest.java` | 62 | `33226d77ba85c47ef106186cb9634f099821731e3e56ed634e331f1facde3320` |
| 3 | `src/test/java/com/senior/phonerush/AtomicCheckoutTest.java` | 245 | `2e75e4a6003e5729236bb43ba87a1390e0703a9a43963332934c5b292b6d62bf` |
| 4 | `src/test/java/com/senior/phonerush/DeadlineCancellationTest.java` | 95 | `7078024b00dee6b4cf69c780ddb1149c314baafb61d8a147187c45b7d8059e8e` |
| 5 | `src/test/java/com/senior/phonerush/ExpiryTest.java` | 242 | `1c1c006c9375382b6c1bb84e649925eb81a7e135e1dfe532b1d5165374a27eb5` |
| 6 | `src/test/java/com/senior/phonerush/LabEndpointsTest.java` | 109 | `342dec48bcd8352c1004da9b6fdc8885e3b90c62ca153a37e60b7af0bfafb452` |
| 7 | `src/test/java/com/senior/phonerush/PhoneRushApiTest.java` | 380 | `7fcc1a6a5dda137dcddc61771d57386cee37433a1902d3b77aedc11305beecd4` |
| 8 | `src/test/java/com/senior/phonerush/PoolExhaustionTest.java` | 146 | `bfb540c67ae51237cadfdd56c8e02d65c2b3f66fd2dfdfd9ea62c2e44b6f5a08` |
| 9 | `src/test/java/com/senior/phonerush/ReadLaneSheddingTest.java` | 130 | `97338eb7b9883c827025fad50dc7a79c040001a56fd6a6b8ae4570ff462dcc79` |
| 10 | `src/test/java/com/senior/phonerush/SchemaConstraintsTest.java` | 152 | `adb54465dd33a4575413b4c5a9b2a07a587fa571b510749b743e59ce15a3ff06` |
| 11 | `src/test/java/com/senior/phonerush/SecureDefaultsTest.java` | 139 | `4aa942d0dfc002db31dd43a4a96c76e3129540266ffab9bfdef6c9866cf381f9` |
| 12 | `src/test/java/com/senior/phonerush/UnsafeCheckoutTest.java` | 269 | `bc798a11a6b594f595793998103f3da77a8123a8156eb85d5aeef6f1bae5f8b2` |
| 13 | `src/test/java/com/senior/phonerush/admission/AdmissionGateTest.java` | 255 | `9483d9cb191c054d2d847f761cbfa05061ae6e8964396f40c663e1b74d00af22` |
| 14 | `src/test/java/com/senior/phonerush/api/RequestContextTest.java` | 150 | `576590f9b4b2c8d7686bac8d95b9efedbf0ea8ada9f991135d2f70a78efd394e` |
| 15 | `src/test/java/com/senior/phonerush/support/AbstractPhoneRushTest.java` | 135 | `e2c8308e679f341fafa7b5998cc4f27c28d1b38f77d79028671838cf1dee8e43` |
| 16 | `src/test/java/com/senior/phonerush/support/Concurrent.java` | 84 | `7cf7a30622ed041441898d61c03e8c784e3d7c7d551915eb13b88844b117163f` |
| 17 | `src/test/java/com/senior/phonerush/support/DbTestSupport.java` | 96 | `0239b3f34a1dbe7d3250d7541b19875eb12d3f79626787548ef7f82597001835` |
| 18 | `src/test/java/com/senior/phonerush/support/HttpSupport.java` | 91 | `80d4ad855a1c15b0527c3fade9b14b5b3fc5ae42ca01fb1c8b80ba9d6e546383` |
| 19 | `src/test/java/com/senior/phonerush/support/JsonText.java` | 39 | `088527fc4463070c8fe0a6b6bdf91c735d598bbdadcd2b261ce69efa893e095a` |
| 20 | `src/test/java/com/senior/phonerush/support/MutableClock.java` | 50 | `8af1e4bc65204395b3307f575a75543504e726bc5383e7a81785a25b1ab5f005` |
| 21 | `src/test/java/com/senior/phonerush/support/TestClockConfig.java` | 25 | `3bf585d2accba8dd14028df225e307dfce9e46f6f007d05b40cc21caaf686151` |
| 22 | `src/test/java/com/senior/phonerush/support/Waits.java` | 44 | `ef0e352fae29480ec48c9e61df57505477e003f481ccac1fe3a4d59234c0b4ae` |

## `src/test/java/com/senior/phonerush/AdminApiTest.java`

`````java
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
`````

## `src/test/java/com/senior/phonerush/AdminDisabledApiTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;

/**
 * Secure default: with NO admin token configured (empty value) every admin endpoint answers 503 {@code admin_disabled}, even
 * to a caller that presents a token. Needs its own application context (different properties); the context is closed after
 * the class so its connection pool does not stay open. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=false"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class AdminDisabledApiTest extends AbstractPhoneRushTest {

    private static final String PRESENTED = "presented-token-not-real";

    @Test
    void statsGives503AdminDisabledWithoutAToken() {
        Response response = http.get("/admin/stats");
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void everyAdminEndpointStaysClosedEvenWhenATokenIsPresented() {
        Map<String, String> headers = Map.of("X-Admin-Token", PRESENTED);
        Response stats = http.get("/admin/stats", headers);
        Response expire = http.post("/admin/expire", null, headers);
        Response reset = http.post("/admin/fixture/reset?stock=5&confirm=RESET-PHONERUSH", null, headers);
        for (Response response : new Response[] {stats, expire, reset}) {
            assertEquals(503, response.status(), response.body());
            assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
            assertFalse(response.bodyContains(PRESENTED), response.body());
        }
        // The refused reset did not touch the fixture.
        assertEquals(3, stock().total());
    }

    @Test
    void publicEndpointsStillWorkWhileAdminIsDisabled() {
        assertEquals(200, http.get("/products/" + SKU).status());
        assertEquals(200, http.get("/inventory/" + SKU).status());
    }
}
`````

## `src/test/java/com/senior/phonerush/AtomicCheckoutTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;

/**
 * The correct checkout: one conditional UPDATE inside one transaction. Concurrency tests call the {@code CheckoutStrategy}
 * bean directly (the admission lane is covered elsewhere) from threads released together by a latch. These tests share the
 * schema {@code phonerush_test} with all other classes and must not run in parallel.
 */
@Timeout(120)
class AtomicCheckoutTest extends AbstractPhoneRushTest {

    /** Ten (or {@code shoppers}) shoppers with unique keys reserve at the same instant. */
    private List<Outcome<ReserveOutcome>> rush(int shoppers, int qty) {
        fillCarts(shoppers, qty);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 1; i <= shoppers; i++) {
            String shopperId = shopper(i);
            tasks.add(() -> strategy.reserve(new ReserveCommand(shopperId, "rush-key-" + shopperId)));
        }
        return Concurrent.runTogether(tasks);
    }

    private static long newReservations(List<Outcome<ReserveOutcome>> outcomes) {
        return outcomes.stream().filter(o -> o.ok() && !o.value().replayed()).count();
    }

    private static long outOfStock(List<Outcome<ReserveOutcome>> outcomes) {
        return outcomes.stream()
                .filter(o -> !o.ok() && o.apiStatus() == 409 && "out_of_stock".equals(o.apiCode()))
                .count();
    }

    @Test
    void tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        assertEquals(3, newReservations(outcomes), outcomes.toString());
        assertEquals(7, outOfStock(outcomes), outcomes.toString());
        assertEquals(10, outcomes.size());
    }

    @Test
    void afterTheRushStockReconcilesAndStockEventsSumToMinusThree() {
        rush(10, 1);
        StockView view = stock();
        assertEquals(0, view.available());
        assertEquals(3, view.reserved());
        assertEquals(0, view.confirmed());
        assertEquals(3, view.total());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-3L, eventsRepo.netDelta(SKU));
        assertEquals(3L, countEvents("RESERVE"));
    }

    @Test
    void theThreeWinnersAreThreeDifferentShoppersEachHoldingOneReservedRow() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        Set<String> winners = new HashSet<>();
        for (Outcome<ReserveOutcome> outcome : outcomes) {
            if (outcome.ok()) {
                winners.add(outcome.value().reservation().shopperId());
                assertEquals("RESERVED", outcome.value().reservation().status().name());
            }
        }
        assertEquals(3, winners.size());
        assertEquals(3, reservationRepo.count());
    }

    @Test
    void sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce() {
        putCart("S001", 1);
        ReserveCommand command = new ReserveCommand("S001", "replay-key-0001");
        ReserveOutcome first = checkoutService.reserve(command);
        ReserveOutcome second = checkoutService.reserve(command);
        assertFalse(first.replayed());
        assertTrue(second.replayed());
        assertEquals(first.reservation().id(), second.reservation().id());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(1L, countEvents("RESERVE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays() {
        putCart("S001", 1);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            tasks.add(() -> strategy.reserve(new ReserveCommand("S001", "dup-key-0001")));
        }
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        for (Outcome<ReserveOutcome> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(1, newReservations(outcomes), outcomes.toString());
        assertEquals(5, outcomes.stream().filter(o -> o.value().replayed()).count());
        Set<UUID> ids = new HashSet<>();
        outcomes.forEach(o -> ids.add(o.value().reservation().id()));
        assertEquals(1, ids.size());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
        assertEquals(1L, countEvents("RESERVE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock() {
        putCart("S001", 1);
        putCart("S002", 1);
        checkoutService.reserve(new ReserveCommand("S001", "shared-key-0001"));
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S002", "shared-key-0001")));
        assertEquals(422, e.status());
        assertEquals("idempotency_key_reused", e.code());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertTrue(stock().reconciled());
    }

    @Test
    void sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422() {
        putCart("S001", 1);
        putCart("S002", 1);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> strategy.reserve(new ReserveCommand("S001", "race-key-0001")));
        tasks.add(() -> strategy.reserve(new ReserveCommand("S002", "race-key-0001")));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        assertEquals(1, outcomes.stream().filter(Outcome::ok).count(), outcomes.toString());
        assertEquals(1, outcomes.stream()
                .filter(o -> o.apiStatus() == 422 && "idempotency_key_reused".equals(o.apiCode())).count(),
                outcomes.toString());
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertTrue(stock().reconciled());
    }

    @Test
    void secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged() {
        putCart("S001", 1);
        checkoutService.reserve(new ReserveCommand("S001", "first-key-0001"));
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S001", "second-key-0001")));
        assertEquals(409, e.status());
        assertEquals("already_reserved", e.code());
        // The failed attempt decremented inside its transaction; the rollback must have returned that unit.
        assertEquals(2, stock().available());
        assertEquals(1, reservationRepo.count());
        assertEquals(1L, countEvents("RESERVE"));
        assertEquals(-1L, eventsRepo.netDelta(SKU));
        assertTrue(stock().reconciled());
    }

    @Test
    void anEmptyCartGives404CartEmptyAndTouchesNothing() {
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S009", "empty-key-0001")));
        assertEquals(404, e.status());
        assertEquals("cart_empty", e.code());
        assertEquals(3, stock().available());
        assertEquals(0, reservationRepo.count());
        assertEquals(0L, countEvents("RESERVE"));
    }

    @Test
    void aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne() {
        fixture.reset(1);
        putCart("S001", 2);
        ApiException e = assertThrows(ApiException.class,
                () -> checkoutService.reserve(new ReserveCommand("S001", "big-key-0001")));
        assertEquals(409, e.status());
        assertEquals("out_of_stock", e.code());
        StockView view = stock();
        assertEquals(1, view.available());
        assertEquals(1, view.total());
        assertTrue(view.reconciled());
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void tenShoppersWithQuantityTwoCartsShareStockThreeAsOneReservationOfTwoUnits() {
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 2);
        assertEquals(1, newReservations(outcomes), outcomes.toString());
        assertEquals(9, outOfStock(outcomes), outcomes.toString());
        StockView view = stock();
        assertEquals(1, view.available());
        assertEquals(2, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-2L, eventsRepo.netDelta(SKU));
    }

    @Test
    void stockResetToZeroGivesOutOfStockToEveryone() {
        fixture.reset(0);
        List<Outcome<ReserveOutcome>> outcomes = rush(10, 1);
        assertEquals(10, outOfStock(outcomes), outcomes.toString());
        assertEquals(0, newReservations(outcomes));
        StockView view = stock();
        assertEquals(0, view.available());
        assertEquals(0, view.total());
        assertTrue(view.reconciled());
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void invalidStockValuesAreRejectedByTheFixtureResetWith400() {
        for (int invalid : new int[] {-1, 1001, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            ApiException e = assertThrows(ApiException.class, () -> fixture.reset(invalid), "stock " + invalid);
            assertEquals(400, e.status());
            assertEquals("invalid_request", e.code());
        }
        assertEquals(3, stock().total());
    }

    @Test
    void stockBoundariesZeroAndOneThousandAreAccepted() {
        assertEquals(1000, fixture.reset(1000));
        assertEquals(1000, stock().total());
        assertEquals(1000, stock().available());
        assertEquals(0, fixture.reset(0));
        assertEquals(0, stock().total());
        assertTrue(stock().reconciled());
    }
}
`````

## `src/test/java/com/senior/phonerush/DeadlineCancellationTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;
import com.senior.phonerush.support.Waits;

/**
 * Deadlines and cancellation: {@code /lab/slow} sets a server-side statement timeout, so PostgreSQL itself cancels a 3 s
 * {@code pg_sleep} after 300 ms (SQLSTATE 57014) and the request is answered 504 {@code deadline_exceeded} long before the
 * statement would have finished. The cancelled connection must go back to the pool. Own context (lab on), closed after the
 * class. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class DeadlineCancellationTest extends AbstractPhoneRushTest {

    private static final Duration LIMIT = Duration.ofSeconds(10);

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    @Test
    void aStatementWithAShortDeadlineIsCancelledAndAnswered504QuicklyInsteadOfRunningFor3Seconds() {
        long start = System.nanoTime();
        Response response = http.get("/lab/slow?ms=3000&deadlineMs=300");
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(504, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"deadline_exceeded\""), response.body());
        assertFalse(response.bodyContains("Exception"), response.body());
        assertTrue(elapsedMs < 2500, "cancellation took " + elapsedMs + " ms; the statement alone would take 3000 ms");
    }

    @Test
    void afterTheCancellationTheConnectionIsBackInThePoolAndReadsWork() {
        assertEquals(504, http.get("/lab/slow?ms=3000&deadlineMs=300").status());
        Response product = http.get("/products/" + SKU);
        assertEquals(200, product.status(), product.body());
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "pool", "active") == 0,
                () -> "connection not returned: " + statsBody());
    }

    @Test
    void moreCancellationsThanThePoolSizeNeverLeakAConnection() {
        int poolSize = JsonText.intFieldInSection(statsBody(), "pool", "max");
        for (int i = 0; i < poolSize + 2; i++) {
            Response response = http.get("/lab/slow?ms=2000&deadlineMs=100");
            assertEquals(504, response.status(), "call " + i + ": " + response.body());
        }
        assertEquals(200, http.get("/products/" + SKU).status());
        assertEquals(200, http.get("/inventory/" + SKU).status());
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "pool", "active") == 0,
                () -> "connections leaked: " + statsBody());
    }

    @Test
    void aStatementThatFinishesBeforeItsDeadlineSucceeds() {
        Response response = http.get("/lab/slow?ms=100&deadlineMs=2000");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"sleptMs\":100"), response.body());
        assertTrue(response.bodyContains("\"deadlineMs\":2000"), response.body());
        Response noDeadline = http.get("/lab/slow?ms=50");
        assertEquals(200, noDeadline.status(), noDeadline.body());
        assertTrue(noDeadline.bodyContains("\"deadlineMs\":0"), noDeadline.body());
    }

    @Test
    void outOfRangeSlowParametersGive400() {
        assertEquals(400, http.get("/lab/slow?ms=0").status());
        assertEquals(400, http.get("/lab/slow?ms=5001").status());
        assertEquals(400, http.get("/lab/slow?ms=100&deadlineMs=-1").status());
        assertEquals(400, http.get("/lab/slow?ms=100&deadlineMs=5001").status());
    }
}
`````

## `src/test/java/com/senior/phonerush/ExpiryTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;
import com.senior.phonerush.support.TestClockConfig;

/**
 * Expiry with a controllable clock: the {@code MutableClock} bean replaces the production clock, so deadlines are crossed by
 * moving the clock, never by waiting. The background worker is disabled; sweeps are explicit calls. These tests share the
 * schema {@code phonerush_test} and must not run in parallel.
 */
@Timeout(120)
class ExpiryTest extends AbstractPhoneRushTest {

    private static final int BATCH = 50;

    /** Reserves one unit for the shopper at the current clock instant. */
    private Reservation reserve(String shopperId, String key) {
        putCart(shopperId, 1);
        ReserveOutcome outcome = strategy.reserve(new ReserveCommand(shopperId, key));
        assertFalse(outcome.replayed());
        return outcome.reservation();
    }

    private static Duration ttlOf(Reservation reservation) {
        return Duration.between(reservation.createdAt(), reservation.expiresAt());
    }

    private ReservationStatus statusOf(UUID id) {
        return reservationRepo.findById(id).orElseThrow().status();
    }

    private int sweep() {
        return expiry.expireDue(clock.instant(), BATCH);
    }

    @Test
    void afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        assertEquals(2, stock().available());
        clock.advance(ttlOf(reservation).plusSeconds(1));

        assertEquals(1, sweep());

        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        StockView view = stock();
        assertEquals(3, view.available());
        assertEquals(0, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(1L, countEvents("EXPIRE"));
        assertEquals(1L, countEvents("RESERVE"));
        assertEquals(0L, eventsRepo.netDelta(SKU));
    }

    @Test
    void aSecondSweepReleasesNothingSoNothingIsRestoredTwice() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));
        assertEquals(1, sweep());
        assertEquals(0, sweep());
        assertEquals(3, stock().available());
        assertEquals(1L, countEvents("EXPIRE"));
        assertTrue(stock().reconciled());
    }

    @Test
    void aReservationBeforeItsDeadlineIsNotExpired() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).minusSeconds(1));
        assertEquals(0, sweep());
        assertEquals(ReservationStatus.RESERVED, statusOf(reservation.id()));
        assertEquals(2, stock().available());
        assertEquals(0L, countEvents("EXPIRE"));
    }

    @Test
    void confirmAfterTheSweepGives409ReservationExpired() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));
        sweep();
        ApiException e = assertThrows(ApiException.class, () -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
        assertEquals(409, e.status());
        assertEquals("reservation_expired", e.code());
        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        assertEquals(3, stock().available());
    }

    @Test
    void confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(reservation).plusSeconds(1));

        ApiException e = assertThrows(ApiException.class, () -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
        assertEquals(409, e.status());
        assertEquals("reservation_expired", e.code());
        assertEquals(ReservationStatus.RESERVED, statusOf(reservation.id()), "the failed confirm must not change state");
        assertEquals(2, stock().available());

        assertEquals(1, sweep());
        assertEquals(0, sweep());
        assertEquals(3, stock().available());
        assertEquals(ReservationStatus.EXPIRED, statusOf(reservation.id()));
        assertTrue(stock().reconciled());
    }

    @Test
    void confirmBeforeTheDeadlineSucceedsAndALaterSweepDoesNotReleaseIt() {
        Reservation reservation = reserve("S001", "exp-key-0001");
        clock.advance(Duration.ofSeconds(10));
        ReserveOutcome confirmed = confirmService.confirm(reservation.id(), "SIMULATED_OK");
        assertEquals(ReservationStatus.CONFIRMED, confirmed.reservation().status());
        assertFalse(confirmed.replayed());
        assertTrue(confirmed.reservation().paymentRef().startsWith("SIM-"), confirmed.reservation().paymentRef());

        clock.advance(ttlOf(reservation).plusSeconds(60));
        assertEquals(0, sweep());
        assertEquals(ReservationStatus.CONFIRMED, statusOf(reservation.id()));
        StockView view = stock();
        assertEquals(2, view.available());
        assertEquals(1, view.confirmed());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(0L, countEvents("EXPIRE"));
    }

    @Test
    void anExpiredReservationFreesTheShopperToReserveAgain() {
        Reservation first = reserve("S001", "exp-key-0001");
        clock.advance(ttlOf(first).plusSeconds(1));
        assertEquals(1, sweep());

        ReserveOutcome second = strategy.reserve(new ReserveCommand("S001", "exp-key-0002"));
        assertFalse(second.replayed());
        assertEquals(ReservationStatus.RESERVED, second.reservation().status());
        assertEquals(2, stock().available());
        assertTrue(stock().reconciled());
    }

    /**
     * At exactly {@code expires_at} the guards are: confirm needs {@code expires_at > now} (false) and expiry needs
     * {@code expires_at <= now} (true), so expiry always wins deterministically, however the two calls are scheduled.
     * Twenty rounds with both calls released together; every round must end EXPIRED with the unit returned.
     */
    @Test
    void confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired() {
        for (int round = 0; round < 20; round++) {
            fixture.reset(3);
            clock.setInstant(TestClockConfig.START);
            Reservation reservation = reserve("S001", "race-key-" + round);
            clock.setInstant(reservation.expiresAt());

            List<Callable<Object>> tasks = new ArrayList<>();
            tasks.add(() -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
            tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
            List<Outcome<Object>> outcomes = Concurrent.runTogether(tasks);

            ReservationStatus status = statusOf(reservation.id());
            assertTrue(status == ReservationStatus.CONFIRMED || status == ReservationStatus.EXPIRED, "round " + round);
            StockView view = stock();
            assertTrue(view.reconciled(), "round " + round + ": " + view);
            assertEquals(view.total() - view.confirmed(), view.available(), "round " + round + ": " + view);
            assertEquals(ReservationStatus.EXPIRED, status, "round " + round + ": " + outcomes);
            assertEquals(409, outcomes.get(0).apiStatus(), "round " + round + ": " + outcomes);
            assertEquals("reservation_expired", outcomes.get(0).apiCode());
            assertTrue(outcomes.get(1).ok(), "round " + round + ": " + outcomes);
            assertEquals(1, outcomes.get(1).value(), "round " + round);
            assertEquals(3, view.available(), "round " + round);
        }
    }

    /** One millisecond before the deadline the roles flip: confirm is legal, expiry is not, confirm wins every round. */
    @Test
    void confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed() {
        for (int round = 0; round < 20; round++) {
            fixture.reset(3);
            clock.setInstant(TestClockConfig.START);
            Reservation reservation = reserve("S001", "pre-key-" + round);
            clock.setInstant(reservation.expiresAt().minusMillis(1));

            List<Callable<Object>> tasks = new ArrayList<>();
            tasks.add(() -> confirmService.confirm(reservation.id(), "SIMULATED_OK"));
            tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
            List<Outcome<Object>> outcomes = Concurrent.runTogether(tasks);

            assertTrue(outcomes.get(0).ok(), "round " + round + ": " + outcomes);
            assertEquals(0, outcomes.get(1).value(), "round " + round + ": " + outcomes);
            assertEquals(ReservationStatus.CONFIRMED, statusOf(reservation.id()), "round " + round);
            StockView view = stock();
            assertTrue(view.reconciled(), "round " + round + ": " + view);
            assertEquals(view.total() - view.confirmed(), view.available(), "round " + round);
            assertEquals(2, view.available(), "round " + round);
        }
    }

    @Test
    void twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce() {
        Instant created = clock.instant();
        Duration ttl = null;
        for (int i = 1; i <= 3; i++) {
            Reservation reservation = reserve(shopper(i), "multi-key-" + i + "-0000");
            ttl = ttlOf(reservation);
        }
        assertEquals(0, stock().available());
        clock.setInstant(created.plus(ttl).plusSeconds(1));

        List<Callable<Integer>> tasks = new ArrayList<>();
        tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
        tasks.add(() -> expiry.expireDue(clock.instant(), BATCH));
        List<Outcome<Integer>> outcomes = Concurrent.runTogether(tasks);

        for (Outcome<Integer> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(3, outcomes.get(0).value() + outcomes.get(1).value(), outcomes.toString());
        StockView view = stock();
        assertEquals(3, view.available());
        assertEquals(0, view.reserved());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(3L, countEvents("EXPIRE"));
    }
}
`````

## `src/test/java/com/senior/phonerush/LabEndpointsTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;

/**
 * The lab endpoints, which exist only with {@code phonerush.lab.enabled=true}: context propagation across threads, the
 * pinning pair and parameter validation. Own context (lab on), closed after the class. Platform threads (the default), so
 * {@code virtualThread} is false on the request thread. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class LabEndpointsTest extends AbstractPhoneRushTest {

    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    @Test
    void contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap() {
        Response response = http.get("/lab/context", Map.of("X-Request-Id", "ctx-test-12345"));
        assertEquals(200, response.status(), response.body());
        String body = response.body();
        assertTrue(body.contains("\"requestThread\":\"ctx-test-12345\""), body);
        assertTrue(body.contains("\"naivePlatform\":\"none\""), body);
        assertTrue(body.contains("\"wrappedPlatform\":\"ctx-test-12345\""), body);
        assertTrue(body.contains("\"naiveVirtual\":\"none\""), body);
        assertTrue(body.contains("\"wrappedVirtual\":\"ctx-test-12345\""), body);
        assertEquals("ctx-test-12345", response.header("X-Request-Id"));
    }

    @Test
    void contextEndpointUsesTheGeneratedIdWhenNoneIsSent() {
        Response response = http.get("/lab/context");
        assertEquals(200, response.status(), response.body());
        String requestThread = JsonText.stringField(response.body(), "requestThread");
        assertTrue(UUID_TEXT.matcher(requestThread).matches(), requestThread);
        assertEquals(requestThread, JsonText.stringField(response.body(), "wrappedPlatform"));
        assertEquals(requestThread, JsonText.stringField(response.body(), "wrappedVirtual"));
        assertEquals("none", JsonText.stringField(response.body(), "naivePlatform"));
        assertEquals("none", JsonText.stringField(response.body(), "naiveVirtual"));
        assertEquals(requestThread, response.header("X-Request-Id"));
        assertNotEquals("none", requestThread);
    }

    @Test
    void pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag() {
        Response pin = http.get("/lab/pin?ms=20");
        assertEquals(200, pin.status(), pin.body());
        assertTrue(pin.bodyContains("\"variant\":\"synchronized\""), pin.body());
        assertTrue(pin.bodyContains("\"ms\":20"), pin.body());
        assertTrue(Pattern.compile("\"virtualThread\":(true|false)").matcher(pin.body()).find(), pin.body());
        assertTrue(pin.bodyContains("\"virtualThread\":false"), "platform threads are the default: " + pin.body());

        Response nopin = http.get("/lab/nopin?ms=20");
        assertEquals(200, nopin.status(), nopin.body());
        assertTrue(nopin.bodyContains("\"variant\":\"reentrantlock\""), nopin.body());
        assertTrue(nopin.bodyContains("\"ms\":20"), nopin.body());
        assertTrue(Pattern.compile("\"virtualThread\":(true|false)").matcher(nopin.body()).find(), nopin.body());
    }

    @Test
    void msOutOfRangeOrNotANumberGives400() {
        for (String path : new String[] {
            "/lab/pin?ms=0", "/lab/pin?ms=5001", "/lab/nopin?ms=-1", "/lab/nopin?ms=5001", "/lab/hold?ms=0",
            "/lab/hold?ms=5001", "/lab/pin?ms=abc", "/lab/hold"}) {
            Response response = http.get(path);
            assertEquals(400, response.status(), path + " -> " + response.body());
        }
        Response range = http.get("/lab/pin?ms=5001");
        assertTrue(range.bodyContains("\"error\":\"invalid_request\""), range.body());
    }

    @Test
    void holdAndTheProductHoldKnobWorkInLabModeAndAreRangeChecked() {
        Response hold = http.get("/lab/hold?ms=50");
        assertEquals(200, hold.status(), hold.body());
        assertTrue(hold.bodyContains("\"heldMs\":50"), hold.body());

        Response product = http.get("/products/" + SKU + "?holdMs=50");
        assertEquals(200, product.status(), product.body());
        assertTrue(product.bodyContains("\"sku\":\"PHONE-001\""), product.body());

        for (String holdMs : new String[] {"-1", "5001"}) {
            Response bad = http.get("/products/" + SKU + "?holdMs=" + holdMs);
            assertEquals(400, bad.status(), holdMs + " -> " + bad.body());
            assertTrue(bad.bodyContains("\"error\":\"invalid_request\""), bad.body());
        }
    }
}
`````

## `src/test/java/com/senior/phonerush/PhoneRushApiTest.java`

`````java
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
`````

## `src/test/java/com/senior/phonerush/PoolExhaustionTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;
import com.senior.phonerush.support.Waits;

/**
 * Connection-pool exhaustion with a pool of only 2 connections and a 300 ms connection timeout. Two {@code /lab/hold}
 * requests pin both connections inside PostgreSQL ({@code pg_sleep}); a third request needing a connection must be answered
 * 503 {@code db_busy} within the connection timeout, and everything works again once the holds end. Own context (lab on,
 * small pool), closed after the class. Waits are bounded polls on {@code /admin/stats}. Shares the schema
 * {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true",
            "spring.datasource.hikari.maximum-pool-size=2",
            "spring.datasource.hikari.minimum-idle=2",
            "spring.datasource.hikari.connection-timeout=300",
            "phonerush.admission.read.max-concurrent=8"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class PoolExhaustionTest extends AbstractPhoneRushTest {

    private static final int HOLD_MS = 1500;
    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;
    private final List<Future<Response>> holds = new ArrayList<>();

    @BeforeEach
    void startExecutor() {
        executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "pool-test-hold");
            thread.setDaemon(true);
            return thread;
        });
        holds.clear();
    }

    /** Waits for every hold to finish (bounded) so no test leaves connections pinned for the next one. */
    @AfterEach
    void finishHolds() {
        for (Future<Response> hold : holds) {
            try {
                hold.get(15, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                hold.cancel(true);
            }
        }
        executor.shutdownNow();
    }

    private void startTwoHolds() {
        HttpSupport holdClient = new HttpSupport(port, Duration.ofSeconds(20));
        for (int i = 0; i < 2; i++) {
            holds.add(executor.submit(() -> holdClient.get("/lab/hold?ms=" + HOLD_MS)));
        }
        Waits.until(LIMIT, () -> poolActive() == 2, () -> "pool never showed 2 active connections: " + statsBody());
    }

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    private int poolActive() {
        return JsonText.intFieldInSection(statsBody(), "pool", "active");
    }

    private void awaitHoldsAndAssertTheyFinishedNormally() throws Exception {
        for (Future<Response> hold : holds) {
            Response response = hold.get(15, TimeUnit.SECONDS);
            assertEquals(200, response.status(), response.body());
            assertTrue(response.bodyContains("\"heldMs\":" + HOLD_MS), response.body());
        }
    }

    @Test
    void aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool() throws Exception {
        startTwoHolds();
        long start = System.nanoTime();
        Response third = http.get("/products/" + SKU);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals(503, third.status(), third.body());
        assertTrue(third.bodyContains("\"error\":\"db_busy\""), third.body());
        assertEquals("1", third.header("Retry-After"));
        assertFalse(third.bodyContains("Exception"), third.body());
        assertTrue(elapsedMs < 2500, "db_busy took " + elapsedMs + " ms");
        awaitHoldsAndAssertTheyFinishedNormally();
    }

    @Test
    void afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle() throws Exception {
        startTwoHolds();
        awaitHoldsAndAssertTheyFinishedNormally();

        Response recovered = http.get("/products/" + SKU);
        assertEquals(200, recovered.status(), recovered.body());
        assertTrue(recovered.bodyContains("\"priceMinor\":4999900"), recovered.body());
        Waits.until(LIMIT, () -> poolActive() == 0, () -> "pool still busy: " + statsBody());
        assertEquals(2, JsonText.intFieldInSection(statsBody(), "pool", "max"));
    }

    @Test
    void aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards() throws Exception {
        putCart("S001", 1);
        startTwoHolds();
        Response during = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "pool-key-0001"));
        assertEquals(503, during.status(), during.body());
        assertTrue(during.bodyContains("\"error\":\"db_busy\""), during.body());
        awaitHoldsAndAssertTheyFinishedNormally();

        assertEquals(3, stock().available());
        assertEquals(0, reservationRepo.count());
        Response after = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "pool-key-0001"));
        assertEquals(201, after.status(), after.body());
        assertEquals(2, stock().available());
    }
}
`````

## `src/test/java/com/senior/phonerush/ReadLaneSheddingTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;
import com.senior.phonerush.support.Waits;

/**
 * Load shedding and protected capacity: the read lane allows ONE request at a time and has NO waiting room, the pool is the
 * normal 10. While one {@code /lab/hold} occupies the read lane, a second read is shed at once with 503
 * {@code admission_rejected} and a {@code Retry-After} header, while the separate checkout lane still serves a reserve.
 * Own context (lab on, tiny read lane), closed after the class. Waits are bounded polls on {@code /admin/stats}. Shares the
 * schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true",
            "phonerush.admission.read.max-concurrent=1",
            "phonerush.admission.read.max-queue=0",
            "phonerush.admission.read.max-wait-ms=500"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class ReadLaneSheddingTest extends AbstractPhoneRushTest {

    private static final int HOLD_MS = 3000;
    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;
    private Future<Response> hold;

    @BeforeEach
    void startExecutor() {
        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "lane-test-hold");
            thread.setDaemon(true);
            return thread;
        });
        hold = null;
    }

    @AfterEach
    void finishHold() {
        if (hold != null) {
            try {
                hold.get(15, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                hold.cancel(true);
            }
        }
        executor.shutdownNow();
    }

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    private void startHoldAndWaitUntilItOccupiesTheReadLane() {
        HttpSupport holdClient = new HttpSupport(port, Duration.ofSeconds(20));
        hold = executor.submit(() -> holdClient.get("/lab/hold?ms=" + HOLD_MS));
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "read", "inflight") == 1,
                () -> "read lane never showed one request in flight: " + statsBody());
    }

    private void assertHoldFinishedNormally() throws Exception {
        Response response = hold.get(15, TimeUnit.SECONDS);
        assertEquals(200, response.status(), response.body());
    }

    @Test
    void aReadWhileTheReadLaneIsFullIsShedWith503AdmissionRejectedAndRetryAfter() throws Exception {
        startHoldAndWaitUntilItOccupiesTheReadLane();
        Response shed = http.get("/products/" + SKU);
        assertEquals(503, shed.status(), shed.body());
        assertTrue(shed.bodyContains("\"error\":\"admission_rejected\""), shed.body());
        assertEquals("1", shed.header("Retry-After"));
        assertHoldFinishedNormally();
    }

    @Test
    void theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated() throws Exception {
        putCart("S001", 1);
        startHoldAndWaitUntilItOccupiesTheReadLane();

        // Proof that the read lane is saturated right now ...
        Response shed = http.get("/inventory/" + SKU);
        assertEquals(503, shed.status(), shed.body());
        assertTrue(shed.bodyContains("\"error\":\"admission_rejected\""), shed.body());
        // ... and the protected checkout lane is unaffected.
        Response reserved = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "lane-key-0001"));
        assertEquals(201, reserved.status(), reserved.body());
        assertTrue(reserved.bodyContains("\"status\":\"RESERVED\""), reserved.body());
        assertHoldFinishedNormally();
    }

    @Test
    void afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest() throws Exception {
        startHoldAndWaitUntilItOccupiesTheReadLane();
        assertEquals(503, http.get("/products/" + SKU).status());
        assertHoldFinishedNormally();

        Response recovered = http.get("/products/" + SKU);
        assertEquals(200, recovered.status(), recovered.body());
        String stats = statsBody();
        assertTrue(JsonText.intFieldInSection(stats, "read", "rejectedQueueFull") >= 1, stats);
        assertEquals(0, JsonText.intFieldInSection(stats, "read", "inflight"), stats);
        assertEquals(0, JsonText.intFieldInSection(stats, "checkout", "rejectedQueueFull"), stats);
    }
}
`````

## `src/test/java/com/senior/phonerush/SchemaConstraintsTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.support.AbstractPhoneRushTest;

/**
 * The database itself must refuse impossible states, whatever the application code does. Everything here goes straight
 * through the repositories or {@code JdbcClient} against the real PostgreSQL (schema {@code phonerush_test}); these tests
 * share that schema with every other test class and must not run in parallel.
 */
class SchemaConstraintsTest extends AbstractPhoneRushTest {

    private Reservation reservation(String key, String shopperId, ReservationStatus status) {
        Instant now = clock.instant();
        return new Reservation(UUID.randomUUID(), key, shopperId, SKU, 1, status, null, now, now.plusSeconds(120), now);
    }

    private static boolean isPlainConstraintViolation(RuntimeException e) {
        return e instanceof DataIntegrityViolationException && !(e instanceof DuplicateKeyException);
    }

    @Test
    void negativeStockIsRejectedByTheCheckConstraint() {
        RuntimeException available = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET available = -1 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(available), String.valueOf(available));
        RuntimeException total = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET total = -1, available = 0 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(total), String.valueOf(total));
        assertTrue(stock().reconciled());
        assertEquals(3, stock().available());
    }

    @Test
    void availableAboveTotalIsRejected() {
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET available = total + 1 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        assertEquals(3, stock().available());
    }

    @Test
    void cartQuantityZeroIsRejected() {
        RuntimeException e = assertThrows(RuntimeException.class, () -> carts.upsert("S001", SKU, 0, clock.instant()));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        assertTrue(carts.lines("S001").isEmpty());
    }

    @Test
    void cartQuantityThreeIsRejectedButOneAndTwoAreAccepted() {
        RuntimeException e = assertThrows(RuntimeException.class, () -> carts.upsert("S001", SKU, 3, clock.instant()));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        carts.upsert("S001", SKU, 1, clock.instant());
        assertEquals(1, carts.lines("S001").get(0).qty());
        carts.upsert("S001", SKU, 2, clock.instant());
        assertEquals(2, carts.lines("S001").get(0).qty());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedAsDuplicateKey() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.RESERVED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0001", "S002", ReservationStatus.RESERVED)));
        assertEquals(1, reservationRepo.count());
    }

    @Test
    void secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.RESERVED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.RESERVED)));
        assertEquals(1, reservationRepo.count());
    }

    @Test
    void aConfirmedReservationAlsoBlocksANewActiveOne() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.CONFIRMED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.RESERVED)));
        reservationRepo.insert(reservation("schema-key-0003", "S002", ReservationStatus.RESERVED));
        assertEquals(2, reservationRepo.count());
    }

    @Test
    void anExpiredReservationDoesNotBlockANewReservedOne() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.EXPIRED));
        reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.EXPIRED));
        reservationRepo.insert(reservation("schema-key-0003", "S001", ReservationStatus.RESERVED));
        assertEquals(3, reservationRepo.count());
    }

    @Test
    void reservationForAnUnknownSkuIsRejectedByTheForeignKey() {
        Instant now = clock.instant();
        Reservation orphan = new Reservation(UUID.randomUUID(), "schema-key-0001", "S001", "NO-SUCH-SKU", 1,
                ReservationStatus.RESERVED, null, now, now.plusSeconds(120), now);
        RuntimeException e = assertThrows(RuntimeException.class, () -> reservationRepo.insert(orphan));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        RuntimeException cart = assertThrows(RuntimeException.class,
                () -> carts.upsert("S001", "NO-SUCH-SKU", 1, clock.instant()));
        assertTrue(isPlainConstraintViolation(cart), String.valueOf(cart));
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void stockEventReasonMustBeOneOfTheFourKnownValues() {
        Instant now = clock.instant();
        long before = eventsRepo.count();
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> eventsRepo.append(SKU, -1, "BOGUS", null, now));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        for (String reason : new String[] {"RESERVE", "EXPIRE", "RESET", "UNSAFE_RESERVE"}) {
            eventsRepo.append(SKU, 0, reason, null, now);
        }
        assertEquals(before + 4, eventsRepo.count());
    }

    @Test
    void reservationStatusQuantityAndProductPriceAreChecked() {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        String insert = "INSERT INTO reservations (id, idempotency_key, shopper_id, sku, qty, status, created_at, expires_at,"
                + " updated_at) VALUES (:id, :key, 'S001', :sku, :qty, :status, :now, :now, :now)";
        RuntimeException badStatus = assertThrows(RuntimeException.class, () -> jdbc.sql(insert)
                .param("id", UUID.randomUUID()).param("key", "schema-key-0001").param("sku", SKU)
                .param("qty", Integer.valueOf(1)).param("status", "BOGUS").param("now", now).update());
        assertTrue(isPlainConstraintViolation(badStatus), String.valueOf(badStatus));
        RuntimeException badQty = assertThrows(RuntimeException.class, () -> jdbc.sql(insert)
                .param("id", UUID.randomUUID()).param("key", "schema-key-0002").param("sku", SKU)
                .param("qty", Integer.valueOf(0)).param("status", "RESERVED").param("now", now).update());
        assertTrue(isPlainConstraintViolation(badQty), String.valueOf(badQty));
        RuntimeException badPrice = assertThrows(RuntimeException.class, () -> jdbc.sql(
                        "INSERT INTO products (sku, name, price_minor, currency) VALUES ('SCHEMA-TEST', 'x', 0, 'INR')")
                .update());
        assertTrue(isPlainConstraintViolation(badPrice), String.valueOf(badPrice));
        assertFalse(reservationRepo.count() > 0);
    }
}
`````

## `src/test/java/com/senior/phonerush/SecureDefaultsTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.config.StrategyConfig;
import com.senior.phonerush.lab.LabController;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;

/**
 * The secure defaults, on the shared default context (lab mode OFF): lab endpoints do not exist, only {@code health} and
 * {@code metrics} are exposed by the actuator, the server is bound to loopback, and the flawed lab choices (unsafe checkout,
 * unbounded admission) are refused unless lab mode is on. The configuration checks build the typed properties by hand and
 * call the production code directly. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@Timeout(60)
class SecureDefaultsTest extends AbstractPhoneRushTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;
    @Autowired
    private PlatformTransactionManager txManager;

    private static PhoneRushProperties props(String reservationMode, int ttlSeconds, String admissionMode, boolean lab) {
        return new PhoneRushProperties(
                new PhoneRushProperties.Fixture("PHONE-001", 3),
                new PhoneRushProperties.Reservation(ttlSeconds, reservationMode),
                new PhoneRushProperties.Expiry(false, 1000, 50),
                new PhoneRushProperties.Admission(admissionMode,
                        new PhoneRushProperties.Lane(4, 8, 500), new PhoneRushProperties.Lane(4, 8, 500)),
                new PhoneRushProperties.Admin(""),
                new PhoneRushProperties.Lab(lab, 0));
    }

    private CheckoutStrategy choose(PhoneRushProperties properties) {
        return new StrategyConfig().checkoutStrategy(
                properties, inventoryRepo, carts, reservationRepo, eventsRepo, txManager, clock);
    }

    @Test
    void labEndpointsDoNotExistWhenLabModeIsOff() {
        for (String path : new String[] {
            "/lab/hold?ms=10", "/lab/slow?ms=10", "/lab/pin?ms=10", "/lab/nopin?ms=10", "/lab/context"}) {
            Response response = http.get(path);
            assertEquals(404, response.status(), path + " -> " + response.body());
        }
        assertEquals(0, context.getBeanNamesForType(LabController.class).length);
    }

    @Test
    void healthIsExposedAndReportsUp() {
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertTrue(health.bodyContains("\"status\":\"UP\""), health.body());
    }

    @Test
    void metricsAreExposed() {
        Response metrics = http.get("/actuator/metrics");
        assertEquals(200, metrics.status(), metrics.body());
        assertTrue(metrics.bodyContains("names"), metrics.body());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() {
        for (String endpoint : new String[] {"env", "beans", "heapdump", "threaddump", "mappings", "configprops",
            "loggers", "shutdown"}) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt() {
        for (String mode : new String[] {"unbounded", "UNBOUNDED"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> new Admission(props("atomic", 120, mode, false)));
            assertTrue(e.getMessage().contains("phonerush.lab.enabled=true"), e.getMessage());
        }
        Admission unbounded = new Admission(props("atomic", 120, "unbounded", true));
        assertEquals("unbounded", unbounded.read().stats().mode());
        Admission bounded = new Admission(props("atomic", 120, "bounded", false));
        assertEquals("bounded", bounded.checkout().stats().mode());
        assertEquals(4, bounded.checkout().stats().maxConcurrent());
    }

    @Test
    void theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt() {
        for (String mode : new String[] {"unsafe", "UNSAFE"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> choose(props(mode, 120, "bounded", false)));
            assertTrue(e.getMessage().contains("phonerush.lab.enabled=true"), e.getMessage());
        }
        assertInstanceOf(UnsafeCheckoutStrategy.class, choose(props("unsafe", 120, "bounded", true)));
        assertInstanceOf(AtomicCheckoutStrategy.class, choose(props("atomic", 120, "bounded", false)));
    }

    @Test
    void unknownModesAndAnInvalidTtlAreRefused() {
        IllegalStateException reservation = assertThrows(IllegalStateException.class,
                () -> choose(props("bogus", 120, "bounded", true)));
        assertTrue(reservation.getMessage().contains("atomic or unsafe"), reservation.getMessage());
        IllegalStateException admission = assertThrows(IllegalStateException.class,
                () -> new Admission(props("atomic", 120, "bogus", true)));
        assertTrue(admission.getMessage().contains("bounded or unbounded"), admission.getMessage());
        IllegalStateException ttl = assertThrows(IllegalStateException.class,
                () -> choose(props("atomic", 0, "bounded", false)));
        assertTrue(ttl.getMessage().contains("ttl-seconds"), ttl.getMessage());
    }

    @Test
    void theRunningApplicationUsesTheAtomicStrategyByDefault() {
        assertInstanceOf(AtomicCheckoutStrategy.class, strategy);
    }
}
`````

## `src/test/java/com/senior/phonerush/UnsafeCheckoutTest.java`

`````java
package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.service.AtomicCheckoutStrategy;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;
import com.senior.phonerush.service.UnsafeCheckoutStrategy;
import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.Concurrent;
import com.senior.phonerush.support.Concurrent.Outcome;
import com.senior.phonerush.support.Waits;

/**
 * Demonstrates the flaw of the read-modify-write baseline. The strategy is built by hand (it is not a bean in the default
 * configuration) on the real repositories with a 150 ms gap. The interleavings are forced with barriers placed in thin
 * subclasses of the repositories, so the outcome does not depend on timing. These tests share the schema
 * {@code phonerush_test} and must not run in parallel.
 */
@Timeout(120)
class UnsafeCheckoutTest extends AbstractPhoneRushTest {

    private static final Duration TTL = Duration.ofSeconds(120);
    private static final long GAP_MS = 150;

    @Autowired
    private PlatformTransactionManager txManager;

    /** After its (real) read, every caller waits until all callers have read, so every one of them sees the same value. */
    private static final class AllHaveReadInventory extends InventoryRepository {

        private final CyclicBarrier allRead;

        AllHaveReadInventory(JdbcClient jdbc, CyclicBarrier allRead) {
            super(jdbc);
            this.allRead = allRead;
        }

        @Override
        public Optional<Integer> readAvailable(String sku) {
            Optional<Integer> value = super.readAvailable(sku);
            try {
                allRead.await(15, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted at the read barrier", e);
            } catch (BrokenBarrierException | TimeoutException e) {
                throw new IllegalStateException("read barrier broken: " + e, e);
            }
            return value;
        }
    }

    /** Can wait for a latch before reading and can open a latch after writing. */
    private static final class GatedInventory extends InventoryRepository {

        private final CountDownLatch awaitBeforeRead;
        private final CountDownLatch signalAfterWrite;

        GatedInventory(JdbcClient jdbc, CountDownLatch awaitBeforeRead, CountDownLatch signalAfterWrite) {
            super(jdbc);
            this.awaitBeforeRead = awaitBeforeRead;
            this.signalAfterWrite = signalAfterWrite;
        }

        @Override
        public Optional<Integer> readAvailable(String sku) {
            if (awaitBeforeRead != null) {
                Waits.await(awaitBeforeRead);
            }
            return super.readAvailable(sku);
        }

        @Override
        public void writeAvailable(String sku, int value) {
            super.writeAvailable(sku, value);
            if (signalAfterWrite != null) {
                signalAfterWrite.countDown();
            }
        }
    }

    /** Can open a latch after the key lookup, wait for a latch before the insert and open a latch after the insert. */
    private static final class GatedReservations extends ReservationRepository {

        private final CountDownLatch signalAfterLookup;
        private final CountDownLatch awaitBeforeInsert;
        private final CountDownLatch signalAfterInsert;

        GatedReservations(JdbcClient jdbc, CountDownLatch signalAfterLookup, CountDownLatch awaitBeforeInsert,
                CountDownLatch signalAfterInsert) {
            super(jdbc);
            this.signalAfterLookup = signalAfterLookup;
            this.awaitBeforeInsert = awaitBeforeInsert;
            this.signalAfterInsert = signalAfterInsert;
        }

        @Override
        public Optional<Reservation> findByKey(String idempotencyKey) {
            Optional<Reservation> found = super.findByKey(idempotencyKey);
            if (signalAfterLookup != null) {
                signalAfterLookup.countDown();
            }
            return found;
        }

        @Override
        public void insert(Reservation reservation) {
            if (awaitBeforeInsert != null) {
                Waits.await(awaitBeforeInsert);
            }
            super.insert(reservation);
            if (signalAfterInsert != null) {
                signalAfterInsert.countDown();
            }
        }
    }

    private record Rush(List<Outcome<ReserveOutcome>> outcomes, StockView view) {
    }

    /** Ten shoppers, stock 3, every thread reads available=3 before any thread writes. */
    private Rush rushUnsafe() {
        fillCarts(10, 1);
        CyclicBarrier allRead = new CyclicBarrier(10);
        UnsafeCheckoutStrategy unsafe = new UnsafeCheckoutStrategy(
                new AllHaveReadInventory(jdbc, allRead), carts, reservationRepo, eventsRepo, clock, TTL, GAP_MS);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            String shopperId = shopper(i);
            tasks.add(() -> unsafe.reserve(new ReserveCommand(shopperId, "unsafe-key-" + shopperId)));
        }
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);
        return new Rush(outcomes, stock());
    }

    @Test
    void theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation() {
        Rush rush = rushUnsafe();
        long reservations = reservationRepo.count();
        assertTrue(reservations > 3, "reservations=" + reservations);
        assertFalse(rush.view().reconciled(), rush.view().toString());
        // Every thread read 3 before any wrote, so with the barrier all ten succeed.
        assertEquals(10L, reservations);
        assertEquals(10, rush.view().reserved());
        assertEquals(3, rush.view().total());
    }

    @Test
    void theCheckConstraintsDidNotStopTheOversell() {
        Rush rush = rushUnsafe();
        // No database error reached any caller: every statement satisfied the CHECK constraints.
        for (Outcome<ReserveOutcome> outcome : rush.outcomes()) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
            assertFalse(outcome.value().replayed());
        }
        StockView view = rush.view();
        assertTrue(view.available() >= 0 && view.available() <= view.total(), "the row constraints still hold: " + view);
        assertFalse(view.reconciled(), "yet INV-STOCK is broken: " + view);
        assertTrue(view.reserved() > view.total(), "more units reserved than exist: " + view);
    }

    @Test
    void theBaselineLosesUpdatesAndTheAuditTrailDisagreesWithTheStockRow() {
        Rush rush = rushUnsafe();
        // Ten absolute writes of 3 - 1 leave 2: nine decrements were lost.
        assertEquals(2, rush.view().available());
        assertEquals(1, rush.view().total() - rush.view().available());
        assertEquals(-10L, eventsRepo.netDelta(SKU));
        assertEquals(10L, countEvents("UNSAFE_RESERVE"));
    }

    @Test
    void withoutConcurrencyTheBaselineLooksCorrectSoTheFlawIsARace() {
        fillCarts(4, 1);
        UnsafeCheckoutStrategy unsafe = new UnsafeCheckoutStrategy(
                inventoryRepo, carts, reservationRepo, eventsRepo, clock, TTL, 0);
        for (int i = 1; i <= 3; i++) {
            assertFalse(unsafe.reserve(new ReserveCommand(shopper(i), "seq-key-" + shopper(i))).replayed());
        }
        ApiException e = assertThrows(ApiException.class,
                () -> unsafe.reserve(new ReserveCommand(shopper(4), "seq-key-" + shopper(4))));
        assertEquals("out_of_stock", e.code());
        StockView view = stock();
        assertEquals(0, view.available());
        assertTrue(view.reconciled(), view.toString());
    }

    @Test
    void aDuplicateKeyDecrementsTheStockTwiceInTheBaselineButOnlyOnceInTheAtomicStrategy() {
        putCart("S001", 1);
        ReserveCommand command = new ReserveCommand("S001", "dup-key-0001");

        // Forced order: B looks the key up (finds nothing) -> A reads, writes and inserts -> B reads AFTER A's write,
        // writes again and only then meets the duplicate key at its INSERT (B's insert waits for A's insert).
        CountDownLatch bLookedUp = new CountDownLatch(1);
        CountDownLatch aWrote = new CountDownLatch(1);
        CountDownLatch aInserted = new CountDownLatch(1);
        UnsafeCheckoutStrategy a = new UnsafeCheckoutStrategy(
                new GatedInventory(jdbc, null, aWrote), carts,
                new GatedReservations(jdbc, null, bLookedUp, aInserted), eventsRepo, clock, TTL, 0);
        UnsafeCheckoutStrategy b = new UnsafeCheckoutStrategy(
                new GatedInventory(jdbc, aWrote, null), carts,
                new GatedReservations(jdbc, bLookedUp, aInserted, null), eventsRepo, clock, TTL, 0);
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> a.reserve(command));
        tasks.add(() -> b.reserve(command));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);

        assertTrue(outcomes.get(0).ok(), String.valueOf(outcomes.get(0).error()));
        assertTrue(outcomes.get(1).ok(), String.valueOf(outcomes.get(1).error()));
        assertFalse(outcomes.get(0).value().replayed());
        assertTrue(outcomes.get(1).value().replayed(), "the second caller is told it is a replay");
        assertEquals(1, reservationRepo.count());
        StockView view = stock();
        assertEquals(1, view.available(), "one reservation but two units are gone: " + view);
        assertEquals(3 - 2, view.available());
        assertEquals(1, view.reserved());
        assertFalse(view.reconciled(), view.toString());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
    }

    @Test
    void theAtomicStrategyLeavesTwoUnitsWhenTheSameKeyArrivesTwiceAtOnce() {
        putCart("S001", 1);
        AtomicCheckoutStrategy atomic = new AtomicCheckoutStrategy(
                inventoryRepo, carts, reservationRepo, eventsRepo, txManager, clock, TTL);
        ReserveCommand command = new ReserveCommand("S001", "dup-key-0001");
        List<Callable<ReserveOutcome>> tasks = new ArrayList<>();
        tasks.add(() -> atomic.reserve(command));
        tasks.add(() -> atomic.reserve(command));
        List<Outcome<ReserveOutcome>> outcomes = Concurrent.runTogether(tasks);

        for (Outcome<ReserveOutcome> outcome : outcomes) {
            assertTrue(outcome.ok(), String.valueOf(outcome.error()));
        }
        assertEquals(1, outcomes.stream().filter(o -> o.value().replayed()).count());
        assertEquals(1, reservationRepo.count());
        StockView view = stock();
        assertEquals(2, view.available());
        assertTrue(view.reconciled(), view.toString());
        assertEquals(-1L, eventsRepo.netDelta(SKU));
    }
}
`````

## `src/test/java/com/senior/phonerush/admission/AdmissionGateTest.java`

`````java
package com.senior.phonerush.admission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.support.Waits;

/**
 * Pure unit tests of one admission lane (no Spring, no database). Threads are coordinated with latches and bounded polls on
 * the gate's own counters, never with fixed sleeps.
 */
@Timeout(60)
class AdmissionGateTest {

    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;

    @BeforeEach
    void startExecutor() {
        executor = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "gate-test");
            thread.setDaemon(true);
            return thread;
        });
    }

    @AfterEach
    void stopExecutor() {
        executor.shutdownNow();
    }

    /** Occupies one permit of the gate until {@link #release()} is called. */
    private final class Holder {

        private final CountDownLatch entered = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);
        private final Future<Integer> future;

        Holder(AdmissionGate gate) {
            future = executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                entered.countDown();
                Waits.await(release);
                return 1;
            }));
            Waits.await(entered);
        }

        void release() {
            release.countDown();
        }

        int finish() throws Exception {
            release();
            return future.get(10, TimeUnit.SECONDS);
        }
    }

    private static AdmissionGate bounded(int maxConcurrent, int maxQueue, long maxWaitMs) {
        return new AdmissionGate("test", AdmissionGate.Mode.BOUNDED, maxConcurrent, maxQueue, maxWaitMs);
    }

    @Test
    void maxConcurrencyIsNeverExceededUnderSixteenThreads() throws Exception {
        AdmissionGate gate = bounded(3, 100, 20_000);
        AtomicInteger current = new AtomicInteger();
        AtomicInteger max = new AtomicInteger();
        CountDownLatch release = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            futures.add(executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                int now = current.incrementAndGet();
                max.accumulateAndGet(now, Math::max);
                Waits.await(release);
                current.decrementAndGet();
                return 1;
            })));
        }
        Waits.until(LIMIT, () -> current.get() == 3 && gate.stats().waiting() == 13,
                () -> "current=" + current.get() + " " + gate.stats());
        assertEquals(3, gate.stats().inflight());
        release.countDown();
        for (Future<Integer> future : futures) {
            assertEquals(1, future.get(10, TimeUnit.SECONDS));
        }
        assertEquals(3, max.get());
        AdmissionGate.Stats stats = gate.stats();
        assertEquals(16L, stats.admitted());
        assertEquals(0L, stats.rejectedQueueFull());
        assertEquals(0L, stats.rejectedWaitTimeout());
        assertEquals(0, stats.inflight());
        assertEquals(0, stats.waiting());
    }

    @Test
    void aFullWaitingRoomGivesAdmissionRejected503WithRetryAfterOne() throws Exception {
        AdmissionGate gate = bounded(1, 1, 20_000);
        Holder holder = new Holder(gate);
        Future<Integer> waiter = executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> 2));
        Waits.until(LIMIT, () -> gate.stats().waiting() == 1, () -> gate.stats().toString());

        ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 3));
        assertEquals(503, e.status());
        assertEquals("admission_rejected", e.code());
        assertEquals(1, e.retryAfterSeconds());
        assertEquals(1L, gate.stats().rejectedQueueFull());
        assertEquals(0L, gate.stats().rejectedWaitTimeout());

        holder.finish();
        assertEquals(2, waiter.get(10, TimeUnit.SECONDS));
    }

    @Test
    void waitingLongerThanTheMaxWaitGivesAdmissionRejected() throws Exception {
        AdmissionGate gate = bounded(1, 5, 50);
        Holder holder = new Holder(gate);
        ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 1));
        assertEquals(503, e.status());
        assertEquals("admission_rejected", e.code());
        assertEquals(1, e.retryAfterSeconds());
        assertEquals(1L, gate.stats().rejectedWaitTimeout());
        assertEquals(0L, gate.stats().rejectedQueueFull());
        holder.finish();
    }

    @Test
    void anAlreadySpentDeadlineGives504DeadlineExceededAndTheWorkNeverRuns() {
        AdmissionGate gate = bounded(2, 2, 100);
        AtomicBoolean ran = new AtomicBoolean();
        for (long remaining : new long[] {0L, -5L}) {
            ApiException e = assertThrows(ApiException.class, () -> gate.execute(remaining, () -> {
                ran.set(true);
                return 1;
            }));
            assertEquals(504, e.status());
            assertEquals("deadline_exceeded", e.code());
        }
        assertFalse(ran.get());
        assertEquals(0L, gate.stats().admitted());
    }

    @Test
    void aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait() throws Exception {
        AdmissionGate gate = bounded(1, 5, 30_000);
        Holder holder = new Holder(gate);
        long start = System.nanoTime();
        ApiException e = assertThrows(ApiException.class, () -> gate.execute(60, () -> 1));
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals("admission_rejected", e.code());
        assertTrue(elapsedMs < 10_000, "waited " + elapsedMs + " ms although the deadline left only 60 ms");
        assertEquals(1L, gate.stats().rejectedWaitTimeout());
        holder.finish();
    }

    @Test
    void thePermitIsReleasedWhenTheWorkThrows() {
        AdmissionGate gate = bounded(1, 0, 0);
        IllegalStateException boom = assertThrows(IllegalStateException.class, () -> gate.execute(Long.MAX_VALUE, () -> {
            throw new IllegalStateException("boom");
        }));
        assertEquals("boom", boom.getMessage());
        assertEquals(7, gate.<Integer>execute(Long.MAX_VALUE, () -> 7));
        AdmissionGate.Stats stats = gate.stats();
        assertEquals(0, stats.inflight());
        assertEquals(2L, stats.admitted());
        assertEquals(0L, stats.rejectedQueueFull());
    }

    @Test
    void unboundedModeAdmitsMoreThanMaxConcurrentAtTheSameTime() throws Exception {
        AdmissionGate gate = new AdmissionGate("test", AdmissionGate.Mode.UNBOUNDED, 2, 0, 0);
        CountDownLatch sixInside = new CountDownLatch(6);
        CountDownLatch release = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            futures.add(executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                sixInside.countDown();
                Waits.await(release);
                return 1;
            })));
        }
        Waits.await(sixInside);
        assertEquals(6, gate.stats().inflight());
        assertEquals("unbounded", gate.stats().mode());
        assertEquals(2, gate.stats().maxConcurrent());
        release.countDown();
        for (Future<Integer> future : futures) {
            assertEquals(1, future.get(10, TimeUnit.SECONDS));
        }
        assertEquals(6L, gate.stats().admitted());
        assertEquals(0L, gate.stats().rejectedQueueFull());
    }

    @Test
    void statsCountersAreConsistentAfterTimeoutsAndAdmissions() throws Exception {
        AdmissionGate gate = bounded(1, 2, 40);
        Holder holder = new Holder(gate);
        for (int i = 0; i < 2; i++) {
            ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 1));
            assertEquals("admission_rejected", e.code());
        }
        holder.finish();
        assertEquals("done", gate.execute(Long.MAX_VALUE, () -> "done"));

        AdmissionGate.Stats stats = gate.stats();
        assertEquals("test", stats.lane());
        assertEquals("bounded", stats.mode());
        assertEquals(1, stats.maxConcurrent());
        assertEquals(2, stats.maxQueue());
        assertEquals(40L, stats.maxWaitMs());
        assertEquals(2L, stats.admitted());
        assertEquals(2L, stats.rejectedWaitTimeout());
        assertEquals(0L, stats.rejectedQueueFull());
        assertEquals(1, stats.peakWaiting());
        assertEquals(0, stats.waiting());
        assertEquals(0, stats.inflight());
    }

    @Test
    void anUncontendedCallReturnsTheWorkResultWithoutQueueing() {
        AdmissionGate gate = bounded(2, 2, 100);
        assertEquals("ok", gate.execute(Long.MAX_VALUE, () -> "ok"));
        assertEquals(0, gate.stats().peakWaiting());
        assertEquals(1L, gate.stats().admitted());
    }

    @Test
    void invalidConstructorArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> bounded(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(1, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(1, 1, -1));
        AdmissionGate smallest = bounded(1, 0, 0);
        assertEquals(1, smallest.stats().maxConcurrent());
    }
}
`````

## `src/test/java/com/senior/phonerush/api/RequestContextTest.java`

`````java
package com.senior.phonerush.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Pure unit tests of the thread-local request context (no Spring). {@code RequestContext.set} and {@code clear} are
 * package-private, which is why this class lives in the same package name as the production class. Every test binds the
 * context on the test thread and clears it afterwards so no test leaks into another.
 */
@Timeout(30)
class RequestContextTest {

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        RequestContext.clear();
        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "context-test");
            thread.setDaemon(true);
            return thread;
        });
    }

    @AfterEach
    void tearDown() {
        RequestContext.clear();
        executor.shutdownNow();
    }

    @Test
    void wrapPropagatesTheRequestIdToAnotherThread() throws Exception {
        RequestContext.set(RequestContext.of("req-wrapped-1", 0));
        AtomicReference<String> seen = new AtomicReference<>();
        Runnable wrapped = RequestContext.wrap(() -> seen.set(RequestContext.currentRequestId()));
        executor.submit(wrapped).get(5, TimeUnit.SECONDS);
        assertEquals("req-wrapped-1", seen.get());
    }

    @Test
    void anUnwrappedTaskOnAnotherThreadSeesNone() throws Exception {
        RequestContext.set(RequestContext.of("req-naive-1", 0));
        AtomicReference<String> seen = new AtomicReference<>();
        executor.submit(() -> seen.set(RequestContext.currentRequestId())).get(5, TimeUnit.SECONDS);
        assertEquals("none", seen.get());
        assertEquals("req-naive-1", RequestContext.currentRequestId());
    }

    @Test
    void wrapSupplierReturnsTheValueComputedUnderTheCapturedContext() throws Exception {
        RequestContext.set(RequestContext.of("req-supplier-1", 0));
        Supplier<String> wrapped = RequestContext.wrapSupplier(RequestContext::currentRequestId);
        String viaExecutor = executor.submit(wrapped::get).get(5, TimeUnit.SECONDS);
        assertEquals("req-supplier-1", viaExecutor);
        String naive = executor.submit(RequestContext::currentRequestId).get(5, TimeUnit.SECONDS);
        assertEquals("none", naive);
    }

    @Test
    void wrapRestoresTheContextThatWasBoundOnTheRunningThread() throws Exception {
        RequestContext.set(RequestContext.of("inner", 0));
        Runnable wrapped = RequestContext.wrap(() -> { });
        AtomicReference<String> insideTask = new AtomicReference<>();
        Runnable probe = RequestContext.wrap(() -> insideTask.set(RequestContext.currentRequestId()));
        RequestContext.set(RequestContext.of("outer", 0));
        AtomicReference<String> before = new AtomicReference<>();
        AtomicReference<String> after = new AtomicReference<>();
        executor.submit(() -> {
            RequestContext.set(RequestContext.of("worker-own", 0));
            before.set(RequestContext.currentRequestId());
            wrapped.run();
            probe.run();
            after.set(RequestContext.currentRequestId());
            RequestContext.clear();
        }).get(5, TimeUnit.SECONDS);
        assertEquals("worker-own", before.get());
        assertEquals("inner", insideTask.get());
        assertEquals("worker-own", after.get());
        assertEquals("outer", RequestContext.currentRequestId());
    }

    @Test
    void aTinyDeadlineEventuallyMakesRequireTimeThrow504() throws Exception {
        RequestContext.set(RequestContext.of("req-deadline-1", 20));
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        ApiException thrown = null;
        while (thrown == null) {
            try {
                RequestContext.requireTime();
            } catch (ApiException e) {
                thrown = e;
            }
            if (thrown == null) {
                if (System.nanoTime() > limit) {
                    fail("requireTime did not throw within the 2 s safety limit");
                }
                Thread.sleep(2);
            }
        }
        assertEquals(504, thrown.status());
        assertEquals("deadline_exceeded", thrown.code());
        assertEquals(0L, RequestContext.remainingMs());
    }

    @Test
    void remainingMsIsBoundedByTheDeadlineAndDecreasesNeverBelowZero() {
        RequestContext.set(RequestContext.of("req-remaining-1", 5000));
        long first = RequestContext.remainingMs();
        assertTrue(first > 0 && first <= 5000, "remaining " + first);
        long second = RequestContext.remainingMs();
        assertTrue(second <= first, "remaining must not grow: " + first + " then " + second);
    }

    @Test
    void aContextWithoutADeadlineHasUnlimitedTime() {
        RequestContext.set(RequestContext.of("req-nodeadline-1", 0));
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
        RequestContext.set(RequestContext.of("req-nodeadline-2", -3));
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
    }

    @Test
    void clearingLeavesNoContextBehind() {
        RequestContext.set(RequestContext.of("req-clear-1", 1000));
        assertNotNull(RequestContext.current());
        assertEquals("req-clear-1", RequestContext.current().requestId());
        RequestContext.clear();
        assertNull(RequestContext.current());
        assertEquals("none", RequestContext.currentRequestId());
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
    }
}
`````

## `src/test/java/com/senior/phonerush/support/AbstractPhoneRushTest.java`

`````java
package com.senior.phonerush.support;

import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.repo.StockEventRepository;
import com.senior.phonerush.service.CheckoutService;
import com.senior.phonerush.service.CheckoutStrategy;
import com.senior.phonerush.service.ConfirmService;
import com.senior.phonerush.service.ExpiryService;
import com.senior.phonerush.service.FixtureService;
import com.senior.phonerush.service.InventoryService;

/**
 * Common base of every Spring test of this project.
 *
 * <p>One real PostgreSQL, one schema ({@code phonerush_test}): all test classes share the same tables, so they MUST run
 * sequentially (the Surefire default; do not enable JUnit or Surefire parallel execution). Each test starts from a known
 * state: the clock is reset to {@link TestClockConfig#START} and {@code FixtureService.reset(3)} empties carts, reservations
 * and stock events and sets stock to 3.
 *
 * <p>The {@code @SpringBootTest} here (token set to an obviously fake value, expiry worker off, lab off) is the shared
 * default: subclasses that do not declare their own {@code @SpringBootTest} reuse ONE cached application context and
 * therefore ONE connection pool of 10. Classes that need different properties declare their own annotation and are marked
 * {@code @DirtiesContext(AFTER_CLASS)} so their pool is closed afterwards and the database never sees more than two pools at
 * once (PostgreSQL's default is 100 connections).
 *
 * <p>The database is checked before any context starts: an unreachable database or a missing password fails the class with a
 * clear message (never a skip). Spring Boot 4: no TestRestTemplate or MockMvc, tests use {@link HttpSupport}.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=false",
            // A cold start can stall one holder for a while; a generous wait keeps the ten-request HTTP burst from being shed.
            "phonerush.admission.checkout.max-wait-ms=5000"
        })
@Import(TestClockConfig.class)
public abstract class AbstractPhoneRushTest {

    /** An obviously fake token, not a secret. */
    protected static final String TOKEN = "test-token-not-a-secret";
    protected static final String SKU = "PHONE-001";

    @Value("${local.server.port}")
    protected int port;

    @Autowired
    protected MutableClock clock;
    @Autowired
    protected JdbcClient jdbc;
    @Autowired
    protected FixtureService fixture;
    @Autowired
    protected CartRepository carts;
    @Autowired
    protected InventoryRepository inventoryRepo;
    @Autowired
    protected ReservationRepository reservationRepo;
    @Autowired
    protected StockEventRepository eventsRepo;
    @Autowired
    protected InventoryService inventoryService;
    @Autowired
    protected CheckoutService checkoutService;
    @Autowired
    protected CheckoutStrategy strategy;
    @Autowired
    protected ConfirmService confirmService;
    @Autowired
    protected ExpiryService expiry;

    protected HttpSupport http;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        DbTestSupport.springProperties().forEach((key, value) -> registry.add(key, () -> value));
    }

    @BeforeAll
    protected static void requireDatabase() {
        DbTestSupport.requireDatabase();
    }

    @BeforeEach
    protected void resetSharedState() {
        clock.setInstant(TestClockConfig.START);
        fixture.reset(3);
        http = new HttpSupport(port);
    }

    /** {@code S001}, {@code S002}, ... */
    protected static String shopper(int n) {
        return String.format(Locale.ROOT, "S%03d", n);
    }

    /** Puts one cart line (SKU {@link #SKU}) of {@code qty} for the shopper directly through the repository. */
    protected void putCart(String shopperId, int qty) {
        carts.upsert(shopperId, SKU, qty, clock.instant());
    }

    /** Cart lines of the given quantity for {@code S001}..{@code S0nn}. */
    protected void fillCarts(int shoppers, int qty) {
        for (int i = 1; i <= shoppers; i++) {
            putCart(shopper(i), qty);
        }
    }

    /** INV-STOCK view of the fixture SKU. */
    protected StockView stock() {
        return inventoryService.view(SKU);
    }

    protected long countEvents(String reason) {
        return jdbc.sql("SELECT count(*) FROM stock_events WHERE reason = :reason")
                .param("reason", reason)
                .query(Long.class)
                .single();
    }
}
`````

## `src/test/java/com/senior/phonerush/support/Concurrent.java`

`````java
package com.senior.phonerush.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.senior.phonerush.api.ApiException;

/**
 * Runs tasks on separate threads and releases them at the same moment through a latch (a deterministic start barrier, no
 * sleeps). Every task gets its own thread, so none of them waits for a pool slot.
 */
public final class Concurrent {

    private static final long LIMIT_SECONDS = 60;

    /** Result or failure of one task. */
    public record Outcome<T>(T value, Throwable error) {

        public boolean ok() {
            return error == null;
        }

        /** The {@link ApiException} code, or null when the task succeeded or failed differently. */
        public String apiCode() {
            return error instanceof ApiException e ? e.code() : null;
        }

        /** The {@link ApiException} HTTP status, or -1. */
        public int apiStatus() {
            return error instanceof ApiException e ? e.status() : -1;
        }
    }

    private Concurrent() {
    }

    /** Starts all tasks, waits until every thread is ready, releases them together and returns the outcomes in task order. */
    public static <T> List<Outcome<T>> runTogether(List<Callable<T>> tasks) {
        int count = tasks.size();
        ExecutorService pool = Executors.newFixedThreadPool(count, runnable -> {
            Thread thread = new Thread(runnable, "concurrent-task");
            thread.setDaemon(true);
            return thread;
        });
        try {
            CountDownLatch ready = new CountDownLatch(count);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Outcome<T>>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit((Callable<Outcome<T>>) () -> {
                    ready.countDown();
                    go.await();
                    try {
                        return new Outcome<>(task.call(), null);
                    } catch (Throwable t) {
                        return new Outcome<>(null, t);
                    }
                }));
            }
            if (!ready.await(LIMIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("not all " + count + " task threads started within " + LIMIT_SECONDS + " s");
            }
            go.countDown();
            List<Outcome<T>> outcomes = new ArrayList<>();
            for (Future<Outcome<T>> future : futures) {
                outcomes.add(future.get(LIMIT_SECONDS, TimeUnit.SECONDS));
            }
            return outcomes;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for concurrent tasks", e);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            throw new AssertionError("concurrent tasks did not finish: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }
}
`````

## `src/test/java/com/senior/phonerush/support/DbTestSupport.java`

`````java
package com.senior.phonerush.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Where the tests find their REAL PostgreSQL (never H2). Settings come only from the environment:
 * {@code PHONERUSH_TEST_JDBC_URL} (optional, defaults to the Compose database with schema {@code phonerush_test}) and
 * {@code PHONERUSH_DB_PASSWORD} (required, never has a default and is never printed). A missing password or an unreachable
 * database throws an {@link AssertionError} so the tests FAIL loudly instead of being skipped.
 */
public final class DbTestSupport {

    public static final String URL_ENV = "PHONERUSH_TEST_JDBC_URL";
    public static final String PASSWORD_ENV = "PHONERUSH_DB_PASSWORD";
    public static final String DEFAULT_URL =
            "jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test";
    public static final String USERNAME = "phonerush_app";

    private static final String HINT =
            "Run the tests with `bash scripts/test.sh` from the week-02 folder: it starts the Compose PostgreSQL database"
                    + " and passes the URL and the generated application password through the environment.";

    private static boolean verified;

    private DbTestSupport() {
    }

    /** The JDBC URL from the environment, or the documented default. */
    public static String jdbcUrl() {
        String value = System.getenv(URL_ENV);
        String url = value == null || value.isBlank() ? DEFAULT_URL : value.trim();
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new AssertionError(URL_ENV + " must be a jdbc:postgresql: URL (these tests never use H2 or any other"
                    + " in-memory database). " + HINT);
        }
        return url;
    }

    /** The application password from the environment; fails with a clear message when it is absent. */
    public static String password() {
        String value = System.getenv(PASSWORD_ENV);
        if (value == null || value.isBlank()) {
            throw new AssertionError("The environment variable " + PASSWORD_ENV + " is not set, so the tests cannot log in"
                    + " to the test database. " + HINT);
        }
        return value;
    }

    /**
     * Opens one connection (5 second limit) and closes it again. Throws {@link AssertionError} when the password is missing
     * or the database cannot be reached. A success is remembered for the rest of the JVM run.
     */
    public static synchronized void requireDatabase() {
        if (verified) {
            return;
        }
        String url = jdbcUrl();
        Properties properties = new Properties();
        properties.setProperty("user", USERNAME);
        properties.setProperty("password", password());
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("connectTimeout", "5");
        try (Connection connection = DriverManager.getConnection(url, properties)) {
            if (!connection.isValid(5)) {
                throw new AssertionError("The test database at " + describe(url) + " answered but the connection is not"
                        + " valid. " + HINT);
            }
        } catch (SQLException e) {
            throw new AssertionError("The test database at " + describe(url) + " is not reachable or refused the login ("
                    + e.getClass().getSimpleName() + "). The tests need a real PostgreSQL and do NOT skip without one. "
                    + HINT, e);
        }
        verified = true;
    }

    /** The properties for {@code @DynamicPropertySource}: datasource URL, user and password. Verifies the database first. */
    public static Map<String, String> springProperties() {
        requireDatabase();
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("spring.datasource.url", jdbcUrl());
        properties.put("spring.datasource.username", USERNAME);
        properties.put("spring.datasource.password", password());
        return properties;
    }

    /** The URL without its query part, so a message can never carry a password given as a URL parameter. */
    private static String describe(String url) {
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }
}
`````

## `src/test/java/com/senior/phonerush/support/HttpSupport.java`

`````java
package com.senior.phonerush.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, HTTP/1.1, loopback only, every call has a timeout). The
 * checked exceptions of {@link HttpClient} are converted to unchecked ones so helpers can be used inside lambdas.
 */
public final class HttpSupport {

    /** Status, body and headers of one response. */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;
    private final Duration timeout;

    public HttpSupport(int port) {
        this(port, DEFAULT_TIMEOUT);
    }

    public HttpSupport(int port, Duration timeout) {
        this.base = "http://127.0.0.1:" + port;
        this.timeout = timeout;
    }

    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    public Response put(String path, String jsonBody) {
        return send("PUT", path, jsonBody, Map.of());
    }

    public Response post(String path, String jsonBody, Map<String, String> headers) {
        return send("POST", path, jsonBody, headers);
    }

    /** Sends any method; a non-null body is sent as {@code application/json}. */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(timeout);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.header("Content-Type", "application/json");
        }
        headers.forEach(builder::header);
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
`````

## `src/test/java/com/senior/phonerush/support/JsonText.java`

`````java
package com.senior.phonerush.support;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tiny regex readers for the flat JSON the API returns (no JSON library is used in these tests). */
public final class JsonText {

    private JsonText() {
    }

    /** The first {@code "field":<integer>} in the text. */
    public static int intField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The first integer {@code field} after {@code "section":{} and before that object ends (objects must not nest). */
    public static int intFieldInSection(String json, String section, String field) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(section) + "\":\\{[^}]*?\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in section \"" + section + "\" of: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The first {@code "field":"<string>"} in the text. */
    public static String stringField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":\"([^\"]*)\"").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no string field \"" + field + "\" in: " + json);
        }
        return matcher.group(1);
    }
}
`````

## `src/test/java/com/senior/phonerush/support/MutableClock.java`

`````java
package com.senior.phonerush.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A {@link Clock} whose instant only changes when a test says so. Always UTC. Thread-safe: the reservation code reads it
 * from request threads while the test thread advances it.
 */
public final class MutableClock extends Clock {

    private final AtomicReference<Instant> now;

    public MutableClock(Instant initial) {
        this.now = new AtomicReference<>(initial);
    }

    /** Moves the clock to an absolute instant (forwards or backwards). */
    public void setInstant(Instant instant) {
        now.set(instant);
    }

    /** Moves the clock forward by {@code amount}. */
    public void advance(Duration amount) {
        now.updateAndGet(current -> current.plus(amount));
    }

    @Override
    public Instant instant() {
        return now.get();
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    /** Only UTC is meaningful here; any other zone gets a frozen snapshot of the current instant in that zone. */
    @Override
    public Clock withZone(ZoneId zone) {
        if (ZoneOffset.UTC.equals(zone)) {
            return this;
        }
        return Clock.fixed(now.get(), zone);
    }
}
`````

## `src/test/java/com/senior/phonerush/support/TestClockConfig.java`

`````java
package com.senior.phonerush.support;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the production {@code Clock} for the Spring tests. The start instant is fictional (2031-01-01T00:00:00Z). The
 * bean has its own name so it does not override the production {@code clock} bean; {@code @Primary} makes every
 * {@code Clock} injection point receive it.
 */
@TestConfiguration
public class TestClockConfig {

    /** The instant every test starts from (the base class resets the clock to it before each test). */
    public static final Instant START = Instant.parse("2031-01-01T00:00:00Z");

    @Bean
    @Primary
    public MutableClock mutableClock() {
        return new MutableClock(START);
    }
}
`````

## `src/test/java/com/senior/phonerush/support/Waits.java`

`````java
package com.senior.phonerush.support;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded waiting helpers. Nothing here waits forever; every wait fails the test with a message when it runs out. */
public final class Waits {

    private static final long POLL_MS = 20;

    private Waits() {
    }

    /** Polls {@code condition} every 20 ms until it is true, failing with {@code failure} after {@code limit}. */
    public static void until(Duration limit, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limit.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limit.toMillis() + " ms: " + failure.get());
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while polling", e);
            }
        }
    }

    /** Waits on a latch for at most 15 seconds; an unchecked failure when it is not opened in time or on interrupt. */
    public static void await(CountDownLatch latch) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch not released within 15 s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting on a latch", e);
        }
    }
}
`````

