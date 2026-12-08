package com.senior.fulfilment.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring import) of the pure lab guard decision: flag first, then Host, then the lab header on POST. */
class LabGuardPlainTest {

    private static final int PORT = 20703;

    private static Optional<ApiError> check(boolean enabled, String method, String host, String header) {
        return LabGuard.check(enabled, method, host, header, PORT);
    }

    private static void assertRefused(Optional<ApiError> result, int status, String code) {
        assertTrue(result.isPresent(), "a refusal was expected");
        assertEquals(status, result.get().status());
        assertEquals(code, result.get().code());
    }

    @Test
    void labPathsAreLabAndEverythingBelowIt() {
        assertTrue(LabGuard.isLabPath("/lab"));
        assertTrue(LabGuard.isLabPath("/lab/"));
        assertTrue(LabGuard.isLabPath("/lab/info"));
        assertTrue(LabGuard.isLabPath("/lab/anything/else"));
        assertFalse(LabGuard.isLabPath("/labx"));
        assertFalse(LabGuard.isLabPath("/laboratory/info"));
        assertFalse(LabGuard.isLabPath("/api/v1/lab"));
        assertFalse(LabGuard.isLabPath("/"));
        assertFalse(LabGuard.isLabPath(null));
    }

    @Test
    void flagOffIs404NotFoundForEveryMethodEvenWithAPerfectRequest() {
        for (String method : new String[] {"GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"}) {
            assertRefused(check(false, method, "127.0.0.1:" + PORT, "1"), 404, "not_found");
        }
    }

    @Test
    void flagOffIsCheckedBeforeTheHostAndTheHeader() {
        // a wrong Host and a missing header would be 403 / 400 with the flag on; with the flag off it is 404 first
        assertRefused(check(false, "POST", "evil.example:80", null), 404, "not_found");
        assertRefused(check(false, "POST", null, null), 404, "not_found");
    }

    @Test
    void loopbackAndLocalhostWithTheServicePortPass() {
        assertTrue(check(true, "GET", "127.0.0.1:" + PORT, null).isEmpty());
        assertTrue(check(true, "GET", "localhost:" + PORT, null).isEmpty());
        assertTrue(check(true, "GET", "LOCALHOST:" + PORT, null).isEmpty());
    }

    @Test
    void anyOtherHostIs403ForbiddenHost() {
        for (String host : new String[] {"127.0.0.1", "localhost", "127.0.0.1:" + (PORT + 1), "localhost:1", "evil.example:" + PORT,
                "127.0.0.1.evil.example:" + PORT, "0.0.0.0:" + PORT, "[::1]:" + PORT, "", " 127.0.0.1:" + PORT, null}) {
            assertRefused(check(true, "GET", host, null), 403, "forbidden_host");
        }
    }

    @Test
    void aPostNeedsTheLabHeaderWithValueOne() {
        assertRefused(check(true, "POST", "127.0.0.1:" + PORT, null), 400, "lab_header_required");
        assertRefused(check(true, "POST", "127.0.0.1:" + PORT, ""), 400, "lab_header_required");
        assertRefused(check(true, "POST", "127.0.0.1:" + PORT, "0"), 400, "lab_header_required");
        assertRefused(check(true, "POST", "127.0.0.1:" + PORT, "true"), 400, "lab_header_required");
        assertTrue(check(true, "POST", "127.0.0.1:" + PORT, "1").isEmpty());
        assertTrue(check(true, "POST", "localhost:" + PORT, "1").isEmpty());
    }

    @Test
    void theHostIsCheckedBeforeTheHeader() {
        assertRefused(check(true, "POST", "evil.example:" + PORT, null), 403, "forbidden_host");
        assertRefused(check(true, "POST", null, "1"), 403, "forbidden_host");
    }

    @Test
    void getRequestsNeedNoLabHeader() {
        assertTrue(check(true, "GET", "127.0.0.1:" + PORT, null).isEmpty());
        assertTrue(check(true, "GET", "127.0.0.1:" + PORT, "1").isEmpty());
    }

    @Test
    void theErrorBodyHasExactlyStatusErrorMessageInThatOrder() {
        Optional<ApiError> refusal = check(true, "POST", "127.0.0.1:" + PORT, null);
        String json = refusal.orElseThrow().toJson();
        assertTrue(json.startsWith("{\"status\":400,\"error\":\"lab_header_required\",\"message\":\""), json);
        assertTrue(json.endsWith("\"}"), json);
    }
}
