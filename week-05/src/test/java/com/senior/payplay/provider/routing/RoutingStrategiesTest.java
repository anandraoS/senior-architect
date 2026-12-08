package com.senior.payplay.provider.routing;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.FakeProvider;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.fee.PercentFee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutingStrategiesTest {

    private final FakeProvider cardco = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), new PercentFee(200));
    private final FakeProvider upinet = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), new FlatFee(0));
    private final FakeProvider walletly = new FakeProvider("walletly", Set.of(PaymentMethod.WALLET), new PercentFee(100));
    private final FakeProvider zenpay = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), new FlatFee(1000));

    /** Deliberately handed over unordered: the registry sorts. */
    private ProviderRegistry withZenPay() {
        return new ProviderRegistry(List.of(zenpay, walletly, cardco, upinet));
    }

    private ProviderRegistry withoutZenPay() {
        return new ProviderRegistry(List.of(walletly, cardco, upinet));
    }

    private static RoutingRequest request(PaymentMethod method, long amount) {
        return new RoutingRequest(method, amount, Optional.empty());
    }

    private static RoutingRequest hinted(PaymentMethod method, long amount, String hint) {
        return new RoutingRequest(method, amount, Optional.of(hint));
    }

    private static List<String> names(List<PaymentProvider> providers) {
        return providers.stream().map(PaymentProvider::name).toList();
    }

    @Test
    void byMethodPicksTheFirstCapableProviderByNameEvenWhenAnotherIsCheaper() {
        RoutingStrategy routing = new ByMethodRouting(withZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void byMethodRoutesEveryMethodToItsProvider() {
        RoutingStrategy routing = new ByMethodRouting(withZenPay());
        assertEquals(List.of("upinet"), names(routing.route(request(PaymentMethod.UPI, 99900))));
        assertEquals(List.of("walletly"), names(routing.route(request(PaymentMethod.WALLET, 99900))));
    }

    @Test
    void failoverListsEveryCapableProviderAscendingByName() {
        RoutingStrategy routing = new FailoverRouting(withZenPay());
        assertEquals(List.of("cardco", "zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
        assertEquals(List.of("upinet"), names(routing.route(request(PaymentMethod.UPI, 99900))));
        assertEquals(List.of("cardco"), names(new FailoverRouting(withoutZenPay()).route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeePicksZenpayForOrderO1WhenItIsEnabled() {
        // cardco 2 percent of 99900 = 1998, zenpay flat 1000
        RoutingStrategy routing = new LowestFeeRouting(withZenPay());
        assertEquals(List.of("zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeeStaysWithCardcoWhenZenpayIsNotEnabled() {
        RoutingStrategy routing = new LowestFeeRouting(withoutZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void lowestFeeDependsOnTheAmount() {
        // order O3: cardco 99, zenpay flat 1000 -> cardco is cheaper
        RoutingStrategy routing = new LowestFeeRouting(withZenPay());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 4950))));
    }

    @Test
    void lowestFeeTiesGoToTheFirstNameAscending() {
        FakeProvider beta = new FakeProvider("beta", Set.of(PaymentMethod.CARD), new FlatFee(500));
        FakeProvider alpha = new FakeProvider("alpha", Set.of(PaymentMethod.CARD), new FlatFee(500));
        RoutingStrategy routing = new LowestFeeRouting(new ProviderRegistry(List.of(beta, alpha)));
        assertEquals(List.of("alpha"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void aProviderHintWinsInEveryModeAndIsAlone() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertEquals(List.of("zenpay"), names(routing.route(hinted(PaymentMethod.CARD, 99900, "zenpay"))), mode.name());
            assertEquals(List.of("cardco"), names(routing.route(hinted(PaymentMethod.CARD, 99900, "cardco"))), mode.name());
        }
    }

    @Test
    void anUnknownHintGivesNoCandidatesInEveryMode() {
        SwitchableRouting routing = new SwitchableRouting(withoutZenPay(), RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertTrue(routing.route(hinted(PaymentMethod.CARD, 99900, "zenpay")).isEmpty(), mode.name());
        }
    }

    @Test
    void aMethodNobodyServesGivesAnEmptyListInEveryMode() {
        ProviderRegistry noUpi = new ProviderRegistry(List.of(cardco, walletly));
        SwitchableRouting routing = new SwitchableRouting(noUpi, RoutingMode.BY_METHOD);
        for (RoutingMode mode : RoutingMode.values()) {
            routing.setMode(mode);
            assertTrue(routing.route(request(PaymentMethod.UPI, 99900)).isEmpty(), mode.name());
        }
    }

    @Test
    void switchableRoutingStartsInItsInitialModeAndSwitchesAtRuntime() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        assertEquals(RoutingMode.BY_METHOD, routing.mode());
        assertEquals(List.of("cardco"), names(routing.route(request(PaymentMethod.CARD, 99900))));

        routing.setMode(RoutingMode.FAILOVER);
        assertEquals(RoutingMode.FAILOVER, routing.mode());
        assertEquals(List.of("cardco", "zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));

        routing.setMode(RoutingMode.LOWEST_FEE);
        assertEquals(List.of("zenpay"), names(routing.route(request(PaymentMethod.CARD, 99900))));
    }

    @Test
    void switchableRoutingRejectsNullArguments() {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        assertThrows(NullPointerException.class, () -> routing.setMode(null));
        assertThrows(NullPointerException.class, () -> new SwitchableRouting(withZenPay(), null));
    }

    @Test
    void routingModeParsesExactUpperCaseNamesOnly() {
        assertEquals(Optional.of(RoutingMode.FAILOVER), RoutingMode.parse("FAILOVER"));
        assertEquals(Optional.of(RoutingMode.BY_METHOD), RoutingMode.parse("BY_METHOD"));
        assertEquals(Optional.of(RoutingMode.LOWEST_FEE), RoutingMode.parse("LOWEST_FEE"));
        assertTrue(RoutingMode.parse("failover").isEmpty());
        assertTrue(RoutingMode.parse("").isEmpty());
        assertTrue(RoutingMode.parse(null).isEmpty());
    }

    @Test
    @Timeout(30)
    void switchingModesWhileRoutingNeverYieldsAMixedOrFailingAnswer() throws Exception {
        SwitchableRouting routing = new SwitchableRouting(withZenPay(), RoutingMode.BY_METHOD);
        int routerThreads = 4;
        int iterations = 20_000;
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger bad = new AtomicInteger();
        AtomicBoolean stop = new AtomicBoolean();
        ExecutorService pool = Executors.newFixedThreadPool(routerThreads + 1);
        try {
            List<Future<Void>> routers = new ArrayList<>();
            Future<Void> switcher = pool.submit(() -> {
                start.await();
                RoutingMode[] modes = RoutingMode.values();
                int i = 0;
                while (!stop.get()) {
                    routing.setMode(modes[i++ % modes.length]);
                }
                return null;
            });
            for (int t = 0; t < routerThreads; t++) {
                routers.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < iterations; i++) {
                        List<String> answer = names(routing.route(request(PaymentMethod.CARD, 99900)));
                        boolean valid = answer.equals(List.of("cardco"))
                                || answer.equals(List.of("cardco", "zenpay"))
                                || answer.equals(List.of("zenpay"));
                        if (!valid) {
                            bad.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<Void> router : routers) {
                router.get(25, TimeUnit.SECONDS);
            }
            stop.set(true);
            switcher.get(5, TimeUnit.SECONDS);
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
        assertEquals(0, bad.get());
    }
}
