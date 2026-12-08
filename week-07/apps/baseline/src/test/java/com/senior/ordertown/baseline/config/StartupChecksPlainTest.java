package com.senior.ordertown.baseline.config;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring context) of the startup rule {@link StartupChecks#check}. */
class StartupChecksPlainTest {

    @Test
    void theLoopbackAddressIsAccepted() {
        StartupChecks.check("127.0.0.1");
    }

    @Test
    void everyOtherAddressIsRefusedWithAMessageThatNamesThePropertyAndNoValue() {
        for (String bad : new String[] {null, "", "0.0.0.0", "localhost", "192.168.1.5", "::1"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> StartupChecks.check(bad),
                    String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
            if (bad != null && !bad.isEmpty()) {
                assertTrue(!e.getMessage().contains(bad), "the message must not echo the value");
            }
        }
    }
}
