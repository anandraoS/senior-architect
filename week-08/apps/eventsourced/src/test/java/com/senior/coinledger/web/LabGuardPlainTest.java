package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of the lab guard decisions: which paths are lab paths, which Host headers pass, and the order
 * flag (404), host (403), header (400). GENERATED / NOT EXECUTED.
 */
class LabGuardPlainTest {

    private static final int PORT = 20801;
    private static final String HOST = "127.0.0.1:" + PORT;

    @Test
    void labPathsAreRecognisedAlsoWhenDisguised() {
        String[] lab = {
            "/lab", "/lab/", "/lab/reset", "/lab/info", "/lab;x=1/reset", "/%6cab/reset", "//lab/info", "/./lab/info",
            "/api/../lab/info", "/LAB/info", "/Lab/events", "/lab%2Freset", "/lab%zz", "/lab/projection/step"
        };
        String[] other = {
            "/", "/api/v1/members", "/api/v1/lab", "/labs", "/laboratory/x", "/actuator/health", "", null
        };
        for (String uri : lab) {
            assertTrue(LabGuard.isLabPath(uri), "should be a lab path: " + uri);
        }
        for (String uri : other) {
            assertFalse(LabGuard.isLabPath(uri), "should not be a lab path: " + uri);
        }
    }

    @Test
    void hostMustBeALoopbackNameWithTheConnectionPort() {
        assertTrue(LabGuard.isAllowedHost("127.0.0.1:20801", PORT));
        assertTrue(LabGuard.isAllowedHost("localhost:20801", PORT));
        assertTrue(LabGuard.isAllowedHost("LocalHost:20801", PORT));
        String[] refused = {
            "127.0.0.1", "localhost", "127.0.0.1:20802", "evil.example:20801", "127.0.0.1:20801.evil.example",
            "localhost.evil.example:20801", "[::1]:20801", "0.0.0.0:20801", "127.0.0.1:20801 ", ""
        };
        for (String host : refused) {
            assertFalse(LabGuard.isAllowedHost(host, PORT), "should refuse " + host);
        }
        assertFalse(LabGuard.isAllowedHost(null, PORT));
    }

    @Test
    void flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader() {
        for (String method : new String[] {"GET", "POST", "PUT", "DELETE", "OPTIONS"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(false, method, "evil.example:1", PORT, null);
            assertTrue(r.isPresent());
            assertEquals(404, r.get().status());
            assertEquals("not_found", r.get().code());
        }
    }

    @Test
    void wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck() {
        for (String host : new String[] {"evil.example:20801", null, "127.0.0.1"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", host, PORT, null);
            assertTrue(r.isPresent());
            assertEquals(403, r.get().status());
            assertEquals("forbidden_host", r.get().code());
        }
        assertEquals(403, LabGuard.check(true, "GET", "evil.example:20801", PORT, "1").get().status());
    }

    @Test
    void postNeedsTheLabHeaderWithTheExactValueOne() {
        for (String value : new String[] {null, "", "0", "true", "1 ", "01"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", HOST, PORT, value);
            assertTrue(r.isPresent(), "should refuse header value " + value);
            assertEquals(400, r.get().status());
            assertEquals("lab_header_required", r.get().code());
        }
        assertTrue(LabGuard.check(true, "POST", HOST, PORT, "1").isEmpty());
        assertTrue(LabGuard.check(true, "POST", "localhost:20801", PORT, "1").isEmpty());
        assertTrue(LabGuard.hasLabHeader("1"));
        assertFalse(LabGuard.hasLabHeader(null));
    }

    @Test
    void getNeedsNoHeaderAndPassesOnAGoodHost() {
        assertTrue(LabGuard.check(true, "GET", HOST, PORT, null).isEmpty());
        assertTrue(LabGuard.check(true, "GET", "localhost:20801", PORT, null).isEmpty());
        assertEquals("X-CoinLedger-Lab", LabGuard.HEADER);
        assertEquals("1", LabGuard.HEADER_VALUE);
    }

    @Test
    void rejectionBodyIsTheContractErrorBody() {
        LabGuard.Rejection r = LabGuard.check(true, "GET", "evil.example:20801", PORT, null).get();
        JsonNode body = ApiJson.parseObject(r.body());
        assertEquals(403, body.get("status").intValue());
        assertEquals("forbidden_host", body.get("error").stringValue());
        assertEquals(ApiJson.standardMessage("forbidden_host"), body.get("message").stringValue());
        assertEquals(3, body.size());
        LabGuard.Rejection missingHeader = LabGuard.check(true, "POST", HOST, PORT, null).get();
        assertTrue(missingHeader.message().contains("X-CoinLedger-Lab"));
    }
}
