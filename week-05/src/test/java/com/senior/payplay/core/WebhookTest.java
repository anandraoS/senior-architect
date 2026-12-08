package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.senior.payplay.core.PayFixture.assertError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Webhook processing: authentication, strict shape, idempotency by event id and every "ignored" reason. */
class WebhookTest {

    private static final String REF = "PAY-000001";

    private final PayFixture f = PayFixture.standard();

    /** A PENDING UPI payment of O1 (PAY-000001). */
    private PaymentView pendingUpi() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView p = f.pay("key-upi-0000001", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", p.status());
        return p;
    }

    @Test
    void aBadOrMissingSignatureIsRejectedAndChangesNothing() {
        pendingUpi();
        byte[] body = PayFixture.webhookBody("evt-sig-000001", REF, "payment.succeeded");
        String good = f.signer.sign(body);
        String tampered = (good.charAt(0) == '0' ? "1" : "0") + good.substring(1);
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", tampered, body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", null, body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", "", body));
        assertError(401, "webhook_signature_invalid", () -> f.service.webhook("upinet", good, "{}".getBytes(StandardCharsets.UTF_8)));
        assertEquals("PENDING", f.service.get(REF).status());
        // nothing was remembered: the properly signed delivery of the same event id still applies
        assertEquals("applied", f.service.webhook("upinet", good, body).result());
    }

    @Test
    void anUnknownProviderIsNotFoundBeforeAnySignatureCheck() {
        pendingUpi();
        byte[] body = PayFixture.webhookBody("evt-unknown-001", REF, "payment.succeeded");
        assertError(404, "unknown_provider", () -> f.service.webhook("nopay", "bad", body));
        assertError(404, "unknown_provider", () -> f.service.webhook(null, f.signer.sign(body), body));
        assertError(404, "unknown_provider", () -> f.webhook("zenpay", "evt-unknown-002", REF, "payment.succeeded"));
    }

    @Test
    void aDuplicateEventIdIsAnsweredAndNotAppliedTwice() {
        pendingUpi();
        assertEquals("applied", f.webhook("upinet", "evt-dup-0000001", REF, "payment.succeeded").result());
        WebhookResult duplicate = f.webhook("upinet", "evt-dup-0000001", REF, "payment.succeeded");
        assertEquals("duplicate", duplicate.result());
        assertEquals(REF, duplicate.paymentId());
        assertEquals("SUCCEEDED", duplicate.paymentStatus());
        assertEquals(1L, f.eventsOfType(REF, "webhook.applied"));
        assertEquals(1L, f.eventsOfType(REF, "webhook.duplicate"));
        assertEquals(1, f.receipts.issued());
    }

    @Test
    void eventIdsAreRememberedPerProvider() {
        pendingUpi();
        // delivered to the wrong provider first: ignored, but that provider's memory is separate
        assertEquals("provider_mismatch", f.webhook("walletly", "evt-shared-0001", REF, "payment.succeeded").reason());
        assertEquals("applied", f.webhook("upinet", "evt-shared-0001", REF, "payment.succeeded").result());
    }

    @Test
    void aWebhookFromAnotherProviderIsIgnoredWithProviderMismatch() {
        pendingUpi();
        WebhookResult r = f.webhook("cardco", "evt-mismatch-01", REF, "payment.succeeded");
        assertEquals("ignored", r.result());
        assertEquals("provider_mismatch", r.reason());
        assertEquals("PENDING", r.paymentStatus());
        assertEquals("PENDING", f.service.get(REF).status());
        assertEquals(1L, f.eventsOfType(REF, "webhook.ignored"));
    }

    @Test
    void aSecondConfirmationIsIgnoredAsAlreadyApplied() {
        pendingUpi();
        f.webhook("upinet", "evt-first-000001", REF, "payment.succeeded");
        WebhookResult r = f.webhook("upinet", "evt-second-00001", REF, "payment.succeeded");
        assertEquals("ignored", r.result());
        assertEquals("already_applied", r.reason());
        assertEquals(1, f.service.events(REF).stream().filter(e -> e.to().equals("SUCCEEDED")).count());
    }

