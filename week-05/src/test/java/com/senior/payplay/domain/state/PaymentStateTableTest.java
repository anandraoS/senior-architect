package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exhaustive state table test: 8 states x 10 triggers = 80 cells, checked against an EXPLICIT expected
 * matrix typed from the contract (GENERATION_BRIEF section 3.2), never derived from the implementation.
 */
class PaymentStateTableTest {

    /** from -> (trigger -> expected target). A missing trigger means "not accepted". */
    private static final Map<PaymentStatus, Map<PaymentTrigger, PaymentStatus>> EXPECTED = new EnumMap<>(PaymentStatus.class);

    static {
        for (PaymentStatus s : PaymentStatus.values()) {
            EXPECTED.put(s, new EnumMap<>(PaymentTrigger.class));
        }
        // CREATED
        allow(PaymentStatus.CREATED, PaymentTrigger.SENT, PaymentStatus.PENDING);
        allow(PaymentStatus.CREATED, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        // PENDING
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        allow(PaymentStatus.PENDING, PaymentTrigger.PROVIDER_TIMEOUT, PaymentStatus.UNKNOWN);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.PENDING, PaymentTrigger.RECONCILED_FAILURE, PaymentStatus.FAILED);
        // UNKNOWN (no second timeout)
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.PROVIDER_FAILURE, PaymentStatus.FAILED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_SUCCESS, PaymentStatus.SUCCEEDED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_DECLINE, PaymentStatus.DECLINED);
        allow(PaymentStatus.UNKNOWN, PaymentTrigger.RECONCILED_FAILURE, PaymentStatus.FAILED);
        // SUCCEEDED
        allow(PaymentStatus.SUCCEEDED, PaymentTrigger.REFUND_PARTIAL, PaymentStatus.PARTIALLY_REFUNDED);
        allow(PaymentStatus.SUCCEEDED, PaymentTrigger.REFUND_FULL, PaymentStatus.REFUNDED);
        // PARTIALLY_REFUNDED
        allow(PaymentStatus.PARTIALLY_REFUNDED, PaymentTrigger.REFUND_PARTIAL, PaymentStatus.PARTIALLY_REFUNDED);
        allow(PaymentStatus.PARTIALLY_REFUNDED, PaymentTrigger.REFUND_FULL, PaymentStatus.REFUNDED);
        // DECLINED, FAILED, REFUNDED: nothing
    }

    private static void allow(PaymentStatus from, PaymentTrigger t, PaymentStatus to) {
        EXPECTED.get(from).put(t, to);
    }

    @Test
    void everyOneOfTheEightyCellsMatchesTheContractTable() {
        int cells = 0;
        for (PaymentStatus from : PaymentStatus.values()) {
            PaymentState state = PaymentStates.of(from);
            for (PaymentTrigger t : PaymentTrigger.values()) {
                cells++;
                PaymentStatus expected = EXPECTED.get(from).get(t);
                String cell = from + " + " + t;
                if (expected == null) {
                    assertFalse(state.accepts(t), cell + " must not be accepted");
                    IllegalTransitionException ex =
                            assertThrows(IllegalTransitionException.class, () -> state.next(t), cell);
                    assertEquals(from, ex.from(), cell);
                    assertEquals(t, ex.trigger(), cell);
                } else {
                    assertTrue(state.accepts(t), cell + " must be accepted");
                    assertEquals(expected, state.next(t).status(), cell);
                }
            }
        }
        assertEquals(80, cells);
    }

    @Test
    void theExpectedMatrixHasExactlyNineteenAcceptedCells() {
        int accepted = 0;
        for (Map<PaymentTrigger, PaymentStatus> row : EXPECTED.values()) {
            accepted += row.size();
        }
        // 2 (CREATED) + 7 (PENDING) + 6 (UNKNOWN) + 2 (SUCCEEDED) + 2 (PARTIALLY_REFUNDED)
        assertEquals(19, accepted);
    }

    @Test
    void terminalStatesRejectEveryTrigger() {
        for (PaymentStatus s : PaymentStatus.values()) {
            if (!s.terminal()) {
                continue;
            }
            PaymentState state = PaymentStates.of(s);
            for (PaymentTrigger t : PaymentTrigger.values()) {
                assertFalse(state.accepts(t), s + " + " + t);
                assertThrows(IllegalTransitionException.class, () -> state.next(t), s + " + " + t);
            }
        }
    }

    @Test
    void exactlyDeclinedFailedAndRefundedAreTerminalAndTheyAcceptNothing() {
        for (PaymentStatus s : PaymentStatus.values()) {
            boolean acceptsNothing = EXPECTED.get(s).isEmpty();
            assertEquals(acceptsNothing, s.terminal(), s.name());
        }
    }

    @Test
    void illegalTransitionCarriesHttp409AndStableCode() {
        IllegalTransitionException ex = assertThrows(IllegalTransitionException.class,
                () -> PaymentStates.of(PaymentStatus.SUCCEEDED).next(PaymentTrigger.PROVIDER_FAILURE));
        assertEquals(409, ex.httpStatus());
        assertEquals("illegal_transition", ex.code());
        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("PROVIDER_FAILURE"));
        assertTrue(ex.getMessage().contains("SUCCEEDED"));
    }

    @Test
    void initialStateIsCreatedAndStatesAreSingletons() {
        assertEquals(PaymentStatus.CREATED, PaymentStates.initial().status());
        assertSame(PaymentStates.initial(), PaymentStates.of(PaymentStatus.CREATED));
        for (PaymentStatus s : PaymentStatus.values()) {
            assertSame(PaymentStates.of(s), PaymentStates.of(s), s.name());
            assertEquals(s, PaymentStates.of(s).status());
        }
    }

    @Test
    void nextStateIsTheSingletonOfTheTargetStatus() {
        PaymentState pending = PaymentStates.initial().next(PaymentTrigger.SENT);
        assertSame(PaymentStates.of(PaymentStatus.PENDING), pending);
        assertSame(PaymentStates.of(PaymentStatus.UNKNOWN), pending.next(PaymentTrigger.PROVIDER_TIMEOUT));
    }

    @Test
    void nullTriggerIsNotAcceptedAndIsAnIllegalTransition() {
        PaymentState created = PaymentStates.initial();
        assertFalse(created.accepts(null));
        assertThrows(IllegalTransitionException.class, () -> created.next(null));
    }

    @Test
    void unknownIsNotSettledAndTimeoutTwiceIsRejected() {
        assertFalse(PaymentStatus.UNKNOWN.settled());
        PaymentState unknown = PaymentStates.of(PaymentStatus.UNKNOWN);
        assertFalse(unknown.accepts(PaymentTrigger.PROVIDER_TIMEOUT));
        assertFalse(unknown.accepts(PaymentTrigger.SENT));
    }
}
