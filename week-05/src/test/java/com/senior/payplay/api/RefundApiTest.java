package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/** {@code POST /api/v1/payments/{id}/refunds} over real HTTP: partial then full refund, replay, and every rejection. */
@Timeout(120)
class RefundApiTest extends AbstractPayPlayTest {

    private String paidPayment() {
        Response response = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, response.status(), response.body());
        return paymentId(response);
    }

    @Test
    void partialThenFullRefundEndsInRefundedAndReplayChargesNothingTwice() {
        // Proves: brief 3.1 refund flow: 201 RefundView, 200 replay with the header, REFUNDED when the total reaches the amount.
        String id = paidPayment();

        String key = newKey();
        Response first = refund(id, key, 30_000, "damaged item");
        assertEquals(201, first.status(), first.body());
        JsonNode body = Json.tree(first.body());
        assertEquals(List.of("refundId", "paymentId", "amount", "reason", "paymentStatus", "refundedAmount", "createdAt"), Json.names(body));
        assertEquals("RFD-000001", Json.str(body, "refundId"));
        assertEquals(id, Json.str(body, "paymentId"));
        assertEquals("PARTIALLY_REFUNDED", Json.str(body, "paymentStatus"));
        assertEquals(30_000, Json.num(body, "refundedAmount"));

        Response replay = refund(id, key, 30_000, "damaged item");
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"));
        assertEquals("RFD-000001", Json.str(Json.tree(replay.body()), "refundId"));
        assertEquals(1, vendor("cardco").path("refunds").intValue());
        assertEquals(30_000, vendor("cardco").path("refundedTotal").longValue());

        Response rest = refund(id, newKey(), 69_900, "damaged item");
        assertEquals(201, rest.status(), rest.body());
        assertEquals("REFUNDED", Json.str(Json.tree(rest.body()), "paymentStatus"));
        JsonNode view = payment(id);
        assertEquals("REFUNDED", Json.str(view, "status"));
        assertEquals(99_900, Json.num(view, "refundedAmount"));
        assertEquals(99_900, vendor("cardco").path("refundedTotal").longValue());

        Asserts.error(refund(id, newKey(), 100, "one more"), 409, "invalid_refund_state");
    }

    @Test
    void invalidRefundAmountsAndBodiesAreRejected() {
        String id = paidPayment();
        Asserts.error(refund(id, newKey(), 0, "zero"), 400, "invalid_refund_amount");
        Asserts.error(refund(id, newKey(), -5, "negative"), 400, "invalid_refund_amount");
        Asserts.error(refund(id, newKey(), 99_901, "too much"), 422, "refund_exceeds_captured");
        Asserts.error(refund(id, newKey(), 100, ""), 400, "invalid_request");
        Asserts.error(refund(id, newKey(), 100, "x".repeat(101)), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":\"100\",\"reason\":\"text\"}",
                Map.of("Idempotency-Key", newKey())), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":100,\"reason\":\"text\",\"extra\":1}",
                Map.of("Idempotency-Key", newKey())), 400, "invalid_request");
        Asserts.error(http.post("/api/v1/payments/" + id + "/refunds", "{\"amount\":100,\"reason\":\"text\"}", Map.of()),
                400, "invalid_idempotency_key");
        assertEquals(0, vendor("cardco").path("refunds").intValue(), "no rejected refund may reach the vendor");
        assertEquals(0, Json.num(payment(id), "refundedAmount"));
    }

    @Test
    void refundsOfUnknownOrBadPaymentsAndWrongStatesAreRejected() {
        Asserts.error(refund("PAY-000999", newKey(), 100, "unknown"), 404, "payment_not_found");
        Asserts.error(refund("PAY-9", newKey(), 100, "bad id"), 400, "invalid_payment_id");

        // a DECLINED payment cannot be refunded
        String declined = paymentId(pay(newKey(), cardBody("tok_card_decline_001")));
        Asserts.error(refund(declined, newKey(), 100, "declined"), 409, "invalid_refund_state");

        // a PENDING payment (UPI whose confirmation never arrives) cannot be refunded either
        Response pending = pay(newKey(), payBody("O2", 250_000, "UPI", "never001@payplay"));
        assertEquals(202, pending.status(), pending.body());
        Asserts.error(refund(paymentId(pending), newKey(), 100, "pending"), 409, "invalid_refund_state");
    }

    @Test
    void sameRefundKeyWithAnotherAmountIs422() {
        String id = paidPayment();
        String key = newKey();
        assertEquals(201, refund(id, key, 1_000, "first").status());
        Asserts.error(refund(id, key, 2_000, "first"), 422, "idempotency_key_reused");
        assertEquals(1_000, Json.num(payment(id), "refundedAmount"));
    }

    @Test
    void aVendorOutageIs502AndTheSameKeyMayBeRetriedAfterwards() {
        // Proves: brief 3.1: any non-approved, non-declined provider outcome is 502 provider_unavailable, nothing is recorded,
        // and the claim is abandoned so the client may retry with the same key.
        String id = paidPayment();
        assertEquals(200, vendorMode("cardco", "mode=DOWN").status());
        String key = newKey();
        Asserts.error(refund(id, key, 5_000, "retry me"), 502, "provider_unavailable");
        assertEquals(0, Json.num(payment(id), "refundedAmount"));
        assertNull(Json.str(payment(id), "failureCode"));

        assertEquals(200, vendorMode("cardco", "mode=UP").status());
        Response retry = refund(id, key, 5_000, "retry me");
        assertEquals(201, retry.status(), retry.body());
        assertEquals(5_000, Json.num(payment(id), "refundedAmount"));
    }
}
