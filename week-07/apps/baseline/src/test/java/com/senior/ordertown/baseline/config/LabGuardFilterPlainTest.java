package com.senior.ordertown.baseline.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.config.LabGuardFilter.Decision;

/** Plain test (no Spring context, no servlet) of the lab guard rule {@link LabGuardFilter#decide}. */
class LabGuardFilterPlainTest {

    private static final int PORT = 20702;

    @Test
    void withTheFlagOffEveryMethodIsNotFoundBeforeAnyOtherCheck() {
        for (String method : new String[] {"GET", "POST", "PUT", "DELETE", "OPTIONS"}) {
            assertEquals(Decision.NOT_FOUND, LabGuardFilter.decide(false, method, "127.0.0.1:" + PORT, PORT, "1"), method);
            // even a bad host and a missing header do not change it: the flag check comes first
            assertEquals(Decision.NOT_FOUND, LabGuardFilter.decide(false, method, "evil.example", PORT, null), method);
        }
    }

    @Test
    void onlyLoopbackHostsWithTheServerPortPass() {
        assertEquals(Decision.PASS, LabGuardFilter.decide(true, "GET", "127.0.0.1:" + PORT, PORT, null));
        assertEquals(Decision.PASS, LabGuardFilter.decide(true, "GET", "localhost:" + PORT, PORT, null));
        assertEquals(Decision.PASS, LabGuardFilter.decide(true, "GET", "LocalHost:" + PORT, PORT, null));
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "GET", "127.0.0.1", PORT, null));
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "GET", "127.0.0.1:20701", PORT, null));
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "GET", "evil.example:" + PORT, PORT, null));
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "GET", "127.0.0.1.evil.example:" + PORT, PORT, null));
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "GET", null, PORT, null));
        // the host is judged before the header
        assertEquals(Decision.FORBIDDEN_HOST, LabGuardFilter.decide(true, "POST", "evil.example", PORT, null));
    }

    @Test
    void everyPostNeedsTheLabHeaderWithTheValueOne() {
        String host = "127.0.0.1:" + PORT;
        assertEquals(Decision.HEADER_REQUIRED, LabGuardFilter.decide(true, "POST", host, PORT, null));
        assertEquals(Decision.HEADER_REQUIRED, LabGuardFilter.decide(true, "POST", host, PORT, "0"));
        assertEquals(Decision.HEADER_REQUIRED, LabGuardFilter.decide(true, "POST", host, PORT, ""));
        assertEquals(Decision.PASS, LabGuardFilter.decide(true, "POST", host, PORT, "1"));
        assertEquals(Decision.PASS, LabGuardFilter.decide(true, "GET", host, PORT, null));
    }

    @Test
    void labPathsAreRecognisedEvenWithPathParameters() {
        assertTrue(LabGuardFilter.isLabPath("/lab"));
        assertTrue(LabGuardFilter.isLabPath("/lab/reset"));
        assertTrue(LabGuardFilter.isLabPath("/lab;x=1/reset"));
        assertTrue(LabGuardFilter.isLabPath("/lab/events;y=2"));
        assertFalse(LabGuardFilter.isLabPath("/api/v1/orders"));
        assertFalse(LabGuardFilter.isLabPath("/laboratory"));
        assertFalse(LabGuardFilter.isLabPath("/actuator/health"));
        assertFalse(LabGuardFilter.isLabPath(null));
    }
}
