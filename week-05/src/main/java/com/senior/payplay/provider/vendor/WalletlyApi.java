package com.senior.payplay.provider.vendor;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Simulated Walletly wallet API (an adaptee). Its vocabulary: {@code debit} returning a result object or throwing
 * {@link WalletlyDownException}, {@code refund}, {@code txnState}.
 *
 * <p>NOT idempotent, on purpose: calling {@code debit} twice with the same merchant reference debits twice (the
 * gateway's own idempotency has to prevent that; the vendor ledger then shows {@code charges > uniqueMerchantRefs}).
 * Keywords ({@code wal_<keyword>_ddd}): {@code ok} approve; {@code low} decline insufficient_balance; {@code timeout}
 * sleeps 5000 ms and never records (an interrupt aborts it); {@code late} records the debit first and answers after
 * 1500 ms; {@code error} throws before recording.</p>
 */
public final class WalletlyApi {

    public static final String STATE_DEBITED = "DEBITED";
    public static final String STATE_REFUSED = "REFUSED";
    public static final String STATE_NONE = "NONE";

    static final String NAME = "walletly";
    private static final Pattern WALLET = Pattern.compile("^wal_(ok|low|timeout|late|error)_[0-9]{3}$");

    private final VendorLedger ledger = new VendorLedger("WL");
    private final VendorControl control = new VendorControl();

    WalletlyApi() {
    }

    public WalletDebitResult debit(WalletDebit debit) {
        Objects.requireNonNull(debit, "debit");
        enter();
        String keyword = VendorSupport.keyword(WALLET, debit.walletId());
        if (keyword == null) {
            return new WalletDebitResult(false, "", "invalid_wallet");
        }
        return switch (keyword) {
            case "ok" -> record(debit, true, "approved");
            case "low" -> record(debit, false, "insufficient_balance");
            case "timeout" -> timeout();
            case "late" -> late(debit);
            default -> throw new WalletlyDownException("service unavailable");
        };
    }

    public WalletRefundResult refund(String merchantRef, String refundRef, long amountMinor) {
        enter();
        return ledger.recordRefund(merchantRef, refundRef, amountMinor)
                ? new WalletRefundResult(true, "WLR-" + refundRef, "")
                : new WalletRefundResult(false, "", "unknown_charge");
    }

    /** DEBITED when at least one debit succeeded for the reference, REFUSED when only refusals exist, else NONE. */
    public String txnState(String merchantRef) {
        enter();
        return ledger.find(merchantRef)
                .map(entry -> entry.approved() ? STATE_DEBITED : STATE_REFUSED)
                .orElse(STATE_NONE);
    }

    private WalletDebitResult timeout() {
        if (!VendorSupport.sleep(VendorSupport.TIMEOUT_SLEEP_MS)) {
            throw new WalletlyDownException("call aborted"); // nothing was recorded
        }
        return new WalletDebitResult(false, "", "timeout");
    }

    private WalletDebitResult late(WalletDebit debit) {
        WalletDebitResult result = record(debit, true, "approved"); // record FIRST, sleep afterwards
        VendorSupport.sleep(VendorSupport.LATE_ANSWER_MS);
        return result;
    }

    private WalletDebitResult record(WalletDebit debit, boolean approved, String code) {
        VendorLedger.Entry entry = ledger.recordCharge(debit.merchantRef(), debit.amountMinor(), approved, code);
        return approved
                ? new WalletDebitResult(true, entry.vendorRef(), "")
                : new WalletDebitResult(false, "", code);
    }

    private void enter() {
        if (control.isDown()) {
            throw new WalletlyDownException("connection refused");
        }
        if (!control.pass()) {
            throw new WalletlyDownException("call aborted");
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
