package com.senior.pocketbank.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

/**
 * Unit test of the startup checks (ADR-014). No Spring context is started: the checks are built by hand over a plain
 * environment. The class imports Spring, so its name does not end with PlainTest. No secret is needed: the "password" is a
 * throw-away number computed in the test.
 */
class StartupChecksTest {

    private static Environment environment(String address, String password) {
        Map<String, Object> values = new HashMap<>();
        if (address != null) {
            values.put("server.address", address);
        }
        if (password != null) {
            values.put("spring.datasource.password", password);
        }
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", values));
        return environment;
    }

    private static StartupChecks checks(String persistence, String address, String password) {
        return new StartupChecks(new PocketBankProperties(persistence, new PocketBankProperties.Lab(false)),
                environment(address, password));
    }

    @Test
    void memoryOnLoopbackIsAccepted() {
        assertDoesNotThrow(() -> checks("memory", "127.0.0.1", "").validate());
    }

    @Test
    void jdbcWithAPasswordIsAccepted() {
        String throwAway = String.valueOf(System.nanoTime());
        assertDoesNotThrow(() -> checks("jdbc", "127.0.0.1", throwAway).validate());
    }

    @Test
    void jdbcWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue() {
        for (String password : new String[] {null, "", "   "}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> checks("jdbc", "127.0.0.1", password).validate());
            assertTrue(e.getMessage().contains("PB_DB_PASSWORD"), e.getMessage());
        }
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        for (String persistence : new String[] {"postgres", "", "JDBC", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> checks(persistence, "127.0.0.1", "").validate());
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void onlyLoopbackAddressesAreAccepted() {
        for (String ok : new String[] {"127.0.0.1", "127.5.5.5", "localhost", "::1"}) {
            assertTrue(StartupChecks.isLoopback(ok), ok);
        }
        for (String bad : new String[] {"0.0.0.0", "192.168.1.5", "example.org", "", null}) {
            assertFalse(StartupChecks.isLoopback(bad), String.valueOf(bad));
        }
        assertThrows(IllegalStateException.class, () -> checks("memory", "0.0.0.0", "").validate());
        assertThrows(IllegalStateException.class, () -> checks("memory", null, "").validate());
    }
}
