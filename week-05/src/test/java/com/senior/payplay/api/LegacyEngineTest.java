package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;

/**
 * The legacy engine (the coupled if/else baseline) behind the same web layer: a context with {@code payplay.engine=legacy} and
 * lab mode on answers the same JSON shapes as the refactored engine (it implements the same {@code PaymentFacade}), and
 * shows the defects that are the lesson (no idempotency, a timeout treated as FAILED, no webhooks, no events). Own context,
 * closed after the class.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_ON,
            AbstractPayPlayTest.P_ENGINE_LEGACY
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class LegacyEngineTest extends AbstractPayPlayTest {

    private static final List<String> PAYMENT_VIEW_NAMES = List.of("paymentId", "orderId", "amount", "currency", "method",
            "instrumentMask", "provider", "fee", "status", "refundedAmount", "failureCode", "createdAt", "updatedAt");

    @Test
    void theLabReportsTheLegacyEngine() {
        assertEquals("legacy", Json.str(Json.tree(http.get("/lab/config").body()), "engine"));
        assertEquals("legacy", Json.str(labStats(), "engine"));
    }

    @Test
    void theHappyPathTableGivesTheSameShapesAndStatusClasses() {
        // Proves: brief 3.4/S05-06: same JSON shapes and the same status classes for ok, decline and invalid instrument.
        Response card = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, card.status(), card.body());
        JsonNode cardJson = Json.tree(card.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(cardJson));
        assertEquals("SUCCEEDED", Json.str(cardJson, "status"));
        assertEquals("CARD", Json.str(cardJson, "method"));
        assertEquals(99_900, Json.num(cardJson, "amount"));
        assertEquals("INR", Json.str(cardJson, "currency"));
        assertEquals("/api/v1/payments/" + Json.str(cardJson, "paymentId"), card.header("Location"));
        assertEquals("no-store", card.header("Cache-Control"));

        labReset.resetAll();
        Response declined = pay(newKey(), cardBody("tok_card_decline_001"));
        assertEquals(201, declined.status(), declined.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(Json.tree(declined.body())));
        assertEquals("DECLINED", Json.str(Json.tree(declined.body()), "status"));

        labReset.resetAll();
        Asserts.error(pay(newKey(), cardBody("not-an-instrument")), 400, "invalid_instrument");

        labReset.resetAll();
        Response wallet = pay(newKey(), payBody("O1", 99_900, "WALLET", "wal_ok_001"));
        assertEquals(201, wallet.status(), wallet.body());
        assertEquals(PAYMENT_VIEW_NAMES, Json.names(Json.tree(wallet.body())));
        assertEquals("SUCCEEDED", Json.str(Json.tree(wallet.body()), "status"));
        assertEquals("SUCCEEDED", Json.str(payment(paymentId(wallet)), "status"));
    }

    @Test
    void theBaselineHasNoIdempotencyAndTreatsATimeoutAsAFailure() {
        // Proves: brief 3.4 (the defects are the lesson): the same key charges twice; a timeout is FAILED and a customer retry
        // charges again (two distinct merchant references at the vendor).
        String key = newKey();
        Response first = pay(key, cardBody("tok_card_ok_001"));
        Response second = pay(key, cardBody("tok_card_ok_001"));
        assertEquals(201, first.status(), first.body());
        assertEquals(201, second.status(), second.body());
        assertNull(second.header("Idempotent-Replay"));
        assertNotEquals(paymentId(first), paymentId(second));
        assertEquals(2, vendor("cardco").path("charges").intValue());

        labReset.resetAll();
        Response timedOut = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(201, timedOut.status(), timedOut.body());
        assertEquals("FAILED", Json.str(Json.tree(timedOut.body()), "status"));
        Response retry = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(201, retry.status(), retry.body());
        assertEquals(2, vendor("cardco").path("charges").intValue());
        assertEquals(2, vendor("cardco").path("uniqueMerchantRefs").intValue());
    }

    @Test
    void whatTheBaselineLacksIsAnsweredInTheSameShapes() {
        String id = paymentId(pay(newKey(), cardBody("tok_card_ok_001")));

        // no webhook support
        Asserts.error(signedWebhook("upinet", webhookBody("evt-legacy-001", id, "payment.succeeded")), 404, "not_found");

        // no state machine, so no events: still the same wrapper shape
        Response events = http.get("/api/v1/payments/" + id + "/events");
        assertEquals(200, events.status(), events.body());
        assertEquals(id, Json.str(Json.tree(events.body()), "paymentId"));
        assertEquals(0, Json.tree(events.body()).path("items").size());

        // a fixed list of the three default providers
        JsonNode providers = Json.tree(http.get("/api/v1/providers").body()).path("items");
        assertEquals(3, providers.size());

        // reconciliation is an empty report
        Response report = reconcile(ADMIN_TOKEN);
        assertEquals(200, report.status(), report.body());
        assertEquals(0, Json.num(Json.tree(report.body()), "examined"));
        assertEquals(0, Json.tree(report.body()).path("items").size());
        assertEquals(0, Json.tree(report.body()).path("ledgerMismatches").size());
    }
}
