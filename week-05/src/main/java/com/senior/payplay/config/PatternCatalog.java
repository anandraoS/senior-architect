package com.senior.payplay.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * The map from design pattern or principle to the classes of this project that implement it, behind {@code GET /lab/patterns}.
 * Every class is listed by its fully qualified name and checked with {@link Class#forName(String, boolean, ClassLoader)}
 * (no static initialisation), so a renamed or deleted class shows up as {@code "exists":false} instead of silently rotting
 * the documentation (check C-20: the lookup must also work inside the Spring Boot fat jar).
 *
 * <p>Pattern shown: none of its own; it keeps the claim "every pattern has code" honest.
 */
@Component
public class PatternCatalog {

    private static final String ROOT = "com.senior.payplay.";

    private final Map<String, List<String>> groups = new LinkedHashMap<>();

    /** Builds the catalog (the lists are fixed; only the existence check is dynamic). */
    public PatternCatalog() {
        add("Strategy",
                "core.method.MethodHandler", "core.method.CardHandler", "core.method.UpiHandler", "core.method.WalletHandler",
                "core.method.MethodHandlers", "provider.routing.RoutingStrategy", "provider.routing.ByMethodRouting",
                "provider.routing.FailoverRouting", "provider.routing.LowestFeeRouting", "provider.routing.SwitchableRouting",
                "provider.fee.FeePolicy", "provider.fee.FlatFee", "provider.fee.PercentFee");
        add("Factory",
                "provider.ProviderFactory", "provider.ProviderBlueprint", "provider.ProviderRegistry",
                "provider.CardCoBlueprint", "provider.UpiNetBlueprint", "provider.WalletlyBlueprint", "provider.ZenPayBlueprint",
                "domain.state.PaymentStates");
        add("Adapter",
                "port.PaymentProvider", "provider.AbstractProviderAdapter", "provider.CardCoAdapter", "provider.UpiNetAdapter",
                "provider.WalletlyAdapter", "provider.ZenPayAdapter", "provider.vendor.CardCoClient",
                "provider.vendor.UpiNetGateway", "provider.vendor.WalletlyApi", "provider.vendor.ZenPayClient");
        add("Decorator",
                "provider.decorator.TimeoutGuardProvider", "provider.decorator.MeteredProvider",
                "provider.decorator.ProviderMetrics");
        add("Observer",
                "observer.PaymentListener", "observer.PaymentDomainEvent", "observer.PaymentEventBus",
                "observer.AuditTrailListener", "observer.ReceiptListener", "observer.CounterListener",
                "observer.FaultyListener");
        add("Builder", "domain.PaymentRequest", "port.ProviderCharge");
        add("State",
                "domain.Payment", "domain.state.PaymentState", "domain.state.PaymentStates", "domain.state.CreatedState",
                "domain.state.PendingState", "domain.state.UnknownState", "domain.state.SucceededState",
                "domain.state.PartiallyRefundedState", "domain.state.DeclinedState", "domain.state.FailedState",
                "domain.state.RefundedState");
        add("Template Method",
                "provider.AbstractProviderAdapter", "provider.CardCoAdapter", "provider.UpiNetAdapter",
                "provider.WalletlyAdapter", "provider.ZenPayAdapter");
        add("Dependency Inversion",
                "port.ChargePort", "port.RefundPort", "port.StatusPort", "port.PaymentProvider", "core.PaymentFacade",
                "provider.WebhookEmitter");
        add("SOLID",
                "core.PaymentService", "core.WebhookSigner", "core.RequestValidation", "port.ChargePort", "port.RefundPort",
                "port.StatusPort", "provider.ProviderBlueprint", "provider.ZenPayBlueprint", "core.PaymentFacade",
                "legacy.LegacyPaymentProcessor");
        add("GRASP",
                "core.PaymentService", "domain.Payment", "domain.OrderCatalog", "idempotency.IdempotencyRegistry",
                "api.PaymentController", "config.ServiceBeans", "port.ProviderCapabilities");
    }

    private void add(String pattern, String... simpleNames) {
        List<String> names = new ArrayList<>();
        for (String name : simpleNames) {
            names.add(ROOT + name);
        }
        groups.put(pattern, List.copyOf(names));
    }

    /** The pattern group names in catalog order. */
    public List<String> patternNames() {
        return List.copyOf(groups.keySet());
    }

    /** The fully qualified class names of one group (empty list for an unknown group). */
    public List<String> classesOf(String pattern) {
        return groups.getOrDefault(pattern, List.of());
    }

    /**
     * True when the class can be loaded (without initialising it) by this class's loader.
     *
     * @param className fully qualified name
     * @return whether it exists
     */
    public static boolean exists(String className) {
        try {
            Class.forName(className, false, PatternCatalog.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * The catalog as nested lists and maps ready for JSON: {@code {"patterns":[{"pattern":"Strategy","classes":
     * [{"class":"com...","exists":true}]}]}}.
     *
     * @return the document
     */
    public Map<String, Object> describe() {
        List<Object> patterns = new ArrayList<>();
        for (Map.Entry<String, List<String>> group : groups.entrySet()) {
            List<Object> classes = new ArrayList<>();
            for (String name : group.getValue()) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("class", name);
                entry.put("exists", exists(name));
                classes.add(entry);
            }
            Map<String, Object> pattern = new LinkedHashMap<>();
            pattern.put("pattern", group.getKey());
            pattern.put("classes", classes);
            patterns.add(pattern);
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("patterns", patterns);
        return root;
    }
}
