package com.senior.payplay.observer;

import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Issues exactly one {@link Receipt} per payment, on the first {@code payment.state_changed} event whose
 * detail ({@code FROM->TO via TRIGGER}) has TO = SUCCEEDED. Which trigger got the payment there does not
 * matter: a provider answer, a webhook and a reconciliation all count, and a repeated or duplicate event
 * for the same payment never issues a second receipt (the receipt map is the guard, written with
 * {@code putIfAbsent}).
 *
 * <p>Amount, currency and provider are not part of the event, so the listener asks an optional lookup
 * (payment id to {@link Payment}); without a lookup the receipt carries amount 0, currency INR and
 * provider "unknown". Wire it once with {@link #setPaymentLookup(Function)}. The lookup runs on the
 * publishing thread and must not block.
 */
public final class ReceiptListener implements PaymentListener {

    private final ConcurrentHashMap<String, Receipt> receipts = new ConcurrentHashMap<>();
    private volatile Function<String, Optional<Payment>> lookup = id -> Optional.empty();

    public ReceiptListener() {
        // lookup can be wired later
    }

    public ReceiptListener(Function<String, Optional<Payment>> paymentLookup) {
        setPaymentLookup(paymentLookup);
    }

    /** Wires the source of amount, currency and provider; null restores "no lookup". */
    public void setPaymentLookup(Function<String, Optional<Payment>> paymentLookup) {
        this.lookup = paymentLookup == null ? id -> Optional.empty() : paymentLookup;
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (e.paymentId() == null || receipts.containsKey(e.paymentId())) {
            return;
        }
        // Strict parse first; the textual fallback keeps a publisher with a slightly different FROM or
        // TRIGGER spelling from silently losing receipts (the TO part is what matters).
        boolean succeeded = e.stateChange().map(c -> c.to() == PaymentStatus.SUCCEEDED)
                .orElseGet(() -> PaymentDomainEvent.PAYMENT_STATE_CHANGED.equals(e.type())
                        && e.detail() != null && e.detail().contains("->SUCCEEDED via "));
        if (!succeeded) {
            return;
        }
        Optional<Payment> payment = lookup.apply(e.paymentId());
        Receipt receipt = new Receipt(
                receiptNumber(e.paymentId()),
                e.paymentId(),
                e.orderId(),
                payment.map(Payment::amount).orElse(0L),
                payment.map(Payment::currency).orElse("INR"),
                payment.map(Payment::provider).orElse("unknown"),
                e.at());
        receipts.putIfAbsent(e.paymentId(), receipt);
    }

    public Optional<Receipt> receipt(String paymentId) {
        return paymentId == null ? Optional.empty() : Optional.ofNullable(receipts.get(paymentId));
    }

    /** Number of receipts issued so far. */
    public int issued() {
        return receipts.size();
    }

    public void clear() {
        receipts.clear();
    }

    private static String receiptNumber(String paymentId) {
        String prefix = "PAY-";
        return "RCT-" + (paymentId.startsWith(prefix) ? paymentId.substring(prefix.length()) : paymentId);
    }
}
