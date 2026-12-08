package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.RawHttp;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * {@code POST /api/v1/admin/reconcile} over real HTTP: token handling (401 without or with a wrong token), the report shape,
 * and the two resolutions of the brief: a lost callback (PENDING) and a provider timeout (UNKNOWN) both end SUCCEEDED because the
 * vendor's own ledger says money moved. The admin token is the per-JVM random one of the test base class.
 */
@Timeout(120)
class AdminApiTest extends AbstractPayPlayTest {

    @Test
    void aMissingOrWrongTokenIs401() {
        Asserts.error(reconcile(null), 401, "unauthorized");
        Asserts.error(reconcile("wrong-token-value"), 401, "unauthorized");
        Asserts.error(reconcile(ADMIN_TOKEN + "x"), 401, "unauthorized");
        Asserts.error(reconcile(ADMIN_TOKEN.substring(1)), 401, "unauthorized");
        // the rejected calls changed nothing and the right token still works
        assertEquals(200, reconcile(ADMIN_TOKEN).status());
    }

    @Test
    void anEmptyQueueGivesAnEmptyReportWithTheContractShape() {
        Response response = reconcile(ADMIN_TOKEN);
        assertEquals(200, response.status(), response.body());
        JsonNode report = Json.tree(response.body());
        assertEquals(List.of("examined", "resolved", "stillUnknown", "items", "ledgerMismatches"), Json.names(report));
        assertEquals(0, Json.num(report, "examined"));
        assertEquals(0, Json.num(report, "resolved"));
        assertEquals(0, Json.num(report, "stillUnknown"));
        assertEquals(0, report.path("items").size());
        assertEquals(0, report.path("ledgerMismatches").size());
        assertFalse(response.bodyContains(ADMIN_TOKEN), "the token must never be echoed");
    }

    @Test
    void aLostCallbackIsResolvedByReconciliation() {
        // Proves: brief S05-07: never001@payplay stays PENDING (the provider never calls back) until reconcile asks the vendor.
        Response pending = pay(newKey(), payBody("O1", 99_900, "UPI", "never001@payplay"));
        assertEquals(202, pending.status(), pending.body());
        String id = paymentId(pending);
        assertEquals("PENDING", statusOf(id));

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "examined"));
        assertEquals(1, Json.num(report, "resolved"));
        assertEquals(0, Json.num(report, "stillUnknown"));
        JsonNode item = report.path("items").get(0);
        assertEquals(List.of("paymentId", "provider", "before", "after", "reason"), Json.names(item));
        assertEquals(id, Json.str(item, "paymentId"));
        assertEquals("upinet", Json.str(item, "provider"));
        assertEquals("PENDING", Json.str(item, "before"));
        assertEquals("SUCCEEDED", Json.str(item, "after"));
        assertEquals("SUCCEEDED", statusOf(id));
        assertEquals(0, report.path("ledgerMismatches").size());

        // a second pass has nothing left to do
        assertEquals(0, Json.num(Json.tree(reconcile(ADMIN_TOKEN).body()), "examined"));
    }

    @Test
    void aProviderTimeoutIsResolvedByReconciliationAndTheLedgersAgree() {
        // Proves: brief S05-05: the late card is UNKNOWN at the gateway but charged at the vendor; reconcile finds out.
        Response unknown = pay(newKey(), cardBody("tok_card_late_001"));
        assertEquals(202, unknown.status(), unknown.body());
        String id = paymentId(unknown);
        assertEquals("UNKNOWN", statusOf(id));
        assertEquals(1, vendor("cardco").path("charges").intValue());

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "resolved"), report.toString());
        assertEquals("SUCCEEDED", statusOf(id));
        assertEquals(0, report.path("ledgerMismatches").size());
        assertEquals(1, vendor("cardco").path("charges").intValue(), "reconciliation must never charge again");
    }

    @Test
    void aTimeoutWithoutAVendorChargeIsResolvedAsFailed() {
        // Proves: brief 3.1 reconciliation: NOT_PROCESSED at the vendor (no record) resolves to FAILED not_found_at_provider.
        Response unknown = pay(newKey(), payBody("O2", 250_000, "CARD", "tok_card_timeout_001"));
        assertEquals(202, unknown.status(), unknown.body());
        String id = paymentId(unknown);
        assertEquals("UNKNOWN", statusOf(id));
        assertEquals(0, vendor("cardco").path("charges").intValue());

        JsonNode report = Json.tree(reconcile(ADMIN_TOKEN).body());
        assertEquals(1, Json.num(report, "resolved"), report.toString());
        JsonNode view = payment(id);
        assertEquals("FAILED", Json.str(view, "status"));
        assertEquals("not_found_at_provider", Json.str(view, "failureCode"));
    }

    @Test
    void theBodyIsIgnoredAndAMissingContentLengthIsTolerated() throws IOException {
        // Proves: the reconcile controller does not parse a body; a body-less POST from a plain client (no Content-Length) works.
        String raw = RawHttp.roundTrip(port(),
                RawHttp.postRequest(port(), "/api/v1/admin/reconcile", null, "", "X-Admin-Token: " + ADMIN_TOKEN), Duration.ofSeconds(5));
        assertEquals(200, RawHttp.status(raw), raw);
        assertTrue(RawHttp.body(raw).contains("\"examined\":0"), raw);
        Response withGarbage = http.post("/api/v1/admin/reconcile", "this is not json", java.util.Map.of("X-Admin-Token", ADMIN_TOKEN));
        assertEquals(200, withGarbage.status(), withGarbage.body());
    }
}
