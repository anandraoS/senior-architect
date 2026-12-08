package com.senior.payplay.domain;

/**
 * Immutable payment request with a validating Builder (the Builder pattern earns its place here because
 * six loosely typed fields would otherwise be passed positionally). {@code build()} checks the fields
 * that need no outside knowledge: required values are non-null and the amount is within 1..10000000
 * minor units. Everything that needs the order catalog or the providers is checked by the core.
 *
 * <p>Failure is a {@link PayPlayException} 400 {@code invalid_request}; messages name the field, never
 * its value (an instrument must not leak into an error text).
 */
public record PaymentRequest(String orderId, long amount, String currency, PaymentMethod method,
                             String instrument, String providerHint) {

    /** Smallest valid amount in minor units. */
    public static final long MIN_AMOUNT = 1L;
    /** Largest valid amount in minor units (INR 100000.00). */
    public static final long MAX_AMOUNT = 10_000_000L;

    public static Builder builder() {
        return new Builder();
    }

    /** Mutable collector, not thread safe; one builder per request. */
    public static final class Builder {
        private String orderId;
        private long amount;
        private String currency;
        private PaymentMethod method;
        private String instrument;
        private String providerHint;

        private Builder() {
        }

        public Builder orderId(String orderId) {
            this.orderId = orderId;
            return this;
        }

        public Builder amount(long amount) {
            this.amount = amount;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder method(PaymentMethod method) {
            this.method = method;
            return this;
        }

        public Builder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        /** Optional: the provider the caller wants; null means "let the routing decide". */
        public Builder providerHint(String providerHint) {
            this.providerHint = providerHint;
            return this;
        }

        public PaymentRequest build() {
            require(orderId != null, "orderId is required");
            require(currency != null, "currency is required");
            require(method != null, "method is required");
            require(instrument != null, "instrument is required");
            require(amount >= MIN_AMOUNT && amount <= MAX_AMOUNT,
                    "amount must be between " + MIN_AMOUNT + " and " + MAX_AMOUNT);
            return new PaymentRequest(orderId, amount, currency, method, instrument, providerHint);
        }

        private static void require(boolean ok, String message) {
            if (!ok) {
                throw new PayPlayException(400, "invalid_request", message);
            }
        }
    }
}