    @Test
    void aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition() {
        f.paidCard("key-card-0000001");
        WebhookResult r = f.webhook("cardco", "evt-late-0000001", REF, "payment.failed");
        assertEquals("ignored", r.result());
        assertEquals("illegal_transition", r.reason());
        assertEquals("SUCCEEDED", f.service.get(REF).status());
        assertEquals("SUCCEEDED", r.paymentStatus());
    }

    @Test
    void declineAndFailureEventsSetTheStatusAndTheFailureCode() {
        pendingUpi();
        assertEquals("applied", f.webhook("upinet", "evt-decline-001", REF, "payment.declined").result());
        PaymentView declined = f.service.get(REF);
        assertEquals("DECLINED", declined.status());
        assertEquals("provider_declined", declined.failureCode());

        f.upi.thenCharge(ProviderResult.pending("up-2"));
        PaymentView second = f.pay("key-upi-0000002", "O1", "UPI", "ok001@payplay").payment();
        assertEquals("applied", f.webhook("upinet", "evt-failed-0001", second.paymentId(), "payment.failed").result());
        PaymentView failed = f.service.get(second.paymentId());
        assertEquals("FAILED", failed.status());
        assertEquals("provider_failed", failed.failureCode());
    }

    @Test
    void malformedOrUnexpectedBodiesAreInvalidWebhook() {
        pendingUpi();
        String ok = "\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"";
        List<String> bodies = List.of(
                "",
                "not json",
                "[]",
                "{}",
                "{" + ok + ",\"extra\":\"x\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\"}",
                "{\"eventId\":12345678,\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"eventId\":\"evt-shape-00002\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{" + ok + "} trailing",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.refunded\"}",
                "{\"eventId\":\"short\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt shape 00001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":\"PAY-1\",\"event\":\"payment.succeeded\"}",
                "{\"eventId\":\"evt-shape-00001\",\"merchantRef\":{\"a\":\"b\"},\"event\":\"payment.succeeded\"}");
        for (String body : bodies) {
            assertError(400, "invalid_webhook", () -> f.signedRaw("upinet", body));
        }
        assertEquals("PENDING", f.service.get(REF).status());
        // a well-formed one is fine (whitespace and key order do not matter)
        assertEquals("applied", f.signedRaw("upinet",
                " { \"event\" : \"payment.succeeded\" , \"merchantRef\":\"PAY-000001\", \"eventId\":\"evt-shape-00001\" } ").result());
    }

    @Test
    void anUnknownPaymentIsNotFoundAndItsEventIdIsNotRemembered() {
        assertError(404, "payment_not_found", () -> f.webhook("upinet", "evt-early-00001", REF, "payment.succeeded"));
        pendingUpi();
        WebhookResult r = f.webhook("upinet", "evt-early-00001", REF, "payment.succeeded");
        assertEquals("applied", r.result());
        assertNull(r.reason());
    }

    @Test
    void aWebhookAfterReconciliationIsIgnoredAsAlreadyApplied() {
        pendingUpi();
        f.upi.answerStatus(REF, ProviderResult.approved("up-1"));
        f.service.reconcile();
        WebhookResult r = f.webhook("upinet", "evt-after-000001", REF, "payment.succeeded");
        assertEquals("already_applied", r.reason());
    }

    @Test
    @Timeout(60)
    void concurrentDeliveriesOfOneEventApplyExactlyOnce() throws Exception {
        pendingUpi();
        int n = 16;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<WebhookResult>> futures = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return f.webhook("upinet", "evt-race-0000001", REF, "payment.succeeded");
                }));
            }
            start.countDown();
            int applied = 0;
            int duplicates = 0;
            for (Future<WebhookResult> future : futures) {
                String result = future.get(30, TimeUnit.SECONDS).result();
                if (result.equals("applied")) {
                    applied++;
                } else if (result.equals("duplicate")) {
                    duplicates++;
                }
            }
            assertEquals(1, applied);
            assertEquals(n - 1, duplicates);
            assertEquals(1, f.receipts.issued());
        } finally {
            pool.shutdownNow();
        }
    }
}
