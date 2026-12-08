package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.port.ProviderResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ACCEPTED_PENDING, the webhook that decides it, and what waitMs does for a synchronous caller. */
class AsyncConfirmationTest {

    private static final String UPI_KEY = "key-upi-wait-01";

    private final PayFixture f = PayFixture.standard();

    /**
     * Starts a payment with the given waitMs while another thread plays the provider: it waits (bounded poll)
     * until the payment is PENDING, then delivers the signed webhook.
     */
    private PayResult payWhileProviderConfirms(String event, long waitMs) throws Exception {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<WebhookResult> confirmation = pool.submit(() -> {
                boolean pending = Waits.until(() -> {
                    List<PaymentView> payments = f.service.forOrder("O1");
                    return !payments.isEmpty() && payments.get(0).status().equals("PENDING");
                }, 5000);
                assertTrue(pending, "the payment never became PENDING");
                return f.webhook("upinet", "evt-wait-00001", "PAY-000001", event);
            });
            PayResult result = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, waitMs);
            assertEquals("applied", confirmation.get(10, TimeUnit.SECONDS).result());
            return result;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void anAcceptedPendingPaymentIsDecidedByTheWebhook() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        PaymentView pending = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay").payment();
        assertEquals("PENDING", pending.status());

        WebhookResult applied = f.webhook("upinet", "evt-confirm-01", pending.paymentId(), "payment.succeeded");
        assertEquals("applied", applied.result());
        assertEquals("SUCCEEDED", applied.paymentStatus());
        assertEquals(pending.paymentId(), applied.paymentId());
        assertEquals("SUCCEEDED", f.service.get(pending.paymentId()).status());
        assertEquals(List.of("SENT", "PROVIDER_SUCCESS"),
                f.service.events(pending.paymentId()).stream().map(e -> e.trigger()).toList());
    }

    @Test
    @Timeout(60)
    void waitMsTurnsAnAsynchronousConfirmationIntoASettledAnswer() throws Exception {
        PayResult r = payWhileProviderConfirms("payment.succeeded", 5000);
        assertTrue(r.created());
        assertEquals("SUCCEEDED", r.payment().status());
    }

    @Test
    @Timeout(60)
    void waitMsAlsoReturnsADeclineThatArrivesInTime() throws Exception {
        PayResult r = payWhileProviderConfirms("payment.declined", 5000);
        assertEquals("DECLINED", r.payment().status());
        assertEquals("provider_declined", r.payment().failureCode());
    }

    @Test
    void waitMsGivesUpAndReturnsPendingWhenNoConfirmationArrives() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        // 50 ms is a real wait here: the wait IS the behaviour under test, and it is short and bounded
        PayResult r = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, 50);
        assertTrue(r.created());
        assertEquals("PENDING", r.payment().status());
    }

    @Test
    void waitMsIsIgnoredWhenTheProviderAnswersSynchronously() {
        PayResult r = f.pay("key-card-wait-01", "O1", "CARD", "tok_card_ok_001", null, 5000);
        assertEquals("SUCCEEDED", r.payment().status());
        assertFalse(r.replayed());
    }

    @Test
    void aReplayDoesNotWaitAgain() {
        f.upi.thenCharge(ProviderResult.pending("up-1"));
        f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay");
        long started = System.nanoTime();
        PayResult replay = f.pay(UPI_KEY, "O1", "UPI", "ok001@payplay", null, 5000);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        assertTrue(replay.replayed());
        assertEquals("PENDING", replay.payment().status());
        assertTrue(elapsedMs < 4000, "a replay must answer at once, took " + elapsedMs + " ms");
    }
}
