package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.FakeCourier;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The ETA endpoint against the fake courier: the formula, the timeout budget (X-Deadline-Ms and the default), courier failure
 * and bad answers as 502, a delivered parcel as 409. The first request of each timed test is preceded by a warm-up call so
 * class loading and the first connection do not count against the budget.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveEtaTest extends AbstractReactiveTest {

    private static final String ETA = "/api/v1/parcels/" + PARCEL + "/eta";

    /** One fast ETA call so the connection pool, codecs and JIT are warm; then the counters start from zero again. */
    private void warmUp() {
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, response.status(), "warm-up: " + response.body());
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());
    }

    @Test
    void anImmediateCourierGivesTheFormulaEta() {
        // Proves: 200 EtaView with etaMinutes = 15 + (index * 7) % 165, the parcel's courier, source "courier"; the courier
        // call carries X-Request-Id and the remaining budget as X-Deadline-Ms; the courier counters add up.
        String courierId = http.get("/api/v1/parcels/" + PARCEL + "/tracking").json().get("courierId").asString();
        Response response = http.get(ETA, Map.of("X-Request-Id", "req-eta-0001", "X-Deadline-Ms", "2000"));
        assertEquals(200, response.status(), response.body());
        assertEquals(PARCEL, response.json().get("parcelId").asString());
        assertEquals(courierId, response.json().get("courierId").asString());
        assertEquals(15 + (ParcelId.index(PARCEL) * 7) % 165, response.json().get("etaMinutes").intValue(), response.body());
        assertEquals("courier", response.json().get("source").asString());
        assertEquals("req-eta-0001", COURIER.lastRequestId());
        assertNotNull(COURIER.lastDeadlineHeader());
        long forwarded = Long.parseLong(COURIER.lastDeadlineHeader());
        assertTrue(forwarded >= 1 && forwarded <= 2000, "the courier gets the remaining budget, was " + forwarded);
        assertEquals(1, stat("courier.calls"));
        assertEquals(1, stat("courier.ok"));
        assertEquals(0, stat("courier.timeouts") + stat("courier.unavailable") + stat("courier.cancelled"));
    }

    @Test
    void aSlowCourierWithinTheBudgetStillAnswers200() {
        // Proves: a courier that needs 400 ms is fine for a 2000 ms budget (the timeout is a bound, not a delay).
        warmUp();
        COURIER.setDelayMs(400);
        long start = System.nanoTime();
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(200, response.status(), response.body());
        assertTrue(elapsedMs >= 350, "the courier delay is part of the latency: " + elapsedMs + " ms");
    }

    @Test
    void aShortDeadlineGives504WithinTheBudget() {
        // Proves: a courier needing 1500 ms with X-Deadline-Ms 300 gives 504 deadline_exceeded well before the courier
        // answers (PREDICTED about 300 ms, asserted below 900 ms, check C-20); the call counts as a timeout, not as a
        // cancellation (the cancel that the timeout operator sends upstream is not a client disconnect).
        warmUp();
        COURIER.setDelayMs(1500);
        long start = System.nanoTime();
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "300"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(504, response.status(), response.body());
        assertEquals("deadline_exceeded", response.errorCode(), response.body());
        assertTrue(elapsedMs < 900, "504 must arrive within the budget, took " + elapsedMs + " ms");
        assertEquals(1, stat("courier.timeouts"));
        assertEquals(0, stat("courier.unavailable"));
        assertEquals(0, stat("courier.cancelled"));
    }

    @Test
    void theDefaultBudgetBoundsAThreeSecondCourier() {
        // Proves: without X-Deadline-Ms the default budget of 1000 ms applies: 504 after about 950 ms (budget minus the
        // 50 ms reserve), far below the 3000 ms the courier needs.
        warmUp();
        COURIER.setDelayMs(3000);
        long start = System.nanoTime();
        Response response = http.get(ETA);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(504, response.status(), response.body());
        assertEquals("deadline_exceeded", response.errorCode(), response.body());
        assertTrue(elapsedMs >= 700, "the timeout must not fire early, took " + elapsedMs + " ms");
        assertTrue(elapsedMs < 2500, "the default budget must bound the call, took " + elapsedMs + " ms");
    }

    @Test
    void aFailingCourierGives502WithoutInternals() {
        // Proves: a non-2xx answer of the courier is 502 courier_unavailable and its body is not passed on.
        COURIER.setMode(FakeCourier.Mode.FAIL_500);
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        assertEquals(502, response.status(), response.body());
        assertEquals("courier_unavailable", response.errorCode(), response.body());
        assertFalse(response.bodyContains("fake failure"), response.body());
        assertEquals(1, stat("courier.unavailable"));
        assertEquals(0, stat("courier.timeouts"));
    }

    @Test
    void aCourierAnswerOfTheWrongShapeGives502() {
        // Proves: a 200 answer that lacks etaMinutes is not trusted: 502 courier_unavailable.
        COURIER.setMode(FakeCourier.Mode.BAD_SHAPE);
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        assertEquals(502, response.status(), response.body());
        assertEquals("courier_unavailable", response.errorCode(), response.body());
        assertEquals(1, stat("courier.unavailable"));
    }

    @Test
    void aDeliveredParcelIs409AndNeverCallsTheCourier() {
        // Proves: PP-000075 is DELIVERED: 409 already_delivered from TrackingService.courierFor, no courier call at all.
        Response response = http.get("/api/v1/parcels/PP-000075/eta", Map.of("X-Deadline-Ms", "2000"));
        assertEquals(409, response.status(), response.body());
        assertEquals("already_delivered", response.errorCode(), response.body());
        assertEquals(0, COURIER.requests());
        assertEquals(0, stat("courier.calls"));
    }
}
