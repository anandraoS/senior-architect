package com.senior.payplay.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.LabResetService;
import com.senior.payplay.config.LabVendors;
import com.senior.payplay.config.PatternCatalog;
import com.senior.payplay.config.PayPlayProperties;
import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.ProviderFactory;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lab endpoints, present only with {@code payplay.lab.enabled=true}: statistics, reset, runtime configuration, vendor
 * steering, the faulty-listener switch and the pattern catalog. Loopback only and without a token (ADR-016, known defect 12);
 * never enable them outside a lab. The requests are not counted by the stats filter (it only watches {@code /api/v1/**} and
 * {@code /webhooks/**}), so reading the stats does not change them. No response contains a secret.
 *
 * <p>The vendors are reached only through {@link LabVendors}: the architecture rule "api imports nothing from
 * {@code provider.vendor} or {@code legacy}" holds for this class too.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "true")
public class LabController {

    private final ServiceStats stats;
    private final PaymentFacade facade;
    private final OrderCatalog orders;
    private final PayPlayProperties props;
    private final ProviderFactory providerFactory;
    private final SwitchableRouting routing;
    private final PaymentEventBus bus;
    private final ProviderMetrics metrics;
    private final ReceiptListener receipts;
    private final FaultyListener faulty;
    private final IdempotencyRegistry idempotency;
    private final LabResetService resetService;
    private final LabVendors vendors;
    private final PatternCatalog patterns;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param stats           HTTP-level counters
     * @param facade          the engine (payment counts)
     * @param orders          the order fixture
     * @param props           effective settings
     * @param providerFactory names of the available providers
     * @param routing         the switchable routing strategy
     * @param bus             the event bus
     * @param metrics         provider call metrics
     * @param receipts        receipt listener
     * @param faulty          the faulty listener
     * @param idempotency     idempotency registry
     * @param resetService    clears all lab-visible state
     * @param vendors         bridge to the vendor simulators
     * @param patterns        pattern catalog
     * @param mapper          the single web-layer mapper
     */
    public LabController(ServiceStats stats, PaymentFacade facade, OrderCatalog orders, PayPlayProperties props,
                         ProviderFactory providerFactory, SwitchableRouting routing, PaymentEventBus bus,
                         ProviderMetrics metrics, ReceiptListener receipts, FaultyListener faulty,
                         IdempotencyRegistry idempotency, LabResetService resetService, LabVendors vendors,
                         PatternCatalog patterns, JsonMapper mapper) {
        this.stats = stats;
        this.facade = facade;
        this.orders = orders;
        this.props = props;
        this.providerFactory = providerFactory;
        this.routing = routing;
        this.bus = bus;
        this.metrics = metrics;
        this.receipts = receipts;
        this.faulty = faulty;
        this.idempotency = idempotency;
        this.resetService = resetService;
        this.vendors = vendors;
        this.patterns = patterns;
        this.mapper = mapper;
    }

    /** {@code GET /lab/stats} as JSON, or {@code ?format=flat} as sorted {@code path=value} lines. */
    @GetMapping("/stats")
    public ResponseEntity<String> stats(@RequestParam(value = "format", required = false) String format) {
        if (format == null || "json".equals(format)) {
            return json(mapper.writeValueAsString(statsDocument()));
        }
        if ("flat".equals(format)) {
            return ResponseEntity.ok().contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                    .body(ServiceStats.flat(statsDocument()));
        }
        throw ApiErrors.invalidRequest("format must be flat or json");
    }

    /** {@code POST /lab/stats/reset}: clears the HTTP counters. */
    @PostMapping("/stats/reset")
    public ResponseEntity<String> resetStats() {
        stats.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/reset}: forgets payments, idempotency entries, vendor state, metrics and listener memory. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        resetService.resetAll();
        return json("{\"status\":\"reset\",\"orders\":" + orders.all().size() + "}");
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secrets). */
    @GetMapping("/config")
    public ResponseEntity<String> config() {
        return json(mapper.writeValueAsString(configDocument()));
    }

    /** {@code POST /lab/config?routing=...}: switches the routing strategy at runtime; no other parameter is accepted. */
    @PostMapping("/config")
    public ResponseEntity<String> setConfig(HttpServletRequest request) {
        Map<String, String[]> params = request.getParameterMap();
        for (String name : params.keySet()) {
            if (!"routing".equals(name)) {
                throw ApiErrors.invalidRequest("only the routing parameter is accepted");
            }
        }
        String[] values = params.get("routing");
        if (values == null || values.length != 1) {
            throw ApiErrors.invalidRequest("routing must be BY_METHOD, FAILOVER or LOWEST_FEE");
        }
        RoutingMode mode = RoutingMode.parse(values[0])
                .orElseThrow(() -> ApiErrors.invalidRequest("routing must be BY_METHOD, FAILOVER or LOWEST_FEE"));
        routing.setMode(mode);
        return json(mapper.writeValueAsString(configDocument()));
    }

    /** {@code GET /lab/vendors}: the vendor ledgers and modes. */
    @GetMapping("/vendors")
    public ResponseEntity<String> vendors() {
        return json(mapper.writeValueAsString(new Responses.Items<>(vendors.snapshots())));
    }

    /** {@code POST /lab/vendors/{name}/mode?mode=UP|DOWN|SLOW[&delayMs=N]}. */
    @PostMapping("/vendors/{name}/mode")
    public ResponseEntity<String> vendorMode(
            @PathVariable("name") String name,
            @RequestParam(value = "mode", required = false) String mode,
            @RequestParam(value = "delayMs", required = false) String delayMs) {
        return json(mapper.writeValueAsString(vendors.setMode(name, mode, delayMs)));
    }

    /** {@code POST /lab/vendors/reset}: clears the vendor ledgers and sets every vendor UP. */
    @PostMapping("/vendors/reset")
    public ResponseEntity<String> resetVendors() {
        vendors.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/listeners/faulty?enabled=true|false}: switches the listener that throws on every event. */
    @PostMapping("/listeners/faulty")
    public ResponseEntity<String> faulty(@RequestParam(value = "enabled", required = false) String enabled) {
        if (!"true".equals(enabled) && !"false".equals(enabled)) {
            throw ApiErrors.invalidRequest("enabled must be true or false");
        }
        faulty.setEnabled("true".equals(enabled));
        return json("{\"faultyListener\":" + faulty.enabled() + "}");
    }

    /** {@code GET /lab/patterns}: each pattern with its classes and whether each class exists. */
    @GetMapping("/patterns")
    public ResponseEntity<String> patterns() {
        return json(mapper.writeValueAsString(patterns.describe()));
    }

    // ---- documents ----

    private Map<String, Object> statsDocument() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("engine", props.engine());
        root.put("routing", routing.mode().name());
        root.put("providersEnabled", props.providers().enabled());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (PaymentStatus status : PaymentStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        long total = 0;
        for (Order order : orders.all()) {
            for (PaymentView payment : facade.forOrder(order.orderId())) {
                byStatus.merge(payment.status(), 1L, Long::sum);
                total++;
            }
        }
        Map<String, Object> payments = new LinkedHashMap<>();
        payments.put("total", total);
        payments.put("byStatus", new LinkedHashMap<String, Object>(byStatus));
        root.put("payments", payments);

        Map<String, Object> idem = new LinkedHashMap<>();
        idem.put("replays", stats.replays());
        idem.put("entries", (long) idempotency.size());
        root.put("idempotency", idem);

        Map<String, Object> busBlock = new LinkedHashMap<>();
        busBlock.put("listeners", (long) bus.listenerCount());
        busBlock.put("listenerFailures", (long) bus.listenerFailures());
        busBlock.put("byType", new LinkedHashMap<String, Object>(bus.countsByType()));
        root.put("bus", busBlock);

        Map<String, Object> providers = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Long>> entry : new TreeMap<>(metrics.snapshot()).entrySet()) {
            providers.put(entry.getKey(), new LinkedHashMap<String, Object>(new TreeMap<>(entry.getValue())));
        }
        root.put("providers", providers);

        root.put("webhooks", stats.webhooks());

        Map<String, Object> receiptBlock = new LinkedHashMap<>();
        receiptBlock.put("issued", (long) receipts.issued());
        root.put("receipts", receiptBlock);

        root.put("requests", stats.requests());
        return root;
    }

    private Map<String, Object> configDocument() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("engine", props.engine());
        root.put("routing", routing.mode().name());
        root.put("providersEnabled", props.providers().enabled());
        root.put("providersAvailable", providerFactory.availableNames());
        root.put("providerTimeoutMs", props.provider().timeoutMs());
        root.put("idempotencyWaitMs", props.idempotency().waitMs());
        root.put("minReconcileAgeMs", props.reconcile().minAgeMs());
        root.put("faultyListener", faulty.enabled());
        return root;
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
