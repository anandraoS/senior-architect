package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.Optional;

/**
 * Template Method plus Adapter. The skeleton of every provider call is fixed here and is {@code final}, so no adapter
 * can skip a step or translate failures differently from its siblings (Liskov: every adapter behaves the same way
 * towards the core):
 *
 * <pre>
 *   charge:       validate -> toVendorRequest -> callVendor -> translate -> afterTranslate
 *   refund:       executeRefund            (vendor call and translation, one hook)
 *   queryStatus:  executeQuery             (vendor call and translation, one hook)
 *   any RuntimeException: connection failure -> NOT_PROCESSED provider_down (charge, refund)
 *                                              -> UNKNOWN provider_down (query: nothing may be concluded)
 *                         anything else      -> UNKNOWN provider_error
 * </pre>
 *
 * <p>A concrete adapter implements only the vendor-specific hooks. {@code Q} is the vendor's request type and {@code R}
 * its response type of the charge call; the vendor's own shapes never leave the adapter.</p>
 */
public abstract class AbstractProviderAdapter<Q, R> implements PaymentProvider {

    private final String name;
    private final ProviderCapabilities capabilities;

    protected AbstractProviderAdapter(String name, ProviderCapabilities capabilities) {
        this.name = Objects.requireNonNull(name, "name");
        this.capabilities = Objects.requireNonNull(capabilities, "capabilities");
    }

    @Override
    public final String name() {
        return name;
    }

    @Override
    public final ProviderCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public final ProviderResult charge(ProviderCharge charge) {
        Objects.requireNonNull(charge, "charge");
        Optional<ProviderResult> invalid = validate(charge);
        if (invalid.isPresent()) {
            return invalid.get();
        }
        try {
            Q request = toVendorRequest(charge);
            R response = callVendor(request);
            ProviderResult translated = translate(charge, response);
            return afterTranslate(charge, translated);
        } catch (RuntimeException e) {
            return failure(e, false);
        }
    }

    @Override
    public final ProviderResult refund(ProviderRefund refund) {
        Objects.requireNonNull(refund, "refund");
        try {
            return executeRefund(refund);
        } catch (RuntimeException e) {
            return failure(e, false);
        }
    }

    @Override
    public final ProviderResult queryStatus(String merchantRef) {
        Objects.requireNonNull(merchantRef, "merchantRef");
        try {
            return executeQuery(merchantRef);
        } catch (RuntimeException e) {
            return failure(e, true);
        }
    }

    /** Hook: reject a charge this adapter cannot serve. The default checks the declared payment methods. */
    protected Optional<ProviderResult> validate(ProviderCharge charge) {
        if (!capabilities.methods().contains(charge.method())) {
            return Optional.of(ProviderResult.notProcessed(ProviderCodes.UNSUPPORTED_METHOD,
                    ProviderCodes.MSG_UNSUPPORTED_METHOD));
        }
        return Optional.empty();
    }

    /** Hook: the gateway's charge as the vendor's own request. */
    protected abstract Q toVendorRequest(ProviderCharge charge);

    /** Hook: the one vendor call. May throw the vendor's own exceptions. */
    protected abstract R callVendor(Q request);

    /** Hook: the vendor's response as the gateway's result. */
    protected abstract ProviderResult translate(ProviderCharge charge, R response);

    /** Hook with a default: a last chance to enrich or log the translated result. */
    protected ProviderResult afterTranslate(ProviderCharge charge, ProviderResult translated) {
        return translated;
    }

    /** Hook: vendor refund call plus translation. */
    protected abstract ProviderResult executeRefund(ProviderRefund refund);

    /** Hook: vendor status call plus translation (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED = no record). */
    protected abstract ProviderResult executeQuery(String merchantRef);

    /** Hook: true when the exception is the vendor's own "cannot connect" failure (nothing was processed). */
    protected abstract boolean isConnectionFailure(RuntimeException e);

    private ProviderResult failure(RuntimeException e, boolean readOnly) {
        if (isConnectionFailure(e)) {
            return readOnly
                    ? ProviderResult.unknown(ProviderCodes.PROVIDER_DOWN, ProviderCodes.MSG_DOWN_QUERY)
                    : ProviderResult.notProcessed(ProviderCodes.PROVIDER_DOWN, ProviderCodes.MSG_DOWN);
        }
        return ProviderResult.unknown(ProviderCodes.PROVIDER_ERROR, ProviderCodes.MSG_ERROR);
    }

    @Override
    public String toString() {
        return "ProviderAdapter[" + name + "]";
    }
}
