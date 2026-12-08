package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Boundaries of the raw-string checks and the fingerprint. */
class RequestValidationTest {

    @Test
    void idempotencyKeyAndIdFormatsAreExact() {
        assertDoesNotThrow(() -> RequestValidation.requireKey("a".repeat(8)));
        assertDoesNotThrow(() -> RequestValidation.requireKey("A.b_c-1x"));
        assertDoesNotThrow(() -> RequestValidation.requireKey("k".repeat(64)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("k".repeat(7)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("k".repeat(65)));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("key with space"));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey("key-0001\n"));
        assertError(400, "invalid_idempotency_key", () -> RequestValidation.requireKey(null));

        assertDoesNotThrow(() -> RequestValidation.requirePaymentId("PAY-000001"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId("PAY-0000001"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId("PAY-00000a"));
        assertError(400, "invalid_payment_id", () -> RequestValidation.requirePaymentId(null));

        assertDoesNotThrow(() -> RequestValidation.requireOrderId("O1"));
        assertDoesNotThrow(() -> RequestValidation.requireOrderId("O123456"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("O1234567"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("o1"));
        assertError(400, "invalid_order_id", () -> RequestValidation.requireOrderId("O"));
    }

    @Test
    void limitsOfWaitAmountAndReason() {
        assertDoesNotThrow(() -> RequestValidation.requireWait(0));
        assertDoesNotThrow(() -> RequestValidation.requireWait(5000));
        assertError(400, "invalid_wait", () -> RequestValidation.requireWait(-1));
        assertError(400, "invalid_wait", () -> RequestValidation.requireWait(5001));

        assertDoesNotThrow(() -> RequestValidation.requireAmountInRange(1));
        assertDoesNotThrow(() -> RequestValidation.requireAmountInRange(10_000_000));
        assertError(400, "invalid_request", () -> RequestValidation.requireAmountInRange(0));
        assertError(400, "invalid_request", () -> RequestValidation.requireAmountInRange(10_000_001));

        assertDoesNotThrow(() -> RequestValidation.requireRefundAmount(1L));
        assertError(400, "invalid_refund_amount", () -> RequestValidation.requireRefundAmount(0L));
        assertError(400, "invalid_refund_amount", () -> RequestValidation.requireRefundAmount(null));

        assertDoesNotThrow(() -> RequestValidation.requireReason("x"));
        assertDoesNotThrow(() -> RequestValidation.requireReason("x".repeat(100)));
        assertError(400, "invalid_request", () -> RequestValidation.requireReason(""));
        assertError(400, "invalid_request", () -> RequestValidation.requireReason("x".repeat(101)));
    }

    @Test
    void fingerprintIsADeterministicSha256HexOfTheParts() {
        String a = RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", null);
        assertEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", null));
        assertEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", ""),
                "null counts as empty");
        assertTrue(a.matches("[0-9a-f]{64}"), a);
        assertNotEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_002", null));
        assertNotEquals(a, RequestValidation.fingerprint("O1", "99900", "INR", "CARD", "tok_card_ok_001", "cardco"));
        // the separator keeps field boundaries: "ab|c" is not "a|bc"
        assertNotEquals(RequestValidation.fingerprint("ab", "c"), RequestValidation.fingerprint("a", "bc"));
    }
}
