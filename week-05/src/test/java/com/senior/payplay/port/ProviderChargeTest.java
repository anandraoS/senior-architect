package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderChargeTest {

    private static ProviderCharge.Builder valid() {
        return ProviderCharge.builder().merchantRef("PAY-000001").amount(99900).currency("INR")
                .method(PaymentMethod.CARD).instrument("tok_card_ok_001");
    }

    @Test
    void builderBuildsAValidCharge() {
        ProviderCharge charge = valid().build();
        assertEquals("PAY-000001", charge.merchantRef());
        assertEquals(99900, charge.amount());
        assertEquals("INR", charge.currency());
        assertEquals(PaymentMethod.CARD, charge.method());
        assertEquals("tok_card_ok_001", charge.instrument());
    }

    @Test
    void builderRejectsEveryMissingField() {
        assertThrows(IllegalArgumentException.class, () -> valid().merchantRef(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().merchantRef(" ").build());
        assertThrows(IllegalArgumentException.class, () -> valid().currency(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().method(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().instrument(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().instrument("").build());
    }

    @Test
    void builderRejectsANonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> valid().amount(0).build());
        assertThrows(IllegalArgumentException.class, () -> valid().amount(-5).build());
    }

    @Test
    void toStringNeverShowsTheInstrument() {
        String text = valid().build().toString();
        assertFalse(text.contains("tok_card_ok_001"));
        assertTrue(text.contains("PAY-000001"));
    }
}
