package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Open/Closed evidence. The provider "testpay" is defined entirely inside THIS test file (a provider class and a
 * blueprint) and is plugged in through {@link ProviderFactory}, {@link ProviderRegistry} and {@link SwitchableRouting}
 * exactly as a production provider would be. No production class is touched: adding a provider is adding code, not
 * changing code.
 */
@Timeout(30)
class ExtensibilityTest {

    /** A test-only provider: serves cards, flat fee of 5 minor units, approves everything. */
    private static final class TestPayProvider implements PaymentProvider {
        private final ProviderCapabilities capabilities =
                new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(5));

        @Override
        public String name() {
            return "testpay";
        }

        @Override
        public ProviderCapabilities capabilities() {
            return capabilities;
        }

        @Override
        public ProviderResult charge(ProviderCharge charge) {
            return ProviderResult.approved("testpay-" + charge.merchantRef());
        }

        @Override
        public ProviderResult refund(ProviderRefund refund) {
            return ProviderResult.approved("testpay-" + refund.refundRef());
        }

        @Override
        public ProviderResult queryStatus(String merchantRef) {
            return ProviderResult.notProcessed("no_record", "none");
        }
    }

    /** The test-only blueprint: the one thing a new provider has to ship besides its adapter. */
    private static final class TestPayBlueprint implements ProviderBlueprint {
        @Override
        public String name() {
            return "testpay";
        }

        @Override
        public PaymentProvider create(Clock clock) {
            return new TestPayProvider();
        }
    }

    private VendorSimulators sims;
    private ProviderMetrics metrics;
    private ProviderFactory factory;

    @BeforeEach
    void setUp() {
        sims = new VendorSimulators(new CapturingEmitter());
        metrics = new ProviderMetrics();
        List<ProviderBlueprint> blueprints = new ArrayList<>(List.of(new CardCoBlueprint(sims),
                new UpiNetBlueprint(sims), new WalletlyBlueprint(sims), new ZenPayBlueprint(sims)));
        blueprints.add(new TestPayBlueprint()); // the only line that "adds the provider"
        factory = new ProviderFactory(blueprints, metrics, Clock.systemUTC(), 1000); // generous: no call here is meant to time out
    }

    @AfterEach
    void tearDown() {
        factory.close();
        sims.close();
    }

    @Test
    void aTestOnlyBlueprintIsDiscoveredAndBuiltByTheUnchangedFactory() {
        assertTrue(factory.availableNames().contains("testpay"));

        ProviderRegistry registry = factory.build(List.of("cardco", "testpay"));

        assertEquals(List.of("cardco", "testpay"), registry.all().stream().map(PaymentProvider::name).toList());
        assertEquals(List.of("cardco", "testpay"),
                registry.supporting(PaymentMethod.CARD).stream().map(PaymentProvider::name).toList());
        assertTrue(registry.supporting(PaymentMethod.UPI).isEmpty()); // upinet was not enabled
    }

    @Test
    void aPaymentIsRoutedThroughSwitchableRoutingToTheNewProviderWithoutChangingTheCore() {
        ProviderRegistry registry = factory.build(List.of("cardco", "testpay"));
        SwitchableRouting routing = new SwitchableRouting(registry, RoutingMode.BY_METHOD);
        RoutingRequest card = new RoutingRequest(PaymentMethod.CARD, 99900, Optional.empty());

        // BY_METHOD: first capable by name, still cardco
        assertEquals("cardco", routing.route(card).get(0).name());
        // LOWEST_FEE: testpay (5) beats cardco (1998)
        routing.setMode(RoutingMode.LOWEST_FEE);
        assertEquals("testpay", routing.route(card).get(0).name());
        // a hint reaches it in any mode
        routing.setMode(RoutingMode.BY_METHOD);
        assertEquals(List.of("testpay"),
                routing.route(new RoutingRequest(PaymentMethod.CARD, 99900, Optional.of("testpay"))).stream()
                        .map(PaymentProvider::name).toList());

        // FAILOVER with cardco down: the loop the core runs (next candidate only after NOT_PROCESSED) lands on testpay
        sims.setMode("cardco", VendorMode.DOWN, 0);
        routing.setMode(RoutingMode.FAILOVER);
        ProviderCharge charge = ProviderTestSupport.charge("PAY-000001", PaymentMethod.CARD, "tok_card_ok_001");
        ProviderResult result = null;
        String served = null;
        for (PaymentProvider candidate : routing.route(card)) {
            result = candidate.charge(charge);
            served = candidate.name();
            if (result.outcome() != ProviderResult.Outcome.NOT_PROCESSED) {
                break;
            }
        }
        assertEquals("testpay", served);
        assertEquals(ProviderResult.Outcome.APPROVED, result.outcome());
        assertEquals("testpay-PAY-000001", result.vendorRef());
        // and the new provider is decorated like every other one: the metered decorator counted its call
        assertEquals(1L, metrics.snapshot().get("testpay").get("calls"));
        assertEquals(1L, metrics.snapshot().get("cardco").get("notProcessed"));
    }
}
