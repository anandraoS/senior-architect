package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cli commands against a tiny JDK HttpServer on 127.0.0.1 that plays the gateway with scripted answers.
 * GENERATED / NOT EXECUTED.
 */
class CliGatewayTest {

    /** Random per JVM: tests never contain a literal secret. */
    private static final String SECRET;

    static {
        SECRET = "test-" + UUID.randomUUID();
    }

    private static final String HEX64 = "^[0-9a-f]{64}$";

    // ------------------------------------------------------------------------------------------------ duplicates

    @Test
    @Timeout(60)
    void duplicatesSameKeyIsClassifiedAndSendsOneKey() throws Exception {
        Set<String> keys = ConcurrentHashMap.newKeySet();
        try (StubGateway gateway = new StubGateway(seen -> keys.add(seen.idempotencyKey())
                ? new StubGateway.Answer(201, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}")
                : new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--order", "O1",
                    "--count", "20", "--mode", "same-key");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("20", r.get("requests"));
            assertEquals("1", r.get("created_201"));
            assertEquals("19", r.get("replay_200"));
            assertEquals("0", r.get("accepted_202"));
            assertEquals("0", r.get("conflict_409"));
            assertEquals("0", r.get("unprocessable_422"));
            assertEquals("0", r.get("other"));
            assertEquals("1", r.get("distinct_payment_ids"));
            assertNotNull(r.get("elapsed_ms"));
            assertEquals("result=done", r.lastLine());
            assertEquals(20, gateway.seen().size());
            assertEquals(1, keys.size(), "same-key mode must send one Idempotency-Key");
            StubGateway.Seen first = gateway.seen().get(0);
            assertEquals("POST", first.method());
            assertEquals("/api/v1/payments", first.path());
            assertTrue(first.bodyText().contains("\"orderId\":\"O1\""), first.bodyText());
            assertTrue(first.bodyText().contains("\"amount\":99900"), first.bodyText());
            assertTrue(first.bodyText().contains("\"currency\":\"INR\""), first.bodyText());
            assertTrue(first.bodyText().contains("\"instrument\":\"tok_card_ok_001\""), first.bodyText());
        }
    }

