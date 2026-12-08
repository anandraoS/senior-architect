package com.senior.ordertown.platform.bus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Plain test (no Spring context) of the lab {@link FailureSwitch}. GENERATED / NOT EXECUTED.
 */
class FailureSwitchPlainTest {

    @Test
    void startsDisarmed() {
        FailureSwitch failures = new FailureSwitch();
        assertEquals("none", failures.current());
        assertFalse(failures.isArmedFor("billing"));
        failures.failIfArmed("billing"); // does not throw
    }

    @Test
    void armedFailureIsStickyAndOnlyHitsTheNamedSubscriber() {
        FailureSwitch failures = new FailureSwitch();
        failures.arm("billing");
        assertEquals("billing", failures.current());
        assertTrue(failures.isArmedFor("billing"));
        for (int i = 0; i < 3; i++) {
            assertThrows(FailureSwitch.InjectedFailureException.class, () -> failures.failIfArmed("billing"));
        }
        failures.failIfArmed("ordering");
        failures.failIfArmed("fulfilment");
        failures.failIfArmed("inventory");
    }

    @Test
    void unknownListenersAreRefusedAndTheArmedStateIsKept() {
        FailureSwitch failures = new FailureSwitch();
        failures.arm("inventory");
        for (String bad : new String[] {null, "", "BILLING", "catalog", "none ", "all"}) {
            DomainException e = assertThrows(DomainException.class, () -> failures.arm(bad));
            assertEquals(ErrorKind.INVALID, e.kind());
            assertEquals("invalid_request", e.code());
            assertEquals("inventory", failures.current());
        }
    }

    @Test
    void everyValidValueIsAcceptedAndResetDisarms() {
        FailureSwitch failures = new FailureSwitch();
        for (String valid : new String[] {"billing", "fulfilment", "inventory", "ordering", "none"}) {
            assertTrue(FailureSwitch.isValid(valid));
            failures.arm(valid);
            assertEquals(valid, failures.current());
        }
        failures.arm("ordering");
        failures.reset();
        assertEquals("none", failures.current());
        assertFalse(FailureSwitch.isValid(null));
    }
}
