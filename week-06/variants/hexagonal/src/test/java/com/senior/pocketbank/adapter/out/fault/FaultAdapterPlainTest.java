package com.senior.pocketbank.adapter.out.fault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.domain.InjectedFailureException;

import org.junit.jupiter.api.Test;

/** Plain JUnit test of the lab fault adapter (a driven adapter that needs no framework). GENERATED / NOT EXECUTED. */
class FaultAdapterPlainTest {

    @Test
    void aFreshAdapterNeverThrows() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        assertEquals(FailurePoint.NONE, adapter.armed());
        adapter.reach(FailurePoint.AFTER_DEBIT);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        adapter.reach(FailurePoint.NONE);
    }

    @Test
    void onlyTheArmedPointThrows() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_DEBIT);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        InjectedFailureException e = assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
        assertEquals("injected failure at AFTER_DEBIT", e.getMessage());
        adapter.arm(FailurePoint.AFTER_CREDIT);
        adapter.reach(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_CREDIT));
    }

    @Test
    void armingNoneDisarms() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_CREDIT);
        adapter.arm(FailurePoint.NONE);
        adapter.reach(FailurePoint.AFTER_CREDIT);
        assertEquals(FailurePoint.NONE, adapter.armed());
    }

    @Test
    void theArmedPointStaysUntilItIsChanged() {
        LabFaultAdapter adapter = new LabFaultAdapter();
        adapter.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
        assertThrows(InjectedFailureException.class, () -> adapter.reach(FailurePoint.AFTER_DEBIT));
    }
}
