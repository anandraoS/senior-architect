package com.senior.ordertown.baseline.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of {@link FailureSwitch}: only billing, fulfilment and none are accepted (the baseline has
 * no inventory or ordering listener), the failure is sticky, and only the armed call fails.
 */
class FailureSwitchPlainTest {

    @Test
    void acceptsOnlyThreeValuesIsStickyAndFailsOnlyTheArmedCall() {
        FailureSwitch failures = new FailureSwitch();
        assertEquals("none", failures.current());
        failures.failIfArmed("billing");
        failures.failIfArmed("fulfilment");

        assertTrue(FailureSwitch.isAccepted("billing"));
        assertTrue(FailureSwitch.isAccepted("fulfilment"));
        assertTrue(FailureSwitch.isAccepted("none"));
        assertFalse(FailureSwitch.isAccepted("inventory"));
        assertFalse(FailureSwitch.isAccepted("ordering"));
        assertFalse(FailureSwitch.isAccepted(null));
        assertThrows(IllegalArgumentException.class, () -> failures.arm("inventory"));
        assertEquals("none", failures.current());

        failures.arm("billing");
        for (int i = 0; i < 3; i++) {
            assertThrows(InjectedFailureException.class, () -> failures.failIfArmed("billing"));
        }
        failures.failIfArmed("fulfilment");

        failures.clear();
        assertEquals("none", failures.current());
        failures.failIfArmed("billing");
    }
}
