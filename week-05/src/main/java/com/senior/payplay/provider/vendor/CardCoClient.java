package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Simulated CardCo card processor (an adaptee). Its vocabulary: {@code authorizeAndCapture} answering a two character
 * code, {@code lookup} by reference, {@code refund}; its failure style: {@link CardCoUnavailableException}.
 *
 * <p>Behaviour by token keyword ({@code tok_card_<keyword>_ddd}): {@code ok} approve; {@code decline} code 51 with
 * reason insufficient_funds; {@code slow} approve after 300 ms; {@code timeout} sleep 5000 ms and NEVER record a charge
 * (an interrupt aborts it); {@code late} RECORD the approved charge at once and answer after 1500 ms, so a gateway
 * timeout leaves a real charge at the vendor; {@code error} throw before recording. Idempotent by reference.</p>
 */
public final class CardCoClient {

    static final String NAME = "cardco";
    private static final Pattern TOKEN = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");
    private static final String DECLINE_REASON = "insufficient_funds";

    private final VendorLedger ledger = new VendorLedger("CC");
    private final VendorControl control = new VendorControl();

    CardCoClient() {
    }

    public CardCoResponse authorizeAndCapture(CardCoRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        String keyword = VendorSupport.keyword(TOKEN, request.cardToken());
        if (keyword == null) {
            return new CardCoResponse(CardCoResponse.INVALID_CARD, "", "invalid_card");
        }
        Optional<VendorLedger.Entry> existing = ledger.find(request.reference());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        return switch (keyword) {
            case "ok" -> record(request, true);
            case "decline" -> record(request, false);
            case "slow" -> slow(request);
            case "timeout" -> timeout();
            case "late" -> late(request);
            default -> throw new CardCoUnavailableException("connection reset");
        };
    }

    public CardCoResponse refund(CardCoRefundRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        boolean done = ledger.recordRefund(request.reference(), request.refundId(), request.amountMinor());
        return done
                ? new CardCoResponse(CardCoResponse.APPROVED, request.refundId(), "refunded")
                : new CardCoResponse(CardCoResponse.UNKNOWN_TRANSACTION, "", "unknown_charge");
    }

    public CardCoResponse lookup(String reference) {
        enter();
        return ledger.find(reference).map(CardCoClient::toResponse)
                .orElseGet(() -> new CardCoResponse(CardCoResponse.UNKNOWN_TRANSACTION, "", "no_such_transaction"));
    }

    private CardCoResponse slow(CardCoRequest request) {
        if (!VendorSupport.sleep(VendorSupport.SLOW_APPROVAL_MS)) {
            throw new CardCoUnavailableException("call aborted");
        }
        return record(request, true);
    }

    private CardCoResponse timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new CardCoUnavailableException("call aborted"); // nothing was recorded
        }
        return new CardCoResponse(CardCoResponse.ISSUER_TIMEOUT, "", "issuer_timeout");
    }

    private CardCoResponse late(CardCoRequest request) {
        // Record FIRST, sleep afterwards: if the caller gives up and interrupts us, the charge exists anyway.
        CardCoResponse response = record(request, true);
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS); // interrupt flag restored by sleep; the answer is still returned
        return response;
    }

    private CardCoResponse record(CardCoRequest request, boolean approved) {
        VendorLedger.Entry entry = ledger.recordChargeOnce(request.reference(), request.amountMinor(), approved,
                approved ? "approved" : DECLINE_REASON);
        return toResponse(entry);
    }

    private static CardCoResponse toResponse(VendorLedger.Entry entry) {
        return entry.approved()
                ? new CardCoResponse(CardCoResponse.APPROVED, entry.vendorRef(), "approved")
                : new CardCoResponse(CardCoResponse.DECLINED, "", entry.code());
    }

    private void enter() {
        if (control.isDown()) {
            throw new CardCoUnavailableException("connection refused");
        }
        if (!control.pass()) {
            throw new CardCoUnavailableException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        ledger.reset();
    }
}
