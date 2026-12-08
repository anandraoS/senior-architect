package com.senior.payplay.core;

import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every validation code of brief 3.1, in the documented order, and the proof that validation has no side effects. */
class PaymentValidationTest {

    private final PayFixture f = PayFixture.standard();

    private PayCommand c(String order, Long amount, String currency, String method, String instrument, String hint) {
        return new PayCommand("key-valid-0001", order, amount, currency, method, instrument, hint, 0);
    }

    @Test
    void idempotencyKeyAndWaitAreCheckedFirst() {
        PayCommand badKey = new PayCommand("short", "O9", 1L, "USD", "x", "x", null, 99999);
        assertError(400, "invalid_idempotency_key", () -> f.service.pay(badKey));
        assertError(400, "invalid_idempotency_key",
                () -> f.service.pay(new PayCommand(null, "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 0)));
        assertError(400, "invalid_idempotency_key",
                () -> f.service.pay(new PayCommand("bad key with spaces", "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 0)));
        assertError(400, "invalid_wait",
                () -> f.service.pay(new PayCommand("key-valid-0001", "O9", 1L, "USD", "x", "x", null, -1)));
        assertError(400, "invalid_wait",
                () -> f.service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null, 5001)));
    }

    @Test
    void eachValidationCodeIsRaisedWithItsStatus() {
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(404, "unknown_order", () -> f.service.pay(c("o1", 99_900L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_currency", () -> f.service.pay(c("O1", 99_900L, "USD", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 0L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 10_000_001L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 99_899L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "card", "tok_card_ok_001", null)));
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "CHEQUE", "x", null)));
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "wal_ok_001", null)));
        assertError(400, "unsupported_provider", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "nopay")));
        assertError(422, "provider_not_capable", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "upinet")));
    }

    @Test
    void missingFieldsAreInvalidRequest() {
        assertError(400, "invalid_request", () -> f.service.pay(c(null, 99_900L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", null, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, null, "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, "INR", null, "tok_card_ok_001", null)));
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", null, null)));
    }

    @Test
    void whenSeveralThingsAreWrongTheDocumentedOrderDecidesWhichCodeWins() {
        // unknown order beats a bad currency
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 5L, "USD", "NOPE", "x", "nopay")));
        // bad currency beats a bad amount
        assertError(400, "invalid_currency", () -> f.service.pay(c("O1", 0L, "USD", "NOPE", "x", "nopay")));
        // amount range beats the mismatch and the method
        assertError(400, "invalid_request", () -> f.service.pay(c("O1", -5L, "INR", "NOPE", "x", "nopay")));
        // mismatch beats a bad method
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 5L, "INR", "NOPE", "x", "nopay")));
        // bad method beats a bad instrument
        assertError(400, "unsupported_method", () -> f.service.pay(c("O1", 99_900L, "INR", "NOPE", "x", "nopay")));
        // bad instrument beats a bad hint
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "x", "nopay")));
        // unknown hint beats "not capable" because it cannot even be looked up
        assertError(400, "unsupported_provider", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", "nopay")));
    }

    @Test
    void aPanLikeInstrumentIsRejectedAndNeverEchoed() {
        String pan = "4111111111111111";
        PayPlayException e = assertThrows(PayPlayException.class,
                () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", pan, null)));
        assertEquals("invalid_instrument", e.code());
        assertFalse(e.getMessage().contains(pan));
        assertFalse(e.getMessage().contains("4111"));
    }

    @Test
    void noRoutingCandidateIsUnprocessable() {
        List<PaymentProvider> onlyCards = List.of(f.card);
        PaymentService service = new PaymentService(f.clock, new OrderCatalog(), new ProviderRegistry(onlyCards),
                new FakeRouting(onlyCards, false), new IdempotencyRegistry(), new PaymentEventBus(), f.signer, 1000, 0);
        assertTrue(f.wallet.capabilities().methods().contains(PaymentMethod.WALLET));
        assertError(422, "no_provider_for_method",
                () -> service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "WALLET", "wal_ok_001", null, 0)));
        assertError(400, "unsupported_provider",
                () -> service.pay(new PayCommand("key-valid-0001", "O1", 99_900L, "INR", "WALLET", "wal_ok_001", "walletly", 0)));
    }

    @Test
    void validationFailuresHaveNoSideEffects() {
        assertError(404, "unknown_order", () -> f.service.pay(c("O9", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(422, "amount_mismatch", () -> f.service.pay(c("O1", 1L, "INR", "CARD", "tok_card_ok_001", null)));
        assertError(400, "invalid_instrument", () -> f.service.pay(c("O1", 99_900L, "INR", "CARD", "bad", null)));
        assertEquals(0, f.card.chargeCalls());
        assertEquals(0, f.idempotency.size());
        assertEquals(0, f.service.paymentCount());
        assertTrue(f.bus.countsByType().isEmpty());
        // the same key is still unused: a valid request with it creates a payment
        assertTrue(f.service.pay(c("O1", 99_900L, "INR", "CARD", "tok_card_ok_001", null)).created());
        assertEquals(Set.of("payment.created", "payment.state_changed"), f.bus.countsByType().keySet());
    }
}
