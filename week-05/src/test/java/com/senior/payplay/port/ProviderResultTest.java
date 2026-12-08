package com.senior.payplay.port;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProviderResultTest {

    @Test
    void factoriesSetTheOutcomeAndTheirFields() {
        ProviderResult approved = ProviderResult.approved("AUTH-1");
        assertEquals(ProviderResult.Outcome.APPROVED, approved.outcome());
        assertEquals("AUTH-1", approved.vendorRef());

        ProviderResult declined = ProviderResult.declined("insufficient_funds", "no");
        assertEquals(ProviderResult.Outcome.DECLINED, declined.outcome());
        assertEquals("insufficient_funds", declined.code());
        assertEquals("no", declined.message());

        ProviderResult pending = ProviderResult.pending("PAY-000001");
        assertEquals(ProviderResult.Outcome.ACCEPTED_PENDING, pending.outcome());
        assertEquals("PAY-000001", pending.vendorRef());

        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, ProviderResult.notProcessed("provider_down", "m").outcome());
        assertEquals(ProviderResult.Outcome.UNKNOWN, ProviderResult.unknown("provider_timeout", "m").outcome());
    }

    @Test
    void nullStringsBecomeEmptyStrings() {
        ProviderResult r = new ProviderResult(ProviderResult.Outcome.DECLINED, null, null, null);
        assertEquals("", r.vendorRef());
        assertEquals("", r.code());
        assertEquals("", r.message());
    }

    @Test
    void outcomeIsRequired() {
        assertThrows(NullPointerException.class, () -> new ProviderResult(null, "", "", ""));
    }
}
