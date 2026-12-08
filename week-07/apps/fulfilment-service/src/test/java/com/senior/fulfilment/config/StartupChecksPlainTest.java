package com.senior.fulfilment.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring context) of the startup rules: only the loopback bind address and the SLOW delay range. */
class StartupChecksPlainTest {

    @Test
    void theShippedDefaultsAreAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check("127.0.0.1", 4000));
    }

    @Test
    void onlyExactlyOneTwentySevenDotZeroDotZeroDotOneIsAcceptedAsServerAddress() {
        for (String bad : new String[] {"0.0.0.0", "localhost", "::1", "127.0.0.2", "192.168.1.5", "example.org", "", "  ", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check(bad, 4000), String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
        }
    }

    @Test
    void slowMsBoundsAreInclusive() {
        assertDoesNotThrow(() -> StartupChecks.check("127.0.0.1", 100));
        assertDoesNotThrow(() -> StartupChecks.check("127.0.0.1", 30_000));
    }

    @Test
    void slowMsOutsideOneHundredToThirtyThousandIsRefusedAndTheMessageNamesTheProperty() {
        for (int bad : new int[] {Integer.MIN_VALUE, -1, 0, 99, 30_001, 60_000, Integer.MAX_VALUE}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("127.0.0.1", bad), String.valueOf(bad));
            assertTrue(e.getMessage().contains("fulfilment.lab.slow-ms"), e.getMessage());
        }
    }

    @Test
    void refusalMessagesNameThePropertyButNeverTheOfferedValue() {
        IllegalStateException address = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("10.9.8.7", 4000));
        assertFalse(address.getMessage().contains("10.9.8.7"), address.getMessage());
        IllegalStateException slow = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check("127.0.0.1", 31_415));
        assertFalse(slow.getMessage().contains("31415"), slow.getMessage());
    }
}
