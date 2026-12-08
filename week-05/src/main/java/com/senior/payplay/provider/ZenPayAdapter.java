package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.ZenPayClient;
import com.senior.payplay.provider.vendor.ZenPayConnectionException;
import com.senior.payplay.provider.vendor.ZenPayOrder;
import com.senior.payplay.provider.vendor.ZenPayRefundOrder;
import com.senior.payplay.provider.vendor.ZenPayResult;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for ZenPay, the "new provider" of the add-a-provider scenario: result objects with status words
 * ({@code PAID}, {@code REJECTED}, {@code TIMEOUT}) become {@link ProviderResult}s. Cards, flat fee of 1000 minor
 * units, synchronous.
 */
public final class ZenPayAdapter extends AbstractProviderAdapter<ZenPayOrder, ZenPayResult> {

    private final ZenPayClient client;

    public ZenPayAdapter(ZenPayClient client) {
        super("zenpay", new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new FlatFee(1000)));
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    protected ZenPayOrder toVendorRequest(ProviderCharge charge) {
        return new ZenPayOrder(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected ZenPayResult callVendor(ZenPayOrder request) {
        return client.pay(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, ZenPayResult response) {
        return switch (response.status()) {
            case ZenPayResult.PAID -> ProviderResult.approved(response.receiptId());
            case ZenPayResult.TIMEOUT ->
                    ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
            case ZenPayResult.REJECTED -> "invalid_payer".equals(response.reason())
                    ? ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT)
                    : ProviderResult.declined(response.reason(), "Rejected by the payment processor.");
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        ZenPayResult result = client.refund(
                new ZenPayRefundOrder(refund.merchantRef(), refund.refundRef(), refund.amount()));
        return switch (result.status()) {
            case ZenPayResult.REFUNDED -> ProviderResult.approved(result.receiptId());
            case ZenPayResult.REJECTED -> "unknown_charge".equals(result.reason())
                    ? ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE)
                    : ProviderResult.declined(result.reason(), "Refund rejected by the payment processor.");
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        ZenPayResult result = client.find(merchantRef);
        return switch (result.status()) {
            case ZenPayResult.PAID -> ProviderResult.approved(result.receiptId());
            case ZenPayResult.REJECTED -> ProviderResult.declined(result.reason(), "Rejected by the payment processor.");
            case ZenPayResult.NOT_FOUND ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof ZenPayConnectionException;
    }
}
