package com.senior.payplay.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.support.AbstractPayPlayTest;
import com.senior.payplay.support.Asserts;
import com.senior.payplay.support.HttpSupport.Response;
import com.senior.payplay.support.Json;
import com.senior.payplay.support.Waits;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The lab endpoints over real HTTP (lab mode on): statistics as JSON and as flat lines, the reset endpoints, the runtime
 * routing switch, vendor steering, the faulty-listener switch and the pattern catalog.
 */
@Timeout(120)
class LabApiTest extends AbstractPayPlayTest {

    private static final List<String> STATUSES = List.of("CREATED", "PENDING", "SUCCEEDED", "DECLINED", "FAILED", "UNKNOWN",
            "PARTIALLY_REFUNDED", "REFUNDED");

    /** The flat statistics as a path-to-value map (insertion order = response order). */
    private Map<String, String> flat() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        Map<String, String> map = new java.util.LinkedHashMap<>();
        for (String line : response.body().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            int eq = line.indexOf('=');
            assertTrue(eq > 0, "a flat line must be path=value: '" + line + "'");
            map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    @Test
    void statsJsonHasTheDocumentedShapeAndReflectsOnePayment() {
        // Proves: brief 3.6: block names and order, all eight statuses present, and numbers that follow one card payment.
        JsonNode empty = labStats();
        assertEquals(List.of("engine", "routing", "providersEnabled", "payments", "idempotency", "bus", "providers", "webhooks",
                "receipts", "requests"), Json.names(empty));
        assertEquals("refactored", Json.str(empty, "engine"));
        assertEquals("BY_METHOD", Json.str(empty, "routing"));
        assertEquals(List.of("total", "byStatus"), Json.names(empty.path("payments")));
        assertEquals(STATUSES.size(), empty.path("payments").path("byStatus").size());
        for (String status : STATUSES) {
            assertEquals(0, Json.num(empty.path("payments").path("byStatus"), status), status);
        }
        assertEquals(List.of("replays", "entries"), Json.names(empty.path("idempotency")));
        assertEquals(List.of("listeners", "listenerFailures", "byType"), Json.names(empty.path("bus")));
        assertEquals(4, Json.num(empty.path("bus"), "listeners"));
        assertEquals(List.of("issued"), Json.names(empty.path("receipts")));
        assertEquals(List.of("total", "inFlight", "maxInFlight", "byStatus"), Json.names(empty.path("requests")));

        assertEquals(201, payCard("tok_card_ok_001").status());
        JsonNode after = labStats();
        assertEquals(1, Json.num(after.path("payments"), "total"));
        assertEquals(1, Json.num(after.path("payments").path("byStatus"), "SUCCEEDED"));
        assertEquals(1, Json.num(after.path("idempotency"), "entries"));
        assertEquals(1, Json.num(after.path("receipts"), "issued"));
        assertEquals(0, Json.num(after.path("bus"), "listenerFailures"));
        assertTrue(after.path("bus").path("byType").has("payment.created"), after.path("bus").toString());
        assertTrue(after.path("bus").path("byType").has("payment.state_changed"), after.path("bus").toString());
        assertTrue(after.path("providers").path("cardco").path("calls").intValue() >= 1, after.path("providers").toString());
    }

    @Test
    void statsFlatIsSortedPathValueLinesAndTheFormatIsValidated() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("text/plain"), response.header("Content-Type"));
        Map<String, String> flat = flat();
        List<String> keys = new ArrayList<>(flat.keySet());
        List<String> sorted = new ArrayList<>(keys);
        sorted.sort(String::compareTo);
        assertEquals(sorted, keys, "flat lines are sorted by path");
        assertEquals("refactored", flat.get("engine"));
        assertEquals("cardco,upinet,walletly", flat.get("providersEnabled"));
        assertEquals("0", flat.get("payments.byStatus.UNKNOWN"));
        assertEquals("0", flat.get("bus.listenerFailures"));
        assertEquals("0", flat.get("webhooks.rejected"));
        assertEquals("0", flat.get("requests.total"));

