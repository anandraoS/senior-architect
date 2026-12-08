package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.PercentFee;
import com.senior.payplay.provider.vendor.WalletDebit;
import com.senior.payplay.provider.vendor.WalletDebitResult;
import com.senior.payplay.provider.vendor.WalletRefundResult;
import com.senior.payplay.provider.vendor.WalletlyApi;
import com.senior.payplay.provider.vendor.WalletlyDownException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for Walletly: a result object or a {@link WalletlyDownException} becomes a {@link ProviderResult}. Walletly
 * is NOT idempotent, so this adapter cannot (and must not pretend to) deduplicate: the gateway's own idempotency has to
 * guarantee one call per payment. Synchronous, 1 percent fee.
 */
public final class WalletlyAdapter extends AbstractProviderAdapter<WalletDebit, WalletDebitResult> {

    private static final String TIMEOUT_CODE = "timeout";

    private final WalletlyApi api;

    public WalletlyAdapter(WalletlyApi api) {
        super("walletly", new ProviderCapabilities(Set.of(PaymentMethod.WALLET), false, new PercentFee(100)));
        this.api = Objects.requireNonNull(api, "api");
    }

    @Override
    protected WalletDebit toVendorRequest(ProviderCharge charge) {
        return new WalletDebit(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected WalletDebitResult callVendor(WalletDebit request) {
        return api.debit(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, WalletDebitResult response) {
        if (response.ok()) {
            return ProviderResult.approved(response.txnId());
        }
        if (TIMEOUT_CODE.equals(response.errorCode())) {
            return ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
        }
        if ("invalid_wallet".equals(response.errorCode())) {
            return ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
        }
        return ProviderResult.declined(response.errorCode(), "Declined by the wallet.");
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        WalletRefundResult result = api.refund(refund.merchantRef(), refund.refundRef(), refund.amount());
        if (result.done()) {
            return ProviderResult.approved(result.refundTxnId());
        }
        if ("unknown_charge".equals(result.errorCode())) {
            return ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
        }
        return ProviderResult.declined(result.errorCode(), "Refund declined by the wallet.");
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        String state = api.txnState(merchantRef);
        return switch (state) {
            case WalletlyApi.STATE_DEBITED -> ProviderResult.approved(merchantRef);
            case WalletlyApi.STATE_REFUSED -> ProviderResult.declined("refused", "Declined by the wallet.");
            case WalletlyApi.STATE_NONE ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof WalletlyDownException;
    }
}
