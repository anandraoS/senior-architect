package com.senior.payplay.port;

import java.util.Objects;

/**
 * What a provider answered, in the gateway's own vocabulary (Protected Variations: the core never sees a vendor's
 * response codes, status strings or exceptions).
 *
 * <p>The five outcomes carry the decision the core needs: money moved, a definitive no, accepted for asynchronous
 * confirmation, "certainly nothing happened" (safe to fail over) and "ambiguous" (never fail over: a second provider
 * could charge twice). Strings are never null: absent values are the empty string.</p>
 */
public record ProviderResult(Outcome outcome, String vendorRef, String code, String message) {

    /** The five things a provider call can end in. */
    public enum Outcome {
        /** Money moved. */
        APPROVED,
        /** A definitive business "no". */
        DECLINED,
        /** Accepted for asynchronous confirmation: the result arrives by webhook or is found by reconciliation. */
        ACCEPTED_PENDING,
        /** The provider certainly did nothing (safe to fail over). */
        NOT_PROCESSED,
        /** Ambiguous, for example a timeout: the charge may exist. */
        UNKNOWN
    }

    public ProviderResult {
        Objects.requireNonNull(outcome, "outcome");
        vendorRef = vendorRef == null ? "" : vendorRef;
        code = code == null ? "" : code;
        message = message == null ? "" : message;
    }

    public static ProviderResult approved(String vendorRef) {
        return new ProviderResult(Outcome.APPROVED, vendorRef, "approved", "Approved by the provider.");
    }

    public static ProviderResult declined(String code, String message) {
        return new ProviderResult(Outcome.DECLINED, "", code, message);
    }

    public static ProviderResult pending(String vendorRef) {
        return new ProviderResult(Outcome.ACCEPTED_PENDING, vendorRef, "accepted_pending",
                "Accepted by the provider; the confirmation is asynchronous.");
    }

    public static ProviderResult notProcessed(String code, String message) {
        return new ProviderResult(Outcome.NOT_PROCESSED, "", code, message);
    }

    public static ProviderResult unknown(String code, String message) {
        return new ProviderResult(Outcome.UNKNOWN, "", code, message);
    }
}
