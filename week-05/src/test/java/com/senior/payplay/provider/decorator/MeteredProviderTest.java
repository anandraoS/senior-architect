package com.senior.payplay.provider.decorator;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderTestSupport;
import com.senior.payplay.provider.fee.FlatFee;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MeteredProviderTest {

    /** Hand-written fake: answers whatever the test put in {@code next}, or throws when {@code failure} is set. */
    private static final class ScriptedProvider implements PaymentProvider {
        private final String name;
        volatile ProviderResult next = ProviderResult.approved("ref");
        volatile RuntimeException failure;

        ScriptedProvider(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(0));
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return answer();
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return answer();
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return answer();
        }

        private ProviderResult answer() {
            if (failure != null) {
                throw failure;
            }
            return next;
        }
    }

    private static final ProviderCharge CHARGE =
            ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");

    @Test
    void everyCallAndItsOutcomeAreCounted() {
        ProviderMetrics metrics = new ProviderMetrics();
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        MeteredProvider metered = new MeteredProvider(scripted, metrics);

        scripted.next = ProviderResult.approved("a");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.declined("insufficient_funds", "no");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.pending("p");
        metered.charge(CHARGE);
        scripted.next = ProviderResult.notProcessed("provider_down", "down");
        metered.refund(new ProviderRefund("PAY-000001", "RFD-000001", 100));
        scripted.next = ProviderResult.unknown("provider_timeout", "slow");
        metered.queryStatus("PAY-000001");

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(5L, c.get("calls"));
        assertEquals(1L, c.get("approved"));
        assertEquals(1L, c.get("declined"));
        assertEquals(1L, c.get("pending"));
        assertEquals(1L, c.get("notProcessed"));
        assertEquals(1L, c.get("unknown"));
        assertEquals(3L, c.get("charges"));
        assertEquals(1L, c.get("refunds"));
        assertEquals(1L, c.get("queries"));
    }

    @Test
    void theResultAndTheNameAreDelegatedUnchanged() {
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        MeteredProvider metered = new MeteredProvider(scripted, new ProviderMetrics());

        assertSame(scripted.next, metered.charge(CHARGE));
        assertEquals("cardco", metered.name());
        assertEquals(scripted.capabilities(), metered.capabilities());
    }

    @Test
    void anExceptionIsCountedAsUnknownAndRethrown() {
        ProviderMetrics metrics = new ProviderMetrics();
        ScriptedProvider scripted = new ScriptedProvider("cardco");
        scripted.failure = new IllegalStateException("boom");
        MeteredProvider metered = new MeteredProvider(scripted, metrics);

        assertThrows(IllegalStateException.class, () -> metered.charge(CHARGE));

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(1L, c.get("calls"));
        assertEquals(1L, c.get("unknown"));
        assertEquals(1L, c.get("charges"));
    }

    @Test
    void everyProviderHasItsOwnCounters() {
        ProviderMetrics metrics = new ProviderMetrics();
        new MeteredProvider(new ScriptedProvider("cardco"), metrics).charge(CHARGE);
        new MeteredProvider(new ScriptedProvider("walletly"), metrics).charge(CHARGE);
        new MeteredProvider(new ScriptedProvider("walletly"), metrics).charge(CHARGE);

        assertEquals(1L, metrics.snapshot().get("cardco").get("calls"));
        assertEquals(2L, metrics.snapshot().get("walletly").get("calls"));
    }
}
