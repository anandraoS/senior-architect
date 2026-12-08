package com.senior.payplay.api;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.ServiceStats;
import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.domain.OrderCatalog;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Payments and refunds ({@code /api/v1/payments}). A thin Controller in the GRASP sense: it parses and validates the HTTP
 * shape (headers, query, strict JSON), hands one command to the {@link PaymentFacade} (Dependency Inversion: it does not
 * know whether the refactored or the legacy engine answers) and maps the result to a status code and headers.
 *
 * <p>Status mapping of {@code POST /payments}: 201 created and final (a DECLINED payment is still 201: the resource exists
 * and the business outcome is in {@code status}), 202 created and not final (PENDING, UNKNOWN), 200 replay of an earlier
 * request with the same key (header {@code Idempotent-Replay: true}, the current state of that payment).
 */
@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private static final Set<String> PAY_FIELDS = Set.of("orderId", "amount", "currency", "method", "instrument", "provider");
    private static final Set<String> REFUND_FIELDS = Set.of("amount", "reason");
    private static final Set<String> NOT_FINAL = Set.of("CREATED", "PENDING", "UNKNOWN");

    private final PaymentFacade facade;
    private final OrderCatalog orders;
    private final BodyReader reader;
    private final ServiceStats stats;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param orders the order fixture (an unknown order on the list endpoint is a 404)
     * @param reader strict body reader
     * @param stats  counters (replays)
     * @param mapper the single web-layer mapper
     */
    public PaymentController(PaymentFacade facade, OrderCatalog orders, BodyReader reader, ServiceStats stats, JsonMapper mapper) {
        this.facade = facade;
        this.orders = orders;
        this.reader = reader;
        this.stats = stats;
        this.mapper = mapper;
    }

    /** Creates a payment (or answers a replay). Check order: media type, JSON, Idempotency-Key, waitMs, then the engine. */
    @PostMapping("/payments")
    public ResponseEntity<String> pay(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestParam(value = "waitMs", required = false) String waitMs,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), PAY_FIELDS);
        String orderId = BodyReader.requiredString(root, "orderId");
        long amount = BodyReader.requiredInteger(root, "amount");
        String currency = BodyReader.requiredString(root, "currency");
        String method = BodyReader.requiredString(root, "method");
        String instrument = BodyReader.requiredString(root, "instrument");
        String provider = BodyReader.optionalString(root, "provider");
        String idempotencyKey = checkKey(key);
        long wait = parseWait(waitMs);

        PayResult result = facade.pay(new PayCommand(idempotencyKey, orderId, amount, currency, method, instrument, provider, wait));
        PaymentView payment = result.payment();
        if (result.replayed()) {
            stats.replay();
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(payment));
        }
        int status = NOT_FINAL.contains(payment.status()) ? 202 : 201;
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .header("Location", "/api/v1/payments/" + payment.paymentId())
                .body(mapper.writeValueAsString(payment));
    }

    /** One payment. */
    @GetMapping("/payments/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        checkPaymentId(id);
        return Responses.ok(mapper, facade.get(id));
    }

    /** The payments of one order, ascending by id. */
    @GetMapping("/payments")
    public ResponseEntity<String> forOrder(@RequestParam(value = "orderId", required = false) String orderId) {
        if (orderId == null || !Limits.ORDER_ID.matcher(orderId).matches()) {
            throw ApiErrors.invalidOrderId();
        }
        if (orders.find(orderId).isEmpty()) {
            throw ApiErrors.unknownOrder();
        }
        List<PaymentView> items = facade.forOrder(orderId);
        return Responses.ok(mapper, new Responses.Items<>(items));
    }

    /** The state transitions of one payment, ascending {@code seq} from 1. */
    @GetMapping("/payments/{id}/events")
    public ResponseEntity<String> events(@PathVariable("id") String id) {
        checkPaymentId(id);
        List<PaymentEventView> items = facade.events(id);
        return Responses.ok(mapper, new Responses.PaymentEvents(id, items));
    }

    /** Refunds a payment fully or partly (201), or answers a replay (200 with {@code Idempotent-Replay: true}). */
    @PostMapping("/payments/{id}/refunds")
    public ResponseEntity<String> refund(
            @PathVariable("id") String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), REFUND_FIELDS);
        long amount = BodyReader.requiredInteger(root, "amount");
        String reason = BodyReader.requiredString(root, "reason");
        String idempotencyKey = checkKey(key);
        checkPaymentId(id);

        RefundResult result = facade.refund(new RefundCommand(idempotencyKey, id, amount, reason));
        if (result.replayed()) {
            stats.replay();
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(result.refund()));
        }
        return Responses.json(mapper, 201, result.refund());
    }

    private static String checkKey(String key) {
        if (key == null || !Limits.IDEMPOTENCY_KEY.matcher(key).matches()) {
            throw ApiErrors.invalidIdempotencyKey();
        }
        return key;
    }

    private static void checkPaymentId(String id) {
        if (id == null || !Limits.PAYMENT_ID.matcher(id).matches()) {
            throw ApiErrors.invalidPaymentId();
        }
    }

    /** {@code waitMs}: absent is 0; otherwise an integer 0..5000. */
    private static long parseWait(String waitMs) {
        if (waitMs == null) {
            return 0;
        }
        if (!Limits.SMALL_NUMBER.matcher(waitMs).matches()) {
            throw ApiErrors.invalidWait();
        }
        long value = Long.parseLong(waitMs);
        if (value > Limits.MAX_WAIT_MS) {
            throw ApiErrors.invalidWait();
        }
        return value;
    }
}
