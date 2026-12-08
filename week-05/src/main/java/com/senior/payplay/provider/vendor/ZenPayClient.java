package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Simulated ZenPay card processor (an adaptee, the "new provider" of the add-a-provider scenario). Its vocabulary:
 * {@code pay} taking a {@link ZenPayOrder} and answering a {@link ZenPayResult}; its failure style:
 * {@link ZenPayConnectionException}. Same card grammar and behaviour as CardCo (keywords ok, decline, slow, timeout,
 * late, error) and idempotent by order number, but none of CardCo's types.
 */
public final class ZenPayClient {

    static final String NAME = "zenpay";
    private static final Pattern TOKEN = Pattern.compile("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$");
    private static final String DECLINE_REASON = "insufficient_funds";

    private final VendorLedger ledger = new VendorLedger("ZP");
    private final VendorControl control = new VendorControl();

    ZenPayClient() {
    }

    public ZenPayResult pay(ZenPayOrder order) {
        Objects.requireNonNull(order, "order");
        enter();
        String keyword = VendorSupport.keyword(TOKEN, order.payerToken());
        if (keyword == null) {
            return new ZenPayResult(ZenPayResult.REJECTED, "", "invalid_payer");
        }
        Optional<VendorLedger.Entry> existing = ledger.find(order.orderNumber());
        if (existing.isPresent()) {
            return toResult(existing.get());
        }
        return switch (keyword) {
            case "ok" -> record(order, true);
            case "decline" -> record(order, false);
            case "slow" -> slow(order);
            case "timeout" -> timeout();
            case "late" -> late(order);
            default -> throw new ZenPayConnectionException("connection reset");
        };
    }

    public ZenPayResult refund(ZenPayRefundOrder order) {
        Objects.requireNonNull(order, "order");
        enter();
        return ledger.recordRefund(order.orderNumber(), order.refundNumber(), order.amountInPaise())
                ? new ZenPayResult(ZenPayResult.REFUNDED, "ZPR-" + order.refundNumber(), "refunded")
                : new ZenPayResult(ZenPayResult.REJECTED, "", "unknown_charge");
    }

    public ZenPayResult find(String orderNumber) {
        enter();
        return ledger.find(orderNumber).map(ZenPayClient::toResult)
                .orElseGet(() -> new ZenPayResult(ZenPayResult.NOT_FOUND, "", "no_such_order"));
    }

    private ZenPayResult slow(ZenPayOrder order) {
        if (!VendorSupport.sleep(VendorSupport.SLOW_APPROVAL_MS)) {
            throw new ZenPayConnectionException("call aborted");
        }
        return record(order, true);
    }

    private ZenPayResult timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new ZenPayConnectionException("call aborted"); // nothing was recorded
        }
        return new ZenPayResult(ZenPayResult.TIMEOUT, "", "gateway_timeout");
    }

    private ZenPayResult late(ZenPayOrder order) {
        ZenPayResult result = record(order, true); // record FIRST, sleep afterwards
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS);
        return result;
    }

    private ZenPayResult record(ZenPayOrder order, boolean approved) {
        return toResult(ledger.recordChargeOnce(order.orderNumber(), order.amountInPaise(), approved,
                approved ? "approved" : DECLINE_REASON));
    }

    private static ZenPayResult toResult(VendorLedger.Entry entry) {
        return entry.approved()
                ? new ZenPayResult(ZenPayResult.PAID, entry.vendorRef(), "paid")
                : new ZenPayResult(ZenPayResult.REJECTED, "", entry.code());
    }

    private void enter() {
        if (control.isDown()) {
            throw new ZenPayConnectionException("connection refused");
        }
        if (!control.pass()) {
            throw new ZenPayConnectionException("call aborted");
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
