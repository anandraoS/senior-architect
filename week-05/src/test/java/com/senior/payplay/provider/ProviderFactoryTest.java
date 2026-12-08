package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class ProviderFactoryTest {

    /** A blueprint whose provider carries another name than the blueprint: a programming error the factory must catch. */
    private static final class LyingBlueprint implements ProviderBlueprint {
        @Override
        public String name() {
            return "liar";
        }

        @Override
        public PaymentProvider create(Clock clock) {
            return new FakeProvider("someone-else", Set.of(PaymentMethod.CARD), new FlatFee(0));
        }
    }

    private VendorSimulators sims;
    private ProviderMetrics metrics;
    private ProviderFactory factory;

    private static List<ProviderBlueprint> blueprints(VendorSimulators s) {
        return List.of(new ZenPayBlueprint(s), new CardCoBlueprint(s), new WalletlyBlueprint(s), new UpiNetBlueprint(s));
    }

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        metrics = new ProviderMetrics();
        // 1000 ms: far above a normal in-memory call (a loaded machine must not turn an "ok" into a timeout) and still
        // well below the 3000 ms SLOW delay and the 2500 ms bound of everyBuiltProviderIsGuardedByTheConfiguredTimeout
        factory = new ProviderFactory(blueprints(sims), metrics, Clock.systemUTC(), 1000);
    }

    @AfterEach
    void tearDown() {
        factory.close();
        sims.close();
    }

    @Test
    void buildCreatesOnlyTheEnabledProvidersAscendingByName() {
        ProviderRegistry registry = factory.build(List.of("walletly", "cardco"));
        assertEquals(List.of("cardco", "walletly"), registry.all().stream().map(PaymentProvider::name).toList());
        assertTrue(registry.find("zenpay").isEmpty());
    }

    @Test
    void availableNamesListsEveryBlueprintAscending() {
        assertEquals(List.of("cardco", "upinet", "walletly", "zenpay"), factory.availableNames());
    }

    @Test
    void anUnknownNameFailsAndTheMessageNamesTheAvailableOnes() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.build(List.of("cardco", "nopay")));
        assertTrue(e.getMessage().contains("nopay"));
        assertTrue(e.getMessage().contains("cardco"));
    }

    @Test
    void aNameListedTwiceIsBuiltOnce() {
        ProviderRegistry registry = factory.build(List.of("cardco", "cardco"));
        assertEquals(1, registry.all().size());
    }

    @Test
    void everyBuiltProviderIsMetered() {
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));

        assertEquals(ProviderResult.Outcome.APPROVED, r.outcome());
        Map<String, Long> counters = metrics.snapshot().get("cardco");
        assertEquals(1L, counters.get("calls"));
        assertEquals(1L, counters.get("charges"));
        assertEquals(1L, counters.get("approved"));
    }

    @Test
    void everyBuiltProviderIsGuardedByTheConfiguredTimeout() {
        sims.setMode("cardco", VendorMode.SLOW, 3000);
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();

        long start = System.nanoTime();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(ProviderResult.Outcome.UNKNOWN, r.outcome());
        assertEquals("provider_timeout", r.code());
        assertTrue(elapsedMs < 2500, "took " + elapsedMs + " ms");
        assertEquals(1L, metrics.snapshot().get("cardco").get("unknown")); // the metered decorator sees the guard's answer
    }

    @Test
    void duplicateBlueprintNamesAreRejected() {
        List<ProviderBlueprint> twice = List.of(new CardCoBlueprint(sims), new CardCoBlueprint(sims));
        assertThrows(IllegalArgumentException.class,
                () -> new ProviderFactory(twice, metrics, Clock.systemUTC(), 300));
    }

    @Test
    void aBlueprintWhoseProviderHasAnotherNameIsRejected() {
        ProviderFactory lying = new ProviderFactory(List.of(new LyingBlueprint()), metrics, Clock.systemUTC(), 300);
        try {
            assertThrows(IllegalArgumentException.class, () -> lying.build(List.of("liar")));
        } finally {
            lying.close();
        }
    }

    @Test
    void afterCloseACallIsNotProcessedBecauseTheGuardExecutorIsGone() {
        PaymentProvider cardco = factory.build(List.of("cardco")).find("cardco").orElseThrow();
        factory.close();
        ProviderResult r = cardco.charge(ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001"));
        assertEquals(ProviderResult.Outcome.NOT_PROCESSED, r.outcome());
        assertEquals("provider_closed", r.code());
    }

    @Test
    void aTimeoutBelowOneMillisecondIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProviderFactory(blueprints(sims), metrics, Clock.systemUTC(), 0));
    }
}
