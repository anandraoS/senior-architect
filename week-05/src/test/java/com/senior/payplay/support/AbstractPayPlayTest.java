package com.senior.payplay.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.PayPlayApplication;
import com.senior.payplay.config.LabResetService;
import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.support.HttpSupport.Response;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Common base of every Spring test of PayPlay.
 *
 * <p>The {@code @SpringBootTest} here (refactored engine, lab mode on, loopback, random port, the three default providers) is
 * the shared default: subclasses that do not declare their own annotation reuse ONE cached application context. A class that
 * needs other properties declares its own {@code @SpringBootTest} using the {@code P_*} constants and is marked
 * {@code @DirtiesContext(AFTER_CLASS)}.
 *
 * <p>The webhook secret and the admin token are random per JVM ({@link UUID}, generated in a static initializer, never a
 * literal) and are published through {@code @DynamicPropertySource}, so every context of this JVM, shared or not, uses them.
 *
 * <p>Each test starts from a known state: {@link LabResetService#resetAll()} (payments, idempotency entries, vendor ledgers and
 * modes, metrics, bus counters, listener memory, routing) and the HTTP statistics. Test classes run one after another
 * (Surefire, one forked JVM), because they share one in-memory gateway.
 */
@SpringBootTest(
        classes = PayPlayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPayPlayTest.P_ADDRESS,
            AbstractPayPlayTest.P_LAB_ON
        })
public abstract class AbstractPayPlayTest {

    public static final String P_ADDRESS = "server.address=127.0.0.1";
    public static final String P_LAB_ON = "payplay.lab.enabled=true";
    public static final String P_LAB_OFF = "payplay.lab.enabled=false";
    public static final String P_ENGINE_LEGACY = "payplay.engine=legacy";

    /** Random per JVM, at least 16 characters, never written to a file or a log. */
    public static final String WEBHOOK_SECRET;

    /** Random per JVM, at least 16 characters, never written to a file or a log. */
    public static final String ADMIN_TOKEN;

    static {
        WEBHOOK_SECRET = "ws-" + UUID.randomUUID() + UUID.randomUUID();
        ADMIN_TOKEN = "at-" + UUID.randomUUID() + UUID.randomUUID();
    }

    @Autowired
    protected LabResetService labReset;

    @Autowired
    protected ServiceStats serviceStats;

    @Autowired
    private Environment environment;

    protected HttpSupport http;

    @DynamicPropertySource
    static void secrets(DynamicPropertyRegistry registry) {
        registry.add("payplay.webhook-secret", () -> WEBHOOK_SECRET);
        registry.add("payplay.admin-token", () -> ADMIN_TOKEN);
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(port());
        // The previous test's last request may still be inside the stats filter (it counts after the response is written):
        // wait (bounded) until nothing is in flight so that its count cannot land after the reset below.
        Waits.until(2_000, () -> Long.valueOf(0).equals(serviceStats.requests().get("inFlight")),
                () -> "requests still in flight: " + serviceStats.requests());
        labReset.resetAll();
        serviceStats.reset();
    }

    /** The random port of this context. */
    protected int port() {
        Integer port = environment.getProperty("local.server.port", Integer.class);
        if (port == null) {
            throw new IllegalStateException("local.server.port is not set: the web server did not start");
        }
        return port;
    }

    /** {@code http://127.0.0.1:port}. */
    protected String baseUrl() {
        return "http://127.0.0.1:" + port();
    }

    // ------------------------------------------------------------------ payment helpers

    /** A fresh valid idempotency key (38 characters). */
    protected static String newKey() {
        return "k-" + UUID.randomUUID();
    }

    /** The JSON body of a payment request without a provider hint. */
    protected static String payBody(String orderId, long amount, String method, String instrument) {
        return "{\"orderId\":\"" + orderId + "\",\"amount\":" + amount + ",\"currency\":\"INR\",\"method\":\"" + method
                + "\",\"instrument\":\"" + instrument + "\"}";
    }

    /** The JSON body of a payment request with a provider hint. */
    protected static String payBody(String orderId, long amount, String method, String instrument, String provider) {
        return "{\"orderId\":\"" + orderId + "\",\"amount\":" + amount + ",\"currency\":\"INR\",\"method\":\"" + method
                + "\",\"instrument\":\"" + instrument + "\",\"provider\":\"" + provider + "\"}";
    }

