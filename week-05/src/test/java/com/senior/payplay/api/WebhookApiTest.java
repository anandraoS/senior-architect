package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST /webhooks/{provider}} over real HTTP with bodies signed in the test (HMAC-SHA256 with the per-JVM random
 * secret, computed with the JDK, not with the application's signer): applied, duplicate and ignored results, every rejection
 * and the webhook counters of the lab statistics. The payment under test is a UPI {@code never001@payplay} payment, whose
 * provider records the success but never calls back, so the test is the only sender.
 */
@Timeout(120)
class WebhookApiTest extends AbstractPayPlayTest {

    /** Creates a PENDING UPI payment whose callback is lost and returns its id. */
    private String pendingUpi() {
        Response response = pay(newKey(), payBody("O1", 99_900, "UPI", "never001@payplay"));
        assertEquals(202, response.status(), response.body());
        assertEquals("PENDING", Json.str(Json.tree(response.body()), "status"));
        return paymentId(response);
    }

    @Test
    void aSignedSuccessEventIsAppliedAndARepeatedEventIdIsADuplicate() {
        // Proves: brief 3.1 webhook processing: applied (200), then the same eventId again is duplicate (200, no second change).
        String id = pendingUpi();
        String body = webhookBody("evt-test-0001", id, "payment.succeeded");

        Response applied = signedWebhook("upinet", body);
        assertEquals(200, applied.status(), applied.body());
        JsonNode result = Json.tree(applied.body());
        assertEquals(List.of("result", "paymentId", "paymentStatus", "reason"), Json.names(result));
        assertEquals("applied", Json.str(result, "result"));
        assertEquals(id, Json.str(result, "paymentId"));
        assertEquals("SUCCEEDED", Json.str(result, "paymentStatus"));
        assertEquals("SUCCEEDED", statusOf(id));

        Response duplicate = signedWebhook("upinet", body);
        assertEquals(200, duplicate.status(), duplicate.body());
        assertEquals("duplicate", Json.str(Json.tree(duplicate.body()), "result"));

        // the audit history shows the webhook transition: CREATED->PENDING->SUCCEEDED, exactly once
        assertEquals(2, Json.tree(http.get("/api/v1/payments/" + id + "/events").body()).path("items").size());
    }

    @Test
    void aLateContradictingEventIsIgnoredAndTheStatusStays() {
        // Proves: a provider must get 2xx so it stops retrying; the engine ignores events its state machine does not accept.
        String id = pendingUpi();
        assertEquals("applied", Json.str(Json.tree(signedWebhook("upinet", webhookBody("evt-test-0010", id, "payment.succeeded")).body()), "result"));

        Response late = signedWebhook("upinet", webhookBody("evt-test-0011", id, "payment.failed"));
        assertEquals(200, late.status(), late.body());
        assertEquals("ignored", Json.str(Json.tree(late.body()), "result"));
        assertEquals("illegal_transition", Json.str(Json.tree(late.body()), "reason"));
        assertEquals("SUCCEEDED", statusOf(id));

        Response again = signedWebhook("upinet", webhookBody("evt-test-0012", id, "payment.succeeded"));
        assertEquals("ignored", Json.str(Json.tree(again.body()), "result"));
        assertEquals("already_applied", Json.str(Json.tree(again.body()), "reason"));
    }

    @Test
    void aWebhookForAnotherProviderIsIgnoredAsProviderMismatch() {
        String id = pendingUpi();
        Response response = signedWebhook("cardco", webhookBody("evt-test-0020", id, "payment.succeeded"));
        assertEquals(200, response.status(), response.body());
        assertEquals("ignored", Json.str(Json.tree(response.body()), "result"));
        assertEquals("provider_mismatch", Json.str(Json.tree(response.body()), "reason"));
        assertEquals("PENDING", statusOf(id));
    }

    @Test
    void aMissingOrWrongSignatureIs401AndChangesNothing() {
        String id = pendingUpi();
        String body = webhookBody("evt-test-0030", id, "payment.succeeded");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of()), 401, "webhook_signature_invalid");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", "deadbeef")), 401, "webhook_signature_invalid");
        // a valid signature of a DIFFERENT body must not authorise this one
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", sign(body + " "))), 401,
                "webhook_signature_invalid");
        assertEquals("PENDING", statusOf(id));
        // the event id of a rejected request is not remembered: the correctly signed body is applied afterwards
        assertEquals("applied", Json.str(Json.tree(signedWebhook("upinet", body).body()), "result"));
    }

    @Test
    void anUnknownProviderIs404AndAnInvalidBodyIs400() {
        String id = pendingUpi();
        Asserts.error(signedWebhook("nopay", webhookBody("evt-test-0040", id, "payment.succeeded")), 404, "unknown_provider");
        // zenpay is a known blueprint but not enabled in the default configuration
        Asserts.error(signedWebhook("zenpay", webhookBody("evt-test-0041", id, "payment.succeeded")), 404, "unknown_provider");

        List<String> invalid = List.of(
                "{}",
                "not json",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.refunded\"}",
                "{\"eventId\":\"x\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"nope\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-test-0042\",\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\",\"extra\":\"1\"}",
                "{\"eventId\":42,\"merchantRef\":\"" + id + "\",\"event\":\"payment.succeeded\"}");
        for (String body : invalid) {
            Asserts.error(signedWebhook("upinet", body), 400, "invalid_webhook");
        }
        assertEquals("PENDING", statusOf(id));
    }

    @Test
    void aSignedEventForAnUnknownPaymentIs404() {
        Asserts.error(signedWebhook("upinet", webhookBody("evt-test-0050", "PAY-000999", "payment.succeeded")), 404, "payment_not_found");
    }

    @Test
    void theMediaTypeMustBeJson() {
        String body = webhookBody("evt-test-0060", "PAY-000001", "payment.succeeded");
        Asserts.error(http.post("/webhooks/upinet", body, Map.of("X-Provider-Signature", sign(body), "Content-Type", "text/plain")),
                415, "unsupported_media_type");
    }

    @Test
    void theLabStatisticsCountWebhookOutcomes() {
        // Proves: brief 3.6: webhooks.applied/duplicate/ignored come from the result, rejected from 400/401/404 answers.
        String id = pendingUpi();
        String body = webhookBody("evt-test-0070", id, "payment.succeeded");
        assertEquals(200, signedWebhook("upinet", body).status());                                          // applied
        assertEquals(200, signedWebhook("upinet", body).status());                                          // duplicate
        assertEquals(200, signedWebhook("upinet", webhookBody("evt-test-0071", id, "payment.failed")).status()); // ignored
        assertEquals(401, http.post("/webhooks/upinet", body, Map.of()).status());                          // rejected
        assertEquals(404, signedWebhook("nopay", body).status());                                           // rejected

        JsonNode webhooks = labStats().path("webhooks");
        assertEquals(List.of("applied", "duplicate", "ignored", "rejected"), Json.names(webhooks));
        assertEquals(1, Json.num(webhooks, "applied"));
        assertEquals(1, Json.num(webhooks, "duplicate"));
        assertEquals(1, Json.num(webhooks, "ignored"));
        assertEquals(2, Json.num(webhooks, "rejected"));
        assertTrue(labStats().path("bus").path("byType").has("webhook.applied"), labStats().path("bus").toString());
    }
}
