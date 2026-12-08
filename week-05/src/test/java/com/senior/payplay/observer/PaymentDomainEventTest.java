package com.senior.payplay.observer;

import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The documented detail format {@code FROM->TO via TRIGGER} of payment.state_changed. */
class PaymentDomainEventTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static PaymentDomainEvent stateChanged(String detail) {
        return new PaymentDomainEvent("payment.state_changed", "PAY-000001", "O1", detail, NOW);
    }

    @Test
    void detailBuilderProducesTheExactFormat() {
        assertEquals("PENDING->SUCCEEDED via PROVIDER_SUCCESS",
                PaymentDomainEvent.stateChangeDetail(PaymentStatus.PENDING, PaymentStatus.SUCCEEDED,
                        PaymentTrigger.PROVIDER_SUCCESS));
    }

    @Test
    void builtDetailParsesBackToTheSameValues() {
        for (PaymentStatus from : PaymentStatus.values()) {
            for (PaymentStatus to : PaymentStatus.values()) {
                for (PaymentTrigger t : PaymentTrigger.values()) {
                    PaymentDomainEvent e = stateChanged(PaymentDomainEvent.stateChangeDetail(from, to, t));
                    assertEquals(new PaymentDomainEvent.StateChange(from, to, t), e.stateChange().orElseThrow());
                }
            }
        }
    }

    @Test
    void malformedOrForeignDetailsAndOtherTypesGiveEmpty() {
        assertTrue(stateChanged(null).stateChange().isEmpty());
        assertTrue(stateChanged("").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->SUCCEEDED").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->NOWHERE via PROVIDER_SUCCESS").stateChange().isEmpty());
        assertTrue(stateChanged("PENDING->SUCCEEDED via MAGIC").stateChange().isEmpty());
        assertTrue(stateChanged("pending->succeeded via provider_success").stateChange().isEmpty());
        PaymentDomainEvent other = new PaymentDomainEvent("payment.created", "PAY-000001", "O1",
                "PENDING->SUCCEEDED via PROVIDER_SUCCESS", NOW);
        assertTrue(other.stateChange().isEmpty(), "only payment.state_changed carries the format");
    }
}