    /** O1 (INR 999.00) paid by card with the given instrument. */
    protected static String cardBody(String instrument) {
        return payBody("O1", 99_900, "CARD", instrument);
    }

    /** POST /api/v1/payments with the key. */
    protected final Response pay(String key, String body) {
        return http.post("/api/v1/payments", body, Map.of("Idempotency-Key", key));
    }

    /** POST /api/v1/payments?query with the key (the query without the question mark). */
    protected final Response pay(String key, String body, String query) {
        return http.post("/api/v1/payments?" + query, body, Map.of("Idempotency-Key", key));
    }

    /** Pays O1 by card with a fresh key and asserts that the payment was created (201 or 202). */
    protected final Response payCard(String instrument) {
        Response response = pay(newKey(), cardBody(instrument));
        assertTrue(response.status() == 201 || response.status() == 202, "create: " + response.status() + " " + response.body());
        return response;
    }

    /** The payment id of a response body. */
    protected static String paymentId(Response response) {
        return Json.str(Json.tree(response.body()), "paymentId");
    }

    /** GET /api/v1/payments/{id}, asserting 200, parsed. */
    protected final JsonNode payment(String paymentId) {
        Response response = http.get("/api/v1/payments/" + paymentId);
        assertEquals(200, response.status(), "GET payment -> " + response.body());
        return Json.tree(response.body());
    }

    /** The current status text of a payment. */
    protected final String statusOf(String paymentId) {
        return Json.str(payment(paymentId), "status");
    }

    /** Polls (bounded) until the payment has the status. */
    protected final void awaitStatus(String paymentId, String status, long limitMs) {
        Waits.until(limitMs, () -> status.equals(statusOf(paymentId)), () -> paymentId + " is " + statusOf(paymentId) + ", wanted " + status);
    }

    /** POST /api/v1/payments/{id}/refunds. */
    protected final Response refund(String paymentId, String key, long amount, String reason) {
        return http.post("/api/v1/payments/" + paymentId + "/refunds",
                "{\"amount\":" + amount + ",\"reason\":\"" + reason + "\"}", Map.of("Idempotency-Key", key));
    }

    // ------------------------------------------------------------------ webhook and admin helpers

    /** The JSON body of a provider callback. */
    protected static String webhookBody(String eventId, String merchantRef, String event) {
        return "{\"eventId\":\"" + eventId + "\",\"merchantRef\":\"" + merchantRef + "\",\"event\":\"" + event + "\"}";
    }

    /** Lower-case hex HMAC-SHA256 of the body, computed here with the JDK (not with the application's signer). */
    protected static String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    /** POST /webhooks/{provider} with a correct signature of the body. */
    protected final Response signedWebhook(String provider, String body) {
        return http.post("/webhooks/" + provider, body, Map.of("X-Provider-Signature", sign(body)));
    }

    /** POST /api/v1/admin/reconcile with the given token (null: no header). */
    protected final Response reconcile(String tokenOrNull) {
        Map<String, String> headers = tokenOrNull == null ? Map.of() : Map.of("X-Admin-Token", tokenOrNull);
        return http.post("/api/v1/admin/reconcile", "", headers);
    }

    // ------------------------------------------------------------------ lab helpers

    /** GET /lab/stats parsed. */
    protected final JsonNode labStats() {
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), "GET /lab/stats -> " + response.body());
        return Json.tree(response.body());
    }

    /** The vendor snapshot of one vendor from GET /lab/vendors. */
    protected final JsonNode vendor(String name) {
        Response response = http.get("/lab/vendors");
        assertEquals(200, response.status(), "GET /lab/vendors -> " + response.body());
        for (JsonNode item : Json.tree(response.body()).path("items")) {
            if (name.equals(Json.str(item, "name"))) {
                return item;
            }
        }
        throw new AssertionError("vendor not listed: " + name);
    }

    /** POST /lab/vendors/{name}/mode?mode=... */
    protected final Response vendorMode(String name, String modeQuery) {
        return http.post("/lab/vendors/" + name + "/mode?" + modeQuery, null, Map.of());
    }
}
