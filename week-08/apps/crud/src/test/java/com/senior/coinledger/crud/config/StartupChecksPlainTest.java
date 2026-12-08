package com.senior.coinledger.crud.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of the startup rule {@link StartupChecks#check}: only the exact IPv4 loopback is accepted and
 * the refusal names the property and never echoes the value. GENERATED / NOT EXECUTED.
 */
class StartupChecksPlainTest {

    @Test
    void theLoopbackAddressIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check("127.0.0.1"));
    }

    @Test
    void everyOtherAddressIsRefusedWithAMessageThatNamesThePropertyAndNoValue() {
        for (String bad : new String[] {null, "", "0.0.0.0", "localhost", "127.0.0.2", "127.0.0.1 ", "192.168.1.5",
            "::1", "10.9.8.7"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> StartupChecks.check(bad),
                    String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
            if (bad != null && !bad.isEmpty()) {
                assertFalse(e.getMessage().contains(bad), "the message must not echo the value");
            }
        }
    }
}
