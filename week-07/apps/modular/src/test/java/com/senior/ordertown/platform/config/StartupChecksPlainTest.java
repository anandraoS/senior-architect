package com.senior.ordertown.platform.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of every refusal of {@link StartupChecks#check}. GENERATED / NOT EXECUTED.
 */
class StartupChecksPlainTest {

    private static final String URL = "http://127.0.0.1:20703";
    private static final String ADDRESS = "127.0.0.1";

    private static String refusal(String mode, String url, Integer connect, Integer read, String address) {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check(mode, url, connect, read, address));
        return e.getMessage();
    }

    @Test
    void acceptsTheShippedDefaultsAndLoopbackRemoteUrls() {
        assertDoesNotThrow(() -> StartupChecks.check("in-process", URL, 500, 2000, ADDRESS));
        String[] good = {"http://127.0.0.1:20703", "http://127.0.0.1:20703/", "http://localhost:20703", "http://LOCALHOST:1",
            "http://127.0.0.1:65535"};
        for (String url : good) {
            assertDoesNotThrow(() -> StartupChecks.check("remote", url, 500, 2000, ADDRESS), url);
        }
    }

    @Test
    void refusesAnUnknownOrMissingMode() {
        for (String mode : new String[] {null, "", "REMOTE", "local", "in_process", "remote "}) {
            assertTrue(refusal(mode, URL, 500, 2000, ADDRESS).contains("ordertown.fulfilment.mode"), "mode " + mode);
        }
    }

    @Test
    void remoteModeNeedsAUrl() {
        for (String url : new String[] {null, "", "   "}) {
            assertTrue(refusal("remote", url, 500, 2000, ADDRESS).contains("ordertown.fulfilment.url"));
        }
    }

    @Test
    void remoteModeRefusesEveryNonLoopbackOrMalformedUrl() {
        String[] bad = {
            "https://127.0.0.1:20703", "ftp://127.0.0.1:20703", "http://example.com:20703", "http://127.0.0.2:20703",
            "http://0.0.0.0:20703", "http://127.0.0.1", "http://localhost", "http://127.0.0.1:0", "http://127.0.0.1:65536",
            "http://user@127.0.0.1:20703", "http://127.0.0.1:20703/api", "http://127.0.0.1:20703//", "http://127.0.0.1:20703?x=1",
            "http://127.0.0.1:20703#f", "http://127.0.0.1:20703@evil.example", "http://localhost.evil.example:20703",
            "http://[::1]:20703", "127.0.0.1:20703", " http://127.0.0.1:20703", "http://127.0.0.1:20703 ", "http:127.0.0.1:20703",
            "http://"
        };
        for (String url : bad) {
            assertTrue(refusal("remote", url, 500, 2000, ADDRESS).contains("ordertown.fulfilment.url"), "url " + url);
        }
    }

    @Test
    void inProcessModeDoesNotExamineTheUrl() {
        assertDoesNotThrow(() -> StartupChecks.check("in-process", "not a url at all", 500, 2000, ADDRESS));
        assertDoesNotThrow(() -> StartupChecks.check("in-process", null, 500, 2000, ADDRESS));
    }

    @Test
    void refusesTimeoutsOutsideOneHundredToTenThousandMillisecondsOrMissing() {
        for (Integer bad : new Integer[] {null, -1, 0, 99, 10001, Integer.MAX_VALUE}) {
            assertTrue(refusal("in-process", URL, bad, 2000, ADDRESS).contains("ordertown.fulfilment.connect-timeout-ms"),
                    "connect " + bad);
            assertTrue(refusal("in-process", URL, 500, bad, ADDRESS).contains("ordertown.fulfilment.read-timeout-ms"),
                    "read " + bad);
        }
        assertDoesNotThrow(() -> StartupChecks.check("in-process", URL, 100, 10000, ADDRESS));
        assertDoesNotThrow(() -> StartupChecks.check("in-process", URL, 10000, 100, ADDRESS));
    }

    @Test
    void refusesAnyServerAddressButExactlyTheIpv4Loopback() {
        for (String address : new String[] {null, "", "0.0.0.0", "localhost", "127.0.0.2", "::1", "192.168.1.5", "127.0.0.1 "}) {
            assertTrue(refusal("in-process", URL, 500, 2000, address).contains("server.address"), "address " + address);
        }
    }

    @Test
    void refusalMessagesNameThePropertyAndNeverEchoTheValue() {
        String urlMessage = refusal("remote", "http://secret-host.example:1", 500, 2000, ADDRESS);
        assertFalse(urlMessage.contains("secret-host"));
        String modeMessage = refusal("secret-mode", URL, 500, 2000, ADDRESS);
        assertFalse(modeMessage.contains("secret-mode"));
        String addressMessage = refusal("in-process", URL, 500, 2000, "10.9.8.7");
        assertFalse(addressMessage.contains("10.9.8.7"));
    }

    @Test
    void theRulesRunInTheDocumentedOrderModeUrlTimeoutsAddress() {
        assertTrue(refusal("bad", "bad", 1, 1, "bad").contains("ordertown.fulfilment.mode"));
        assertTrue(refusal("remote", "bad", 1, 1, "bad").contains("ordertown.fulfilment.url"));
        assertTrue(refusal("in-process", "bad", 1, 1, "bad").contains("connect-timeout-ms"));
        assertTrue(refusal("in-process", "bad", 500, 1, "bad").contains("read-timeout-ms"));
        assertTrue(refusal("in-process", "bad", 500, 500, "bad").contains("server.address"));
    }
}
