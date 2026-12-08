package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.PercentFee;
import com.senior.payplay.provider.vendor.CardCoClient;
import com.senior.payplay.provider.vendor.CardCoRefundRequest;
import com.senior.payplay.provider.vendor.CardCoRequest;
import com.senior.payplay.provider.vendor.CardCoResponse;
import com.senior.payplay.provider.vendor.CardCoUnavailableException;

import java.util.Objects;
import java.util.Set;

/**
 * Adapter for CardCo: translates the gateway's charge into CardCo's request and CardCo's two character response codes
 * ({@code 00}, {@code 51}, {@code 25}, {@code 91}) into {@link ProviderResult}s. Synchronous, 2 percent fee.
 */
public final class CardCoAdapter extends AbstractProviderAdapter<CardCoRequest, CardCoResponse> {

    private final CardCoClient client;

    public CardCoAdapter(CardCoClient client) {
        super("cardco", new ProviderCapabilities(Set.of(PaymentMethod.CARD), false, new PercentFee(200)));
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    protected CardCoRequest toVendorRequest(ProviderCharge charge) {
        return new CardCoRequest(charge.merchantRef(), charge.amount(), charge.currency(), charge.instrument());
    }

    @Override
    protected CardCoResponse callVendor(CardCoRequest request) {
        return client.authorizeAndCapture(request);
    }

    @Override
    protected ProviderResult translate(ProviderCharge charge, CardCoResponse response) {
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.ISSUER_TIMEOUT ->
                    ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
            case CardCoResponse.INVALID_CARD ->
                    ProviderResult.declined(ProviderCodes.INVALID_INSTRUMENT, ProviderCodes.MSG_INVALID_INSTRUMENT);
            default -> ProviderResult.declined(response.reason(), "Declined by the card processor.");
        };
    }

    @Override
    protected ProviderResult executeRefund(ProviderRefund refund) {
        CardCoResponse response = client.refund(
                new CardCoRefundRequest(refund.merchantRef(), refund.refundRef(), refund.amount()));
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.UNKNOWN_TRANSACTION ->
                    ProviderResult.declined(ProviderCodes.UNKNOWN_CHARGE, ProviderCodes.MSG_UNKNOWN_CHARGE);
            default -> ProviderResult.declined(response.reason(), "Refund declined by the card processor.");
        };
    }

    @Override
    protected ProviderResult executeQuery(String merchantRef) {
        CardCoResponse response = client.lookup(merchantRef);
        return switch (response.code()) {
            case CardCoResponse.APPROVED -> ProviderResult.approved(response.authId());
            case CardCoResponse.DECLINED -> ProviderResult.declined(response.reason(), "Declined by the card processor.");
            case CardCoResponse.UNKNOWN_TRANSACTION ->
                    ProviderResult.notProcessed(ProviderCodes.NO_RECORD, ProviderCodes.MSG_NO_RECORD);
            default -> ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
        };
    }

    @Override
    protected boolean isConnectionFailure(RuntimeException e) {
        return e instanceof CardCoUnavailableException;
    }
}
