package com.senior.pocketbank.bootstrap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the startup rules (the static {@code StartupChecks.check}); no Spring context, no environment.
 * The configured-value strings below are inert placeholders (the check only tests whether a value is present). GENERATED /
 * NOT EXECUTED.
 */
class StartupChecksPlainTest {

    @Test
    void memoryWithALoopbackAddressIsAccepted() {
        StartupChecks.check("memory", "127.0.0.1", null);
        StartupChecks.check("memory", "127.0.0.1", "");
    }

    @Test
    void jdbcWithAPasswordIsAccepted() {
        StartupChecks.check("jdbc", "127.0.0.1", "placeholder-value");
    }

    @Test
    void jdbcWithoutAPasswordIsRefusedAndTheMessageNamesTheVariable() {
        IllegalStateException missing = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("jdbc", "127.0.0.1", null));
        assertTrue(missing.getMessage().contains("PB_DB_PASSWORD"), missing.getMessage());
        assertThrows(IllegalStateException.class, () -> StartupChecks.check("jdbc", "127.0.0.1", ""));
        assertThrows(IllegalStateException.class, () -> StartupChecks.check("jdbc", "127.0.0.1", "   "));
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        for (String bad : new String[] {"mongo", "JDBC", "Memory", "", "h2", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check(bad, "127.0.0.1", "placeholder-value"), "value " + bad);
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void aNonLoopbackOrMissingBindAddressIsRefused() {
        for (String bad : new String[] {"0.0.0.0", "192.168.1.10", "10.0.0.1", "example.org", "", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("memory", bad, null), "address " + bad);
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
        }
    }

    @Test
    void allLoopbackSpellingsAreAccepted() {
        for (String good : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "LOCALHOST", "::1", "[::1]", " 127.0.0.1 "}) {
            assertTrue(StartupChecks.isLoopback(good), "address " + good);
        }
        assertFalse(StartupChecks.isLoopback("127.0.0.1.evil.example"));
    }

    @Test
    void theRefusalMessageNeverContainsThePassword() {
        String password = "placeholder-value";
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("mongo", "127.0.0.1", password));
        assertFalse(e.getMessage().contains(password));
        IllegalStateException f = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("jdbc", "0.0.0.0", password));
        assertFalse(f.getMessage().contains(password));
    }
}
