package com.senior.pocketbank.framework.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.usecase.FailurePoint;

/**
 * Plain test (no Spring context) of the startup rules and of the lab failure switch, which live in the outermost ring but
 * are pure Java: the rules are static methods, the fault point is a small class.
 */
class StartupChecksPlainTest {

    @Test
    void memoryPersistenceNeedsNoPassword() {
        assertDoesNotThrow(() -> StartupChecks.check("memory", "", "127.0.0.1"));
        assertDoesNotThrow(() -> StartupChecks.check("memory", null, "127.0.0.1"));
    }

    @Test
    void jdbcPersistenceWithAPasswordIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check("jdbc", "present", "127.0.0.1"));
    }

    @Test
    void jdbcPersistenceWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue() {
        for (String missing : new String[] {null, "", "   "}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("jdbc", missing, "127.0.0.1"));
            assertTrue(e.getMessage().contains("PB_DB_PASSWORD"), e.getMessage());
        }
    }

    @Test
    void unknownOrMissingPersistenceIsRefused() {
        for (String value : new String[] {"mongo", "JDBC", "", null, "memory,jdbc"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check(value, "present", "127.0.0.1"));
            assertTrue(e.getMessage().contains("pocketbank.persistence"), e.getMessage());
        }
    }

    @Test
    void onlyLoopbackAddressesAreAccepted() {
        for (String ok : new String[] {"127.0.0.1", "127.1.2.3", "localhost", "::1", "[::1]"}) {
            assertDoesNotThrow(() -> StartupChecks.check("memory", "", ok), ok);
        }
        for (String bad : new String[] {"0.0.0.0", "192.168.1.5", "10.0.0.1", "example.org", "", null}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> StartupChecks.check("memory", "", bad), String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
        }
    }

    @Test
    void faultPointIsDisarmedAtFirstAndNeverThrowsForNone() {
        LabFaultPoint faults = new LabFaultPoint();
        assertTrue(faults.current() == FailurePoint.NONE);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_CREDIT));
        assertDoesNotThrow(() -> faults.reach(FailurePoint.NONE));
    }

    @Test
    void armedFaultPointThrowsOnlyAtItsOwnPointAndEveryTime() {
        LabFaultPoint faults = new LabFaultPoint();
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_CREDIT));
        assertThrows(InjectedFailureException.class, () -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertThrows(InjectedFailureException.class, () -> faults.reach(FailurePoint.AFTER_DEBIT));
        faults.arm(FailurePoint.NONE);
        assertDoesNotThrow(() -> faults.reach(FailurePoint.AFTER_DEBIT));
        assertFalse(faults.current() != FailurePoint.NONE);
    }
}