        assertEquals(200, http.get("/lab/stats?format=json").status());
        Asserts.error(http.get("/lab/stats?format=xml"), 400, "invalid_request");
        Asserts.error(http.get("/lab/stats?format="), 400, "invalid_request");
    }

    @Test
    void requestCountersCountApiTrafficOnlyAndPublishTheTotalLast() {
        // Proves: requests.total counts /api/v1 and /webhooks (not /lab); byStatus agrees; written by another thread: bounded poll.
        assertEquals(200, http.get("/api/v1/providers").status());
        assertEquals(200, http.get("/api/v1/providers").status());
        assertEquals(404, http.get("/api/v1/payments/PAY-000999").status());
        assertEquals(200, http.get("/lab/config").status());
        Waits.until(3_000, () -> "3".equals(flat().get("requests.total")), () -> flat().toString());
        Map<String, String> flat = flat();
        assertEquals("3", flat.get("requests.total"), "the /lab request must not be counted: " + flat);
        assertEquals("2", flat.get("requests.byStatus.200"));
        assertEquals("1", flat.get("requests.byStatus.404"));
        assertEquals("0", flat.get("requests.inFlight"));
        assertTrue(Integer.parseInt(flat.get("requests.maxInFlight")) >= 1, flat.toString());

        Response reset = http.post("/lab/stats/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\"}", reset.body());
        assertEquals("0", flat().get("requests.total"));
    }

    @Test
    void labResetForgetsPaymentsKeysAndVendorState() {
        assertEquals(201, payCard("tok_card_ok_001").status());
        assertEquals(1, vendor("cardco").path("charges").intValue());
        assertEquals(200, vendorMode("cardco", "mode=DOWN").status());
        assertEquals(200, http.post("/lab/config?routing=FAILOVER", null, Map.of()).status());

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\",\"orders\":3}", reset.body());

        Asserts.error(http.get("/api/v1/payments/PAY-000001"), 404, "payment_not_found");
        assertEquals(0, vendor("cardco").path("charges").intValue());
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase());
        assertEquals("BY_METHOD", Json.str(Json.tree(http.get("/lab/config").body()), "routing"));
        assertEquals(0, labStats().path("idempotency").path("entries").intValue());
        // ids restart at 1 and the same order can be paid again
        Response again = payCard("tok_card_ok_001");
        assertEquals("PAY-000001", paymentId(again));
    }

    @Test
    void configShowsTheEffectiveSettingsWithoutSecrets() {
        Response response = http.get("/lab/config");
        assertEquals(200, response.status(), response.body());
        JsonNode config = Json.tree(response.body());
        assertEquals(List.of("engine", "routing", "providersEnabled", "providersAvailable", "providerTimeoutMs",
                "idempotencyWaitMs", "minReconcileAgeMs", "faultyListener"), Json.names(config));
        assertEquals("refactored", Json.str(config, "engine"));
        assertEquals("BY_METHOD", Json.str(config, "routing"));
        assertEquals(3, config.path("providersEnabled").size());
        assertEquals(4, config.path("providersAvailable").size());
        assertEquals(800, Json.num(config, "providerTimeoutMs"));
        assertEquals(3_000, Json.num(config, "idempotencyWaitMs"));
        assertEquals(0, Json.num(config, "minReconcileAgeMs"));
        assertFalse(config.path("faultyListener").booleanValue());
        assertFalse(response.bodyContains(WEBHOOK_SECRET), "no secret in the config");
        assertFalse(response.bodyContains(ADMIN_TOKEN), "no secret in the config");
        assertFalse(http.get("/lab/stats").bodyContains(WEBHOOK_SECRET));
    }

    @Test
    void theRoutingModeSwitchesAtRuntimeAndBadRequestsAreRejected() {
        for (String mode : List.of("FAILOVER", "LOWEST_FEE", "BY_METHOD")) {
            Response response = http.post("/lab/config?routing=" + mode, null, Map.of());
            assertEquals(200, response.status(), response.body());
            assertEquals(mode, Json.str(Json.tree(response.body()), "routing"));
            assertEquals(mode, Json.str(Json.tree(http.get("/lab/config").body()), "routing"));
            assertEquals(mode, Json.str(labStats(), "routing"));
        }
        // with zenpay not enabled every mode still routes a card to cardco
        assertEquals(200, http.post("/lab/config?routing=LOWEST_FEE", null, Map.of()).status());
        assertEquals("cardco", Json.str(Json.tree(payCard("tok_card_ok_001").body()), "provider"));

        Asserts.error(http.post("/lab/config?routing=ROUND_ROBIN", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?routing=failover", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?routing=FAILOVER&timeout=1", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/config?other=1", null, Map.of()), 400, "invalid_request");
        assertEquals("LOWEST_FEE", Json.str(Json.tree(http.get("/lab/config").body()), "routing"), "rejected requests change nothing");
    }

    @Test
    void vendorsListLedgersAndModesCanBeSteered() {
        // Proves: brief 3.6: four snapshots ascending by name; DOWN makes the vendor refuse, so the payment FAILS with no charge.
        Response list = http.get("/lab/vendors");
        assertEquals(200, list.status(), list.body());
        JsonNode items = Json.tree(list.body()).path("items");
        assertEquals(4, items.size());
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"),
                List.of(Json.str(items.get(0), "name"), Json.str(items.get(1), "name"),
                        Json.str(items.get(2), "name"), Json.str(items.get(3), "name")));
        assertEquals(List.of("name", "mode", "delayMs", "charges", "chargedTotal", "uniqueMerchantRefs", "refunds", "refundedTotal"),
                Json.names(items.get(0)));

        Response down = vendorMode("cardco", "mode=DOWN");
        assertEquals(200, down.status(), down.body());
        assertEquals("DOWN", Json.str(Json.tree(down.body()), "mode").toUpperCase());
        Response failed = pay(newKey(), cardBody("tok_card_ok_001"));
        assertEquals(201, failed.status(), failed.body());
        assertEquals("FAILED", Json.str(Json.tree(failed.body()), "status"));
        assertEquals(0, vendor("cardco").path("charges").intValue());

        Response slow = vendorMode("walletly", "mode=SLOW&delayMs=100");
        assertEquals(200, slow.status(), slow.body());
        assertEquals("SLOW", Json.str(Json.tree(slow.body()), "mode").toUpperCase());
        assertEquals(100, Json.num(Json.tree(slow.body()), "delayMs"));

        Response reset = http.post("/lab/vendors/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase());
        assertEquals("UP", Json.str(vendor("walletly"), "mode").toUpperCase());
        // the vendors reset does not forget payments
        assertEquals("FAILED", statusOf("PAY-000001"));
    }

    @Test
    void vendorModeRequestsAreValidated() {
        Asserts.error(vendorMode("cardco", "mode=FAST"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=down"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", ""), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=UP&delayMs=10"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=SLOW&delayMs=5001"), 400, "invalid_request");
        Asserts.error(vendorMode("cardco", "mode=SLOW&delayMs=abc"), 400, "invalid_request");
        Asserts.error(vendorMode("nopay", "mode=DOWN"), 404, "unknown_provider");
        assertEquals("UP", Json.str(vendor("cardco"), "mode").toUpperCase(), "rejected requests change nothing");
    }

    @Test
    void theFaultyListenerIsCountedButNeverBreaksAPayment() {
        // Proves: brief 3.5: a failing listener is isolated; the other listeners still count every event.
        Response on = http.post("/lab/listeners/faulty?enabled=true", null, Map.of());
        assertEquals(200, on.status(), on.body());
        assertEquals("{\"faultyListener\":true}", on.body());
        assertTrue(Json.tree(http.get("/lab/config").body()).path("faultyListener").booleanValue());

        Response paid = payCard("tok_card_ok_001");
        assertEquals(201, paid.status(), paid.body());
        assertEquals("SUCCEEDED", Json.str(Json.tree(paid.body()), "status"));
        JsonNode bus = labStats().path("bus");
        assertTrue(bus.path("listenerFailures").intValue() > 0, bus.toString());
        assertTrue(bus.path("byType").path("payment.created").longValue() >= 1, bus.toString());
        assertEquals(1, Json.num(labStats().path("receipts"), "issued"), "the receipt listener runs before the faulty one");

        Response off = http.post("/lab/listeners/faulty?enabled=false", null, Map.of());
        assertEquals("{\"faultyListener\":false}", off.body());
        Asserts.error(http.post("/lab/listeners/faulty?enabled=maybe", null, Map.of()), 400, "invalid_request");
        Asserts.error(http.post("/lab/listeners/faulty", null, Map.of()), 400, "invalid_request");
    }

    @Test
    void thePatternCatalogListsElevenGroupsAndEveryClassExists() {
        // Proves: brief 3.5 / S05-11: each pattern group with its classes, "exists":true for each (Class.forName), none false.
        Response response = http.get("/lab/patterns");
        assertEquals(200, response.status(), response.body());
        JsonNode patterns = Json.tree(response.body()).path("patterns");
        List<String> names = new ArrayList<>();
        for (JsonNode pattern : patterns) {
            names.add(Json.str(pattern, "pattern"));
            assertTrue(pattern.path("classes").size() > 0, "no classes for " + Json.str(pattern, "pattern"));
            for (JsonNode entry : pattern.path("classes")) {
                assertTrue(Json.str(entry, "class").startsWith("com.senior.payplay."), Json.str(entry, "class"));
                assertTrue(entry.path("exists").booleanValue(), "missing class: " + Json.str(entry, "class"));
            }
        }
        assertEquals(List.of("Strategy", "Factory", "Adapter", "Decorator", "Observer", "Builder", "State", "Template Method",
                "Dependency Inversion", "SOLID", "GRASP"), names);
        assertFalse(response.bodyContains("\"exists\":false"));
    }
}
