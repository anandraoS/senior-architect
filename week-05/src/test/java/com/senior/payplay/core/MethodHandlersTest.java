package com.senior.payplay.core;

import com.senior.payplay.core.method.CardHandler;
import com.senior.payplay.core.method.MethodHandler;
import com.senior.payplay.core.method.MethodHandlers;
import com.senior.payplay.core.method.UpiHandler;
import com.senior.payplay.core.method.WalletHandler;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The instrument grammars of brief 3.3, the masks, and the lookup. */
class MethodHandlersTest {

    private final MethodHandlers handlers = new MethodHandlers();

    private static void assertValid(MethodHandler h, List<String> instruments) {
        for (String i : instruments) {
            assertDoesNotThrow(() -> h.validate(i), i);
        }
    }

    private static void assertInvalid(MethodHandler h, List<String> instruments) {
        for (String i : instruments) {
            PayPlayException e = assertThrows(PayPlayException.class, () -> h.validate(i), String.valueOf(i));
            assertEquals(400, e.httpStatus());
            assertEquals("invalid_instrument", e.code());
            if (i != null && !i.isEmpty()) {
                assertFalse(e.getMessage().contains(i), "the message must not echo the instrument");
            }
        }
    }

    @Test
    void cardGrammarAcceptsTheSixKeywordsWithThreeDigits() {
        assertValid(new CardHandler(), List.of("tok_card_ok_001", "tok_card_decline_999", "tok_card_slow_000",
                "tok_card_timeout_123", "tok_card_late_007", "tok_card_error_500"));
        assertInvalid(new CardHandler(), java.util.Arrays.asList(null, "", " tok_card_ok_001", "tok_card_ok_001 ",
                "tok_card_ok_001\n", "tok_card_ok_01", "tok_card_ok_0001", "tok_card_OK_001", "tok_card_fail_001",
                "tok_cart_ok_001", "4111111111111111", "wal_ok_001", "ok001@payplay", "tok_card_ok_00a"));
    }

    @Test
    void walletGrammarAcceptsTheFiveKeywordsWithThreeDigits() {
        assertValid(new WalletHandler(), List.of("wal_ok_001", "wal_low_002", "wal_timeout_003", "wal_late_004", "wal_error_005"));
        assertInvalid(new WalletHandler(), java.util.Arrays.asList(null, "", "wal_decline_001", "wal_ok_01", "wal_ok_0001",
                "wal_OK_001", "tok_card_ok_001", "ok001@payplay", "wal_ok_001x"));
    }

    @Test
    void upiGrammarAcceptsTheFourKeywordsWithThreeDigitsAndTheHandle() {
        assertValid(new UpiHandler(), List.of("ok001@payplay", "slow002@payplay", "fail003@payplay", "never004@payplay"));
        assertInvalid(new UpiHandler(), java.util.Arrays.asList(null, "", "ok001@bank", "ok001@PAYPLAY", "ok01@payplay",
                "ok0001@payplay", "late001@payplay", "ok001", "ok001@payplay.com", "x@ok001@payplay", "wal_ok_001"));
    }

    @Test
    void masksKeepOnlyTheLastThreeCharactersOrDigits() {
        assertEquals("***001", new CardHandler().mask("tok_card_ok_001"));
        assertEquals("***789", new CardHandler().mask("tok_card_late_789"));
        assertEquals("***007", new WalletHandler().mask("wal_low_007"));
        assertEquals("***042@payplay", new UpiHandler().mask("slow042@payplay"));
        assertEquals("***001@payplay", new UpiHandler().mask("never001@payplay"));
    }

    @Test
    void maskingAnInvalidInstrumentIsRefusedInsteadOfLeakingIt() {
        assertThrows(PayPlayException.class, () -> new CardHandler().mask("4111111111111111"));
        assertThrows(PayPlayException.class, () -> new UpiHandler().mask("bad"));
        assertThrows(PayPlayException.class, () -> new WalletHandler().mask("tok_card_ok_001"));
    }

    @Test
    void theLookupReturnsTheHandlerOfEachMethodAndTheyDoNotAcceptEachOthersInstruments() {
        assertInstanceOf(CardHandler.class, handlers.of(PaymentMethod.CARD));
        assertInstanceOf(UpiHandler.class, handlers.of(PaymentMethod.UPI));
        assertInstanceOf(WalletHandler.class, handlers.of(PaymentMethod.WALLET));
        for (PaymentMethod m : PaymentMethod.values()) {
            assertEquals(m, handlers.of(m).method());
            assertSame(handlers.of(m), handlers.of(m));
        }
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.CARD).validate("wal_ok_001"));
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.WALLET).validate("ok001@payplay"));
        assertThrows(PayPlayException.class, () -> handlers.of(PaymentMethod.UPI).validate("tok_card_ok_001"));
        assertThrows(NullPointerException.class, () -> handlers.of(null));
    }
}
