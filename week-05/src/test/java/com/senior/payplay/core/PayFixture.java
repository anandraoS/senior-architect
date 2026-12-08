package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.ProviderRegistry;
import org.junit.jupiter.api.function.Executable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Wires a real {@link PaymentService}, real bus, real listeners and real idempotency registry around
 * hand-written fake providers. Every test class builds its own fixture, so tests share no state.
 */
final class PayFixture {

    /** Random per JVM: tests never contain a literal secret. */
    static final String SECRET = "test-" + UUID.randomUUID() + "-" + UUID.randomUUID();

    final MutableClock clock = new MutableClock();
    final FakeProvider card = new FakeProvider("cardco", Set.of(PaymentMethod.CARD), false, 1998);
    final FakeProvider card2 = new FakeProvider("zenpay", Set.of(PaymentMethod.CARD), false, 1000);
    final FakeProvider upi = new FakeProvider("upinet", Set.of(PaymentMethod.UPI), true, 0);
    final FakeProvider wallet = new FakeProvider("walletly", Set.of(PaymentMethod.WALLET), false, 999);

    final PaymentEventBus bus = new PaymentEventBus();
    final AuditTrailListener audit = new AuditTrailListener();
    final ReceiptListener receipts = new ReceiptListener();
    final CounterListener counter = new CounterListener();
    final IdempotencyRegistry idempotency = new IdempotencyRegistry();
    final WebhookSigner signer = new WebhookSigner(SECRET);
    final FakeRouting routing;
    final PaymentService service;

    /** Providers cardco, upinet, walletly; zenpay is only registered when {@code withZenPay} is true. */
    PayFixture(boolean withZenPay, boolean failover, long waitMs, long minAgeMs) {
        List<PaymentProvider> list = withZenPay
                ? List.of(card, card2, upi, wallet)
                : List.of(card, upi, wallet);
        this.routing = new FakeRouting(list, failover);
        bus.subscribe(audit);
        bus.subscribe(receipts);
        bus.subscribe(counter);
        this.service = new PaymentService(clock, new OrderCatalog(), new ProviderRegistry(list), routing,
                idempotency, bus, signer, waitMs, minAgeMs);
        receipts.setPaymentLookup(service::findPayment);
    }

    static PayFixture standard() {
        return new PayFixture(false, false, 3000, 0);
    }

    static long amountOf(String orderId) {
        return switch (orderId) {
            case "O1" -> 99_900L;
            case "O2" -> 250_000L;
            case "O3" -> 4_950L;
            default -> 1L;
        };
    }

    PayCommand cmd(String key, String order, String method, String instrument) {
        return new PayCommand(key, order, amountOf(order), "INR", method, instrument, null, 0);
    }

    PayResult pay(String key, String order, String method, String instrument) {
        return service.pay(cmd(key, order, method, instrument));
    }

    PayResult pay(String key, String order, String method, String instrument, String hint, long waitMs) {
        return service.pay(new PayCommand(key, order, amountOf(order), "INR", method, instrument, hint, waitMs));
    }

    /** A card payment of O1 with a fresh key: the shortest way to get a SUCCEEDED payment. */
    PayResult paidCard(String key) {
        return pay(key, "O1", "CARD", "tok_card_ok_001");
    }

    String freshKey() {
        return "key-" + UUID.randomUUID();
    }

    // ------------------------------------------------------------ webhooks

    static byte[] webhookBody(String eventId, String merchantRef, String event) {
        return ("{\"eventId\":\"" + eventId + "\",\"merchantRef\":\"" + merchantRef + "\",\"event\":\"" + event + "\"}")
                .getBytes(StandardCharsets.UTF_8);
    }

    WebhookResult webhook(String provider, String eventId, String merchantRef, String event) {
        byte[] body = webhookBody(eventId, merchantRef, event);
        return service.webhook(provider, signer.sign(body), body);
    }

    WebhookResult signedRaw(String provider, String rawJson) {
        byte[] body = rawJson.getBytes(StandardCharsets.UTF_8);
        return service.webhook(provider, signer.sign(body), body);
    }

    // ------------------------------------------------------------ asserts

    static void assertError(int status, String code, Executable call) {
        PayPlayException e = assertThrows(PayPlayException.class, call);
        assertEquals(code, e.code(), "error code, message was: " + e.getMessage());
        assertEquals(status, e.httpStatus(), "http status of " + code);
    }

    long eventsOfType(String paymentId, String type) {
        return audit.trail(paymentId).stream().filter(e -> e.type().equals(type)).count();
    }

    List<String> eventTypes(String paymentId) {
        return audit.trail(paymentId).stream().map(PaymentDomainEvent::type).toList();
    }
}
