package com.senior.payplay.core;

import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.provider.ProviderRegistry;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Processes the simulated provider callbacks (brief 3.1, "Webhook processing").
 *
 * <p>Principles: authenticate first (constant-time HMAC), validate the shape strictly, make the callback
 * idempotent by event id, and answer 2xx for everything that is authentic but not applicable so that a
 * provider stops retrying; the audit event {@code webhook.ignored} records why nothing happened.
 *
 * <p>Known defect 3: the remembered event ids are an unbounded in-memory set per provider, and a replayed
 * event with a fresh id is not detected at all (no timestamp or replay window).
 */
final class WebhookProcessor {

    private static final String PROPERTY_EVENT_ID = "eventId";
    private static final String PROPERTY_MERCHANT_REF = "merchantRef";
    private static final String PROPERTY_EVENT = "event";

    private final ProviderRegistry providers;
    private final PaymentStore store;
    private final Transitions transitions;
    private final WebhookSigner signer;
    /** provider name -> event ids already processed (the replay defence). */
    private final ConcurrentHashMap<String, Set<String>> seenEventIds = new ConcurrentHashMap<>();

    WebhookProcessor(ProviderRegistry providers, PaymentStore store, Transitions transitions, WebhookSigner signer) {
        this.providers = providers;
        this.store = store;
        this.transitions = transitions;
        this.signer = signer;
    }

    WebhookResult process(String providerName, String signature, byte[] rawBody) {
        if (providerName == null || providers.find(providerName).isEmpty()) {
            throw Errors.unknownProvider();
        }
        byte[] body = rawBody == null ? new byte[0] : rawBody;
        if (signature == null || signature.isEmpty() || !signer.verify(body, signature)) {
            throw Errors.webhookSignatureInvalid();
        }
        Map<String, String> fields = parse(body);
        String eventId = fields.get(PROPERTY_EVENT_ID);
        String merchantRef = fields.get(PROPERTY_MERCHANT_REF);
        String event = fields.get(PROPERTY_EVENT);
        PaymentTrigger trigger = triggerOf(event);
        PaymentStatus target = targetOf(event);
        if (!RequestValidation.matches(RequestValidation.EVENT_ID, eventId)
                || !RequestValidation.matches(RequestValidation.PAYMENT_ID, merchantRef)) {
            throw Errors.invalidWebhook();
        }

        Payment payment = store.find(merchantRef).orElseThrow(Errors::paymentNotFound);

        // Set.add is atomic: of two concurrent deliveries of one event id exactly one proceeds.
        Set<String> seen = seenEventIds.computeIfAbsent(providerName, k -> ConcurrentHashMap.newKeySet());
        if (!seen.add(eventId)) {
            transitions.publish("webhook.duplicate", payment, "eventId=" + eventId);
            return new WebhookResult("duplicate", payment.id(), payment.status().name(), null);
        }
        if (!providerName.equals(payment.provider())) {
            return ignored(payment, eventId, "provider_mismatch");
        }
        if (payment.status() == target) {
            return ignored(payment, eventId, "already_applied");
        }
        String failureCode = switch (trigger) {
            case PROVIDER_DECLINE -> "provider_declined";
            case PROVIDER_FAILURE -> "provider_failed";
            default -> null;
        };
        Transitions.Change change;
        try {
            change = transitions.apply(payment, trigger, "webhook " + eventId, failureCode);
        } catch (IllegalTransitionException e) {
            // Two different events may race; re-read before deciding which kind of "ignored" this is.
            return ignored(payment, eventId, payment.status() == target ? "already_applied" : "illegal_transition");
        }
        transitions.publish("webhook.applied", payment, "eventId=" + eventId + " " + change.detail());
        return new WebhookResult("applied", payment.id(), change.to().name(), null);
    }

    private WebhookResult ignored(Payment payment, String eventId, String reason) {
        transitions.publish("webhook.ignored", payment, "eventId=" + eventId + " reason=" + reason);
        return new WebhookResult("ignored", payment.id(), payment.status().name(), reason);
    }

    /** Strict parse: exactly the three string properties, nothing else. */
    private static Map<String, String> parse(byte[] body) {
        Map<String, String> fields;
        try {
            fields = StrictJson.parseStringObject(body);
        } catch (IllegalArgumentException e) {
            throw Errors.invalidWebhook();
        }
        if (fields.size() != 3 || !fields.containsKey(PROPERTY_EVENT_ID)
                || !fields.containsKey(PROPERTY_MERCHANT_REF) || !fields.containsKey(PROPERTY_EVENT)) {
            throw Errors.invalidWebhook();
        }
        return fields;
    }

    private static PaymentTrigger triggerOf(String event) {
        return switch (event) {
            case "payment.succeeded" -> PaymentTrigger.PROVIDER_SUCCESS;
            case "payment.declined" -> PaymentTrigger.PROVIDER_DECLINE;
            case "payment.failed" -> PaymentTrigger.PROVIDER_FAILURE;
            default -> throw Errors.invalidWebhook();
        };
    }

    private static PaymentStatus targetOf(String event) {
        return switch (event) {
            case "payment.succeeded" -> PaymentStatus.SUCCEEDED;
            case "payment.declined" -> PaymentStatus.DECLINED;
            default -> PaymentStatus.FAILED;
        };
    }

    void clear() {
        seenEventIds.clear();
    }
}
