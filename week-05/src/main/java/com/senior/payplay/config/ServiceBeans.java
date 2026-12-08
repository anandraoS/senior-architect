package com.senior.payplay.config;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.PaymentService;
import com.senior.payplay.core.WebhookSigner;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.legacy.LegacyPaymentProcessor;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.ProviderBlueprint;
import com.senior.payplay.provider.ProviderFactory;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.WebhookEmitter;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorSimulators;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * The composition root: every collaborator is built here from the settings, so the core only ever sees interfaces and plain
 * values (Dependency Inversion, Indirection). Bean names are part of the contract ({@code paymentFacade},
 * {@code webhookSigner}, {@code switchableRouting}, ...): the tests and the lab controller look them up.
 *
 * <p>The beans that read validated settings are {@code @DependsOn("startupChecks")}, so an unsafe configuration is refused with
 * a clear message before they run.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBeans {

    /** UTC system clock handed to the engine and the providers. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The fixed order fixture (O1, O2, O3). */
    @Bean
    public OrderCatalog orderCatalog() {
        return new OrderCatalog();
    }

    /** Audit trail observer. */
    @Bean
    public AuditTrailListener auditTrailListener() {
        return new AuditTrailListener();
    }

    /** Receipt observer; its payment lookup is wired by {@link #paymentFacade} for the refactored engine. */
    @Bean
    public ReceiptListener receiptListener() {
        return new ReceiptListener();
    }

    /** Event counter observer. */
    @Bean
    public CounterListener counterListener() {
        return new CounterListener();
    }

    /** The lab's failure-injecting observer; disabled until {@code POST /lab/listeners/faulty?enabled=true}. */
    @Bean
    public FaultyListener faultyListener() {
        return new FaultyListener();
    }

    /** The synchronous event bus with its four listeners subscribed in the contract order. */
    @Bean
    public PaymentEventBus paymentEventBus(AuditTrailListener auditTrailListener, ReceiptListener receiptListener,
                                           CounterListener counterListener, FaultyListener faultyListener) {
        PaymentEventBus bus = new PaymentEventBus();
        bus.subscribe(auditTrailListener);
        bus.subscribe(receiptListener);
        bus.subscribe(counterListener);
        bus.subscribe(faultyListener);
        return bus;
    }

    /** Idempotency registry shared by pay and refund. */
    @Bean
    public IdempotencyRegistry idempotencyRegistry() {
        return new IdempotencyRegistry();
    }

    /** HMAC-SHA256 signer of the provider callbacks (the secret was length-checked by the startup checks). */
    @Bean
    @DependsOn("startupChecks")
    public WebhookSigner webhookSigner(PayPlayProperties props) {
        return new WebhookSigner(props.webhookSecret());
    }

    /** Per-provider call counters. */
    @Bean
    public ProviderMetrics providerMetrics() {
        return new ProviderMetrics();
    }

    /** Factory over every blueprint found by component scan; a new provider is a new blueprint class and nothing here. */
    @Bean
    @DependsOn("startupChecks")
    public ProviderFactory providerFactory(List<ProviderBlueprint> blueprints, ProviderMetrics providerMetrics, Clock clock,
                                           PayPlayProperties props) {
        return new ProviderFactory(blueprints, providerMetrics, clock, props.provider().timeoutMs());
    }

    /** The providers enabled by {@code payplay.providers.enabled}. */
    @Bean
    public ProviderRegistry providerRegistry(ProviderFactory providerFactory, PayPlayProperties props) {
        return providerFactory.build(props.providers().enabled());
    }

    /** The routing strategy that the lab can switch at runtime. */
    @Bean
    @DependsOn("startupChecks")
    public SwitchableRouting switchableRouting(ProviderRegistry providerRegistry, PayPlayProperties props) {
        RoutingMode initial = RoutingMode.parse(props.routing()).orElse(RoutingMode.BY_METHOD);
        return new SwitchableRouting(providerRegistry, initial);
    }

    /**
     * The engine switch (single seam {@link PaymentFacade}): the pattern-based {@link PaymentService}, or the coupled baseline
     * for {@code payplay.engine=legacy} (lab only, checked at startup). The legacy engine gets no receipt lookup: receipts
     * are an observer feature of the refactored engine.
     */
    @Bean
    @DependsOn("startupChecks")
    public PaymentFacade paymentFacade(PayPlayProperties props, Clock clock, OrderCatalog orderCatalog,
                                       ProviderRegistry providerRegistry, SwitchableRouting switchableRouting,
                                       IdempotencyRegistry idempotencyRegistry, PaymentEventBus paymentEventBus,
                                       WebhookSigner webhookSigner, ReceiptListener receiptListener,
                                       ObjectProvider<VendorSimulators> vendorSimulators) {
        if ("legacy".equals(props.engine())) {
            return new LegacyPaymentProcessor(clock, vendorSimulators.getObject(), props.provider().timeoutMs());
        }
        PaymentService service = new PaymentService(clock, orderCatalog, providerRegistry, switchableRouting,
                idempotencyRegistry, paymentEventBus, webhookSigner, props.idempotency().waitMs(),
                props.reconcile().minAgeMs());
        // The lookup runs on the publishing thread and only reads the in-memory store: it never blocks.
        receiptListener.setPaymentLookup(service::findPayment);
        return service;
    }

    /** The simulated providers' callback path; the engine and the signer are resolved lazily (see its Javadoc). */
    @Bean
    public WebhookEmitter webhookEmitter(ObjectProvider<PaymentFacade> paymentFacade, ObjectProvider<WebhookSigner> webhookSigner,
                                         ServiceStats stats) {
        return new InProcessWebhookEmitter(paymentFacade, webhookSigner, stats);
    }

    /**
     * Strict, shared mapper (Jackson 3 mappers are immutable and thread safe).
     * <ul>
     *   <li>unknown properties and trailing tokens are rejected, duplicate keys are a syntax error (strict request reader);</li>
     *   <li>property order is the record component order (alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default);</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     * Because this bean exists, Boot's own mapper auto-configuration backs off.
     */
    @Bean
    public JsonMapper payPlayJsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