    @Test
    @Timeout(60)
    void duplicatesDifferentKeysSendDistinctKeysAndCountConflicts() throws Exception {
        AtomicInteger firstWins = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> firstWins.getAndIncrement() == 0
                ? new StubGateway.Answer(202, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}")
                : new StubGateway.Answer(409, "{\"status\":409,\"error\":\"payment_in_progress\",\"message\":\"x\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--order", "O2",
                    "--count", "10", "--mode", "different-keys", "--concurrency", "4");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("10", r.get("requests"));
            assertEquals("1", r.get("accepted_202"));
            assertEquals("9", r.get("conflict_409"));
            assertEquals("0", r.get("created_201"));
            assertEquals("1", r.get("distinct_payment_ids"));
            Set<String> keys = new HashSet<>();
            for (StubGateway.Seen s : gateway.seen()) {
                keys.add(s.idempotencyKey());
                assertTrue(s.idempotencyKey().matches("^[A-Za-z0-9._-]{8,64}$"), s.idempotencyKey());
                assertTrue(s.bodyText().contains("\"amount\":250000"), "O2 defaults to its fixture total");
            }
            assertEquals(10, keys.size());
        }
    }

    @Test
    @Timeout(60)
    void duplicatesClassifiesEverySpecifiedStatusAndCountsDistinctIdsOnlyFrom2xx() throws Exception {
        int[] statuses = {201, 202, 200, 409, 422, 500};
        AtomicInteger arrival = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> {
            int n = arrival.getAndIncrement();
            int status = statuses[n % statuses.length];
            // 2xx answers carry a unique id each; the error answers carry an id that must NOT be counted
            String id = status < 300 ? "PAY-" + String.format("%06d", n + 1) : "PAY-999999";
            return new StubGateway.Answer(status, "{\"paymentId\":\"" + id + "\"}");
        })) {
            LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", gateway.base(), "--count", "12",
                    "--mode", "different-keys", "--method", "UPI");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("2", r.get("created_201"));
            assertEquals("2", r.get("accepted_202"));
            assertEquals("2", r.get("replay_200"));
            assertEquals("2", r.get("conflict_409"));
            assertEquals("2", r.get("unprocessable_422"));
            assertEquals("2", r.get("other"));
            assertEquals("6", r.get("distinct_payment_ids"));
            assertTrue(gateway.seen().get(0).bodyText().contains("\"instrument\":\"ok001@payplay\""),
                    "the UPI default instrument is used");
        }
    }

    @Test
    @Timeout(60)
    void duplicatesAgainstAClosedPortIsExitThreeWithCleanStdout() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, java.net.InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))) {
            closedPort = socket.getLocalPort();
        }
        LabTestSupport.Result r = LabTestSupport.run("duplicates", "--base", "http://127.0.0.1:" + closedPort,
                "--count", "3", "--mode", "same-key");
        assertEquals(3, r.status(), r.stderr());
        assertEquals("", r.stdout(), "no partial result is printed when no request could be made");
        assertTrue(r.stderr().contains("error:"), r.stderr());
    }

    // ------------------------------------------------------------------------------------------------- timeline

    @Test
    @Timeout(60)
    void timelinePollsUntilTheStatusIsFinal() throws Exception {
        AtomicInteger polls = new AtomicInteger();
        try (StubGateway gateway = new StubGateway(seen -> polls.incrementAndGet() < 3
                ? new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}")
                : new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"SUCCEEDED\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", gateway.base(), "--payment-id",
                    "PAY-000001", "--interval-ms", "10", "--timeout-ms", "5000");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("PENDING", r.get("first_status"));
            assertEquals("SUCCEEDED", r.get("final_status"));
            assertEquals("3", r.get("polls"));
            assertNotNull(r.get("elapsed_ms"));
            assertEquals("result=done", r.lastLine());
            assertEquals("GET", gateway.seen().get(0).method());
            assertEquals("/api/v1/payments/PAY-000001", gateway.seen().get(0).path());
        }
    }

    @Test
    @Timeout(60)
    void timelineStopsAtOnceOnUnknownAndOnAnErrorStatus() throws Exception {
        try (StubGateway unknown = new StubGateway(seen ->
                new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000002\",\"status\":\"UNKNOWN\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", unknown.base(), "--payment-id", "PAY-000002");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("UNKNOWN", r.get("first_status"));
            assertEquals("UNKNOWN", r.get("final_status"));
            assertEquals("1", r.get("polls"));
        }
        try (StubGateway missing = new StubGateway(seen ->
                new StubGateway.Answer(404, "{\"status\":404,\"error\":\"payment_not_found\",\"message\":\"x\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", missing.base(), "--payment-id", "PAY-000009");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("http_404", r.get("first_status"));
            assertEquals("http_404", r.get("final_status"));
            assertEquals("1", r.get("polls"));
        }
    }

    @Test
    @Timeout(60)
    void timelineGivesUpAtTheTimeoutWhileStillPending() throws Exception {
        try (StubGateway gateway = new StubGateway(seen ->
                new StubGateway.Answer(200, "{\"paymentId\":\"PAY-000001\",\"status\":\"PENDING\"}"))) {
            LabTestSupport.Result r = LabTestSupport.run("timeline", "--base", gateway.base(), "--payment-id",
                    "PAY-000001", "--timeout-ms", "800", "--interval-ms", "20");
            assertEquals(0, r.status(), r.stderr());
            assertEquals("PENDING", r.get("final_status"));
            // a cold HttpClient may need a while for its first request, so the limit is generous: the loop only
            // ends when the deadline has passed, hence the elapsed time cannot be much below the limit
            assertTrue(Integer.parseInt(r.get("polls")) >= 2, r.stdout());
            assertTrue(Long.parseLong(r.get("elapsed_ms")) >= 700, r.stdout());
        }
    }

    // ------------------------------------------------------------------------------------------------- webhook

    @Test
    @Timeout(60)
    void webhookIsSignedWithTheFirstLineOfTheSecretFile(@TempDir Path dir) throws Exception {
        Path secretFile = dir.resolve("webhook-secret");
        // first line (trimmed) is the key; a second line must be ignored
        Files.writeString(secretFile, "  " + SECRET + "  \r\nsecond-line-is-ignored\n", StandardCharsets.UTF_8);
        try (StubGateway gateway = new StubGateway(seen -> new StubGateway.Answer(200,
                "{\"result\":\"applied\",\"paymentId\":\"PAY-000001\",\"paymentStatus\":\"SUCCEEDED\",\"reason\":null}"))) {
            LabTestSupport.Result r = LabTestSupport.run("webhook", "--base", gateway.base(), "--provider", "upinet",
                    "--merchant-ref", "PAY-000001", "--event", "payment.succeeded", "--event-id", "evt-cli-1",
                    "--secret-file", secretFile.toString());
            assertEquals(0, r.status(), r.stderr());
            assertEquals("200", r.get("http_status"));
            assertEquals("applied", r.get("result"), "the first result= line is the webhook outcome");
            assertEquals("none", r.get("reason"));
            assertTrue(r.get("body").startsWith("{\"result\":\"applied\""), r.get("body"));
            assertEquals("result=done", r.lastLine());
            assertFalse(r.stdout().contains(SECRET), "the secret must never be printed");
            assertFalse(r.stderr().contains(SECRET));

            StubGateway.Seen seen = gateway.seen().get(0);
            assertEquals("POST", seen.method());
            assertEquals("/webhooks/upinet", seen.path());
            assertEquals("{\"eventId\":\"evt-cli-1\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                    seen.bodyText());
            assertNotNull(seen.signature(), "X-Provider-Signature header must be present");
            assertTrue(seen.signature().matches(HEX64), seen.signature());
            assertEquals(hmacHex(SECRET, seen.body()), seen.signature(), "HMAC-SHA256 over the exact body bytes");
        }
    }

    @Test
    @Timeout(60)
    void webhookBadSignatureSendsADifferentWellFormedSignatureAndReportsTheRejection(@TempDir Path dir) throws Exception {
        Path secretFile = dir.resolve("webhook-secret");
        Files.writeString(secretFile, SECRET + "\n", StandardCharsets.UTF_8);
        try (StubGateway gateway = new StubGateway(seen -> seen.signature() != null
                ? new StubGateway.Answer(401,
                "{\"status\":401,\"error\":\"webhook_signature_invalid\",\"message\":\"webhook signature is missing or does not verify\"}")
                : new StubGateway.Answer(400, "{\"status\":400,\"error\":\"x\",\"message\":\"y\"}"))) {
            String[] common = {"webhook", "--base", gateway.base(), "--merchant-ref", "PAY-000001", "--event",
                    "payment.declined", "--event-id", "evt-cli-2"};
            String[] bad = concat(common, "--bad-signature");
            String[] good = concat(common, "--secret-file", secretFile.toString());

            LabTestSupport.Result rejected = LabTestSupport.run(bad);
            assertEquals(0, rejected.status(), "a 401 from the gateway is a result, not a tool failure: " + rejected.stderr());
            assertEquals("401", rejected.get("http_status"));
            assertEquals("webhook_signature_invalid", rejected.get("result"));
            assertEquals("none", rejected.get("reason"));
            assertFalse(rejected.get("body").contains(" "), "the body value is a single line without spaces");
            assertTrue(rejected.get("body").contains("does_not_verify"), rejected.get("body"));

            LabTestSupport.run(good);
            assertEquals(2, gateway.seen().size());
            String badSignature = gateway.seen().get(0).signature();
            String goodSignature = gateway.seen().get(1).signature();
            assertTrue(badSignature.matches(HEX64), "the wrong signature is still 64 hex characters");
            assertNotEquals(goodSignature, badSignature);
            assertNotEquals(hmacHex(SECRET, gateway.seen().get(0).body()), badSignature);
            assertEquals(hmacHex(SECRET, gateway.seen().get(1).body()), goodSignature);
        }
    }

    @Test
    void webhookUsageErrorsExitTwoAndNeverEchoTheSecret(@TempDir Path dir) throws IOException {
        Path secretFile = dir.resolve("webhook-secret");
        Files.writeString(secretFile, SECRET + "\n", StandardCharsets.UTF_8);
        Path emptyFile = dir.resolve("empty");
        Files.writeString(emptyFile, "\n\n", StandardCharsets.UTF_8);
        String[] base = {"webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001", "--event",
                "payment.succeeded", "--event-id", "evt-cli-3"};

        assertEquals(2, LabTestSupport.run(base).status(), "neither --secret-file nor --bad-signature");
        LabTestSupport.Result both = LabTestSupport.run(concat(base, "--bad-signature", "--secret-file", secretFile.toString()));
        assertEquals(2, both.status(), both.stderr());
        assertFalse(both.stderr().contains(SECRET));
        assertEquals(2, LabTestSupport.run(concat(base, "--secret-file", emptyFile.toString())).status(), "blank first line");
        assertEquals(2, LabTestSupport.run(concat(base, "--secret-file", dir.resolve("missing").toString())).status());
        assertEquals(2, LabTestSupport.run("webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001",
                "--event", "payment.exploded", "--event-id", "evt-cli-3", "--bad-signature").status(), "unknown event");
        assertEquals(2, LabTestSupport.run("webhook", "--base", "http://127.0.0.1:9", "--merchant-ref", "PAY-000001",
                "--event", "payment.failed", "--bad-signature").status(), "--event-id is required");
        // the secret typed as an option value in the unsupported --key=value form must not be echoed
        LabTestSupport.Result typo = LabTestSupport.run("webhook", "--secret=" + SECRET);
        assertEquals(2, typo.status());
        assertFalse(typo.stderr().contains(SECRET), "a rejected option value is never echoed");
        assertEquals("", typo.stdout());
    }

    @Test
    void webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened() {
        LabTestSupport.Result r = LabTestSupport.run("webhook", "--base", "http://example.com:80", "--merchant-ref",
                "PAY-000001", "--event", "payment.succeeded", "--event-id", "evt-cli-4", "--bad-signature");
        assertEquals(2, r.status(), r.stderr());
        assertTrue(r.stderr().contains("127.0.0.1 or localhost"), r.stderr());
        assertEquals("", r.stdout());
    }

    // ---------------------------------------------------------------------------------------------------- helpers

    private static String hmacHex(String secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }

    private static String[] concat(String[] head, String... tail) {
        String[] all = new String[head.length + tail.length];
        System.arraycopy(head, 0, all, 0, head.length);
        System.arraycopy(tail, 0, all, head.length, tail.length);
        return all;
    }
}
