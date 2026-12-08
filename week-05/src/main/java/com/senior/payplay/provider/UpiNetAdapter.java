package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FlatFee;
import com.senior.payplay.provider.vendor.UpiCollectRequest;
import com.senior.payplay.provider.vendor.UpiNetGateway;
import com.senior.payplay.provider.vendor.UpiNetUnreachableException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for UpiNet, the asynchronous provider: the vendor answers {@code ACCEPTED} to a collect request and
 * confirms later by webhook, so a charge translates to {@code ACCEPTED_PENDING}. Status strings (PENDING, SUCCESS,
 * FAILED, UNKNOWN_REF) translate to the matching outcomes. No fee.
 */
public final class UpiNetAdapter extends AbstractProviderAdapter<UpiCollectRequest, String> {

    private static final String DECLINED_BY_PAYER = "declined_by_payer";

    private final UpiNetGateway gateway;

    public UpiNetAdapter(UpiNetGateway gateway) {
        super("upinet", new ProviderCapabilities(Set.of(PaymentMethod.UPI), true, new FlatFee(0)));
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    protected UpiCollectRequest toVendorRequest(ProviderCharge charge) {
        return new UpiCollectRequest(charge.merchantRef(), charge.amount(), charge.instrument());
    }

    @Override
    protected String callVendor(UpiCollectRequest request) {
        return gateway.collect(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, String response) {
        return switch (response) {
            case UpiNetGateway.ACCEPTED -> ProviderResult.pending(charge.merchantRef());
            case UpiNetGateway.REJECTED ->
                    ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        String response = gateway.reverse(refund.merchantRef(), refund.refundRef(), refund.amount());
        return switch (response) {
            case UpiNetGateway.REVERSED -> ProviderResult.approved(refund.refundRef());
            case UpiNetGateway.UNKNOWN_REF ->
                    ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        String response = gateway.status(merchantRef);
        return switch (response) {
            case UpiNetGateway.PENDING -> ProviderResult.pending(merchantRef);
            case UpiNetGateway.SUCCESS -> ProviderResult.approved(merchantRef);
            case UpiNetGateway.FAILED -> ProviderResult.declined(DECLINED_BY_PAYER, "The payer declined the request.");
            case UpiNetGateway.UNKNOWN_REF ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof UpiNetUnreachableException;
    }
}
