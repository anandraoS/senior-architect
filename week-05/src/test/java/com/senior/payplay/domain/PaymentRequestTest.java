package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The validating Builder of {@link PaymentRequest}. */
class PaymentRequestTest {

    private static PaymentRequest.Builder valid() {
        return PaymentRequest.builder()
                .orderId("O1")
                .amount(99_900L)
                .currency("INR")
                .method(PaymentMethod.CARD)
                .instrument("tok_card_ok_001");
    }

    private static PayPlayException rejected(PaymentRequest.Builder b) {
        PayPlayException ex = assertThrows(PayPlayException.class, b::build);
        assertEquals(400, ex.httpStatus());
        assertEquals("invalid_request", ex.code());
        return ex;
    }

    @Test
    void buildsAnImmutableValueWithAllFields() {
        PaymentRequest r = valid().providerHint("cardco").build();
        assertEquals("O1", r.orderId());
        assertEquals(99_900L, r.amount());
        assertEquals("INR", r.currency());
        assertEquals(PaymentMethod.CARD, r.method());
        assertEquals("tok_card_ok_001", r.instrument());
        assertEquals("cardco", r.providerHint());
    }

    @Test
    void providerHintIsOptional() {
        assertNull(valid().build().providerHint());
    }

    @Test
    void missingRequiredFieldsAreRejected() {
        rejected(valid().orderId(null));
        rejected(valid().currency(null));
        rejected(valid().method(null));
        rejected(valid().instrument(null));
    }

    @Test
    void amountBelowOneIsRejected() {
        rejected(valid().amount(0));
        rejected(valid().amount(-5));
    }

    @Test
    void amountAboveTenMillionIsRejected() {
        rejected(valid().amount(10_000_001L));
    }

    @Test
    void amountBoundariesAreAccepted() {
        assertEquals(1L, valid().amount(1).build().amount());
        assertEquals(10_000_000L, valid().amount(10_000_000L).build().amount());
    }

    @Test
    void errorMessageNamesTheFieldButNeverTheInstrument() {
        PayPlayException ex = rejected(valid().amount(0).instrument("tok_card_ok_001"));
        assertFalse(ex.getMessage().contains("tok_card_ok_001"));
        PayPlayException missing = rejected(valid().orderId(null));
        assertEquals("orderId is required", missing.getMessage());
    }

    @Test
    void emptyBuilderIsRejected() {
        rejected(PaymentRequest.builder());
    }
}
