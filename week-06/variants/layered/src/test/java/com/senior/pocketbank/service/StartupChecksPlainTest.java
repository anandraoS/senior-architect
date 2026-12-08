package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

/**
 * Plain tests of the startup refusal rules with a hand-written environment (a map behind a lookup function: no Spring
 * context, no framework import in this file). The password used here is a random value made at test time, so no secret
 * literal exists in the source.
 */
class StartupChecksPlainTest {

    private final String password = UUID.randomUUID().toString();

    /** An environment built from key/value pairs; a missing key answers null, like an unset property. */
    private static UnaryOperator<String> env(String... keyValues) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map::get;
    }

    private UnaryOperator<String> valid() {
        return env("pocketbank.persistence", "jdbc", "spring.datasource.password", password,
                "server.address", "127.0.0.1");
    }

    private static IllegalStateException refused(UnaryOperator<String> environment) {
        return assertThrows(IllegalStateException.class, () -> StartupChecks.check(environment));
    }

    @Test
    void jdbcWithAPasswordOnLoopbackIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check(valid()));
    }

    @Test
    void memoryPersistenceIsRefusedWithAClearMessage() {
        IllegalStateException e = refused(env("pocketbank.persistence", "memory", "spring.datasource.password", password,
                "server.address", "127.0.0.1"));
        assertTrue(e.getMessage().contains("pocketbank.persistence=memory"), e.getMessage());
        assertTrue(e.getMessage().contains("jdbc"), e.getMessage());
    }

    @Test
    void anUnknownPersistenceValueIsRefused() {
        IllegalStateException e = refused(env("pocketbank.persistence", "cassandra", "spring.datasource.password", password,
                "server.address", "127.0.0.1"));
        assertTrue(e.getMessage().contains("unknown"), e.getMessage());
    }

    @Test
    void aMissingOrBlankPersistenceIsRefused() {
        refused(env("spring.datasource.password", password, "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "  ", "spring.datasource.password", password, "server.address", "127.0.0.1"));
    }

    @Test
    void persistenceValuesAreMatchedExactly() {
        refused(env("pocketbank.persistence", "JDBC", "spring.datasource.password", password, "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "jdbc ", "spring.datasource.password", password, "server.address", "127.0.0.1"));
    }

    @Test
    void aBlankOrMissingPasswordIsRefusedAndTheMessageNamesTheEnvironmentVariable() {
        IllegalStateException empty = refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", "",
                "server.address", "127.0.0.1"));
        assertTrue(empty.getMessage().contains("PB_DB_PASSWORD"), empty.getMessage());
        refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", "   ", "server.address", "127.0.0.1"));
        refused(env("pocketbank.persistence", "jdbc", "server.address", "127.0.0.1"));
    }

    @Test
    void aRefusalMessageNeverContainsTheConfiguredPassword() {
        IllegalStateException unknown = refused(env("pocketbank.persistence", "cassandra",
                "spring.datasource.password", password, "server.address", "127.0.0.1"));
        IllegalStateException memory = refused(env("pocketbank.persistence", "memory",
                "spring.datasource.password", password, "server.address", "127.0.0.1"));
        IllegalStateException address = refused(env("pocketbank.persistence", "jdbc",
                "spring.datasource.password", password, "server.address", "0.0.0.0"));
        assertFalse(unknown.getMessage().contains(password));
        assertFalse(memory.getMessage().contains(password));
        assertFalse(address.getMessage().contains(password));
    }

    @Test
    void loopbackAddressesAreAccepted() {
        for (String address : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "LOCALHOST", "::1", "[::1]"}) {
            assertDoesNotThrow(() -> StartupChecks.check(env("pocketbank.persistence", "jdbc",
                    "spring.datasource.password", password, "server.address", address)), address);
        }
    }

    @Test
    void nonLoopbackOrMissingAddressesAreRefused() {
        for (String address : new String[] {"0.0.0.0", "192.168.1.5", "10.0.0.1", "example.org", "128.0.0.1", ""}) {
            IllegalStateException e = refused(env("pocketbank.persistence", "jdbc",
                    "spring.datasource.password", password, "server.address", address));
            assertTrue(e.getMessage().contains("loopback"), address + ": " + e.getMessage());
        }
        refused(env("pocketbank.persistence", "jdbc", "spring.datasource.password", password));
    }

    @Test
    void isLoopbackHelper() {
        assertTrue(StartupChecks.isLoopback("127.0.0.1"));
        assertTrue(StartupChecks.isLoopback(" 127.0.0.1 "));
        assertFalse(StartupChecks.isLoopback("1270.0.0.1"));
        assertFalse(StartupChecks.isLoopback(null));
    }
}
