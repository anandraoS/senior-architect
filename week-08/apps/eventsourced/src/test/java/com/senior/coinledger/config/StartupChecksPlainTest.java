package com.senior.coinledger.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of every refusal of {@link StartupChecks#check} and of the loopback JDBC URL rule.
 * GENERATED / NOT EXECUTED. The fake password below is a random per-run marker that never leaves this file.
 */
class StartupChecksPlainTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger";
    private static final String ADDRESS = "127.0.0.1";
    /** A random marker built per run (no credential-like literal in the source); it only has to be non-blank and findable. */
    private static final String FAKE_PASSWORD = "marker-" + UUID.randomUUID();

    /** Runs the checks with the memory defaults, then lets the caller replace one argument. */
    private static String refusal(String storage, String mode, String poll, String batch, String every, String address,
                                  String password, String url) {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check(storage, mode, poll, batch, every, address, password, url));
        return e.getMessage();
    }

    private static void accepted(String storage, String mode, String poll, String batch, String every, String address,
                                 String password, String url) {
        assertDoesNotThrow(() -> StartupChecks.check(storage, mode, poll, batch, every, address, password, url));
    }

    @Test
    void acceptsTheShippedDefaultsAndBothStorageModes() {
        accepted("memory", "auto", "100", "100", "5", ADDRESS, "", URL);
        accepted("memory", "manual", "100", "100", "5", ADDRESS, null, null);
        accepted("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, URL);
        accepted("jdbc", "manual", "10", "1", "0", ADDRESS, FAKE_PASSWORD, "jdbc:postgresql://localhost:5432/db");
        accepted("memory", "auto", "5000", "1000", "1000", ADDRESS, "", URL);
    }

    @Test
    void refusesAnUnknownOrMissingStorage() {
        for (String storage : new String[] {null, "", "MEMORY", "postgres", "jdbc ", "mem"}) {
            assertTrue(refusal(storage, "auto", "100", "100", "5", ADDRESS, "", URL).contains("coinledger.storage"),
                    "storage " + storage);
        }
    }

    @Test
    void refusesAnUnknownOrMissingProjectionMode() {
        for (String mode : new String[] {null, "", "AUTO", "off", "manual "}) {
            assertTrue(refusal("memory", mode, "100", "100", "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.mode"), "mode " + mode);
        }
    }

    @Test
    void refusesPollBatchAndSnapshotValuesOutsideTheirRangesOrNotNumbers() {
        for (String bad : new String[] {null, "", "9", "5001", "abc", "-10", "1.5", " 100", "100 ", "99999999999"}) {
            assertTrue(refusal("memory", "auto", bad, "100", "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.poll-ms"), "poll " + bad);
        }
        for (String bad : new String[] {null, "", "0", "1001", "x", "-1"}) {
            assertTrue(refusal("memory", "auto", "100", bad, "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.batch"), "batch " + bad);
        }
        for (String bad : new String[] {null, "", "1001", "five", "-1"}) {
            assertTrue(refusal("memory", "auto", "100", "100", bad, ADDRESS, "", URL)
                    .contains("coinledger.snapshot.every"), "snapshot " + bad);
        }
    }

    @Test
    void refusesAnyServerAddressButExactlyTheIpv4Loopback() {
        for (String address : new String[] {null, "", "0.0.0.0", "localhost", "127.0.0.2", "::1", "192.168.1.5", "127.0.0.1 "}) {
            assertTrue(refusal("memory", "auto", "100", "100", "5", address, "", URL).contains("server.address"),
                    "address " + address);
        }
    }

    @Test
    void jdbcModeNeedsAPasswordAndTheMessageNamesTheEnvironmentVariable() {
        for (String password : new String[] {null, "", "   "}) {
            String message = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, password, URL);
            assertTrue(message.contains("CL_DB_PASSWORD"), "password " + password);
        }
    }

    @Test
    void jdbcModeRefusesEveryNonLoopbackOrMalformedUrl() {
        String[] bad = {
            null, "", "jdbc:postgresql://example.com:5432/db", "jdbc:postgresql://127.0.0.2:5432/db",
            "jdbc:postgresql://0.0.0.0:5432/db", "jdbc:postgresql://127.0.0.1/db", "jdbc:postgresql://127.0.0.1:0/db",
            "jdbc:postgresql://127.0.0.1:65536/db", "jdbc:postgresql://user@127.0.0.1:5432/db",
            "jdbc:postgresql://user:@127.0.0.1:5432/db", "jdbc:postgresql://127.0.0.1:5432/",
            "jdbc:postgresql://127.0.0.1:5432", "jdbc:postgresql://127.0.0.1:5432/a/b",
            "jdbc:postgresql://127.0.0.1:5432/db?user=x", "jdbc:postgresql://127.0.0.1:5432/db?a=1&PASSWORD=x",
            "jdbc:postgresql://127.0.0.1:5432/db#frag", "jdbc:postgresql://localhost.evil.example:5432/db",
            "jdbc:postgresql://127.0.0.1:5432,evil.example:5432/db", "jdbc:postgresql://[::1]:5432/db",
            "jdbc:mysql://127.0.0.1:5432/db", "postgresql://127.0.0.1:5432/db", "127.0.0.1:5432/db",
            " jdbc:postgresql://127.0.0.1:5432/db", "jdbc:postgresql://127.0.0.1:5432/d b",
            "jdbc:postgresql://127.0.0.1:5432@evil.example/db"
        };
        for (String url : bad) {
            assertFalse(StartupChecks.isLoopbackJdbcUrl(url), "should refuse " + url);
            assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, url)
                    .contains("coinledger.db.url"), "url " + url);
        }
    }

    @Test
    void jdbcModeAcceptsLoopbackUrlsWithHarmlessParameters() {
        String[] good = {
            "jdbc:postgresql://127.0.0.1:20805/coinledger", "jdbc:postgresql://localhost:20805/coinledger",
            "jdbc:postgresql://LOCALHOST:1/db", "jdbc:postgresql://127.0.0.1:65535/db",
            "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger",
            "jdbc:postgresql://127.0.0.1:5432/my_db-1.x?ssl=false&currentSchema=coinledger"
        };
        for (String url : good) {
            assertTrue(StartupChecks.isLoopbackJdbcUrl(url), "should accept " + url);
        }
    }

    @Test
    void theUrlAndPasswordAreNotExaminedInMemoryMode() {
        accepted("memory", "auto", "100", "100", "5", ADDRESS, "", "not a url at all");
        accepted("memory", "auto", "100", "100", "5", ADDRESS, null, null);
    }

    @Test
    void refusalMessagesNameThePropertyAndNeverEchoTheValue() {
        String urlMessage = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD,
                "jdbc:postgresql://secret-host.example:1/db");
        assertFalse(urlMessage.contains("secret-host"));
        assertFalse(urlMessage.contains(FAKE_PASSWORD));
        String storageMessage = refusal("secret-storage", "auto", "100", "100", "5", ADDRESS, "", URL);
        assertFalse(storageMessage.contains("secret-storage"));
        String modeMessage = refusal("memory", "secret-mode", "100", "100", "5", ADDRESS, "", URL);
        assertFalse(modeMessage.contains("secret-mode"));
        String addressMessage = refusal("memory", "auto", "100", "100", "5", "10.9.8.7", "", URL);
        assertFalse(addressMessage.contains("10.9.8.7"));
        String pollMessage = refusal("memory", "auto", "secret-poll", "100", "5", ADDRESS, "", URL);
        assertFalse(pollMessage.contains("secret-poll"));
        String passwordMessage = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, "   ", URL);
        assertFalse(passwordMessage.contains(FAKE_PASSWORD));
    }

    @Test
    void theRulesRunInTheDocumentedOrder() {
        String bad = "bad";
        assertTrue(refusal(bad, bad, bad, bad, bad, bad, null, bad).contains("coinledger.storage"));
        assertTrue(refusal("jdbc", bad, bad, bad, bad, bad, null, bad).contains("coinledger.projection.mode"));
        assertTrue(refusal("jdbc", "auto", bad, bad, bad, bad, null, bad).contains("poll-ms"));
        assertTrue(refusal("jdbc", "auto", "100", bad, bad, bad, null, bad).contains("batch"));
        assertTrue(refusal("jdbc", "auto", "100", "100", bad, bad, null, bad).contains("snapshot.every"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", bad, null, bad).contains("server.address"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, null, bad).contains("CL_DB_PASSWORD"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, bad).contains("coinledger.db.url"));
    }
}
