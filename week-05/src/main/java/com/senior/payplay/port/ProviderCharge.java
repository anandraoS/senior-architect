package com.senior.payplay.port;

import com.senior.payplay.domain.PaymentMethod;

/**
 * The gateway's request to charge, independent of any vendor's request shape. Built with {@link #builder()}, whose
 * {@code build()} validates (Builder pattern: an invalid charge cannot exist).
 *
 * <p>{@code toString} masks the instrument so that a log line never carries it.</p>
 */
public record ProviderCharge(String merchantRef, long amount, String currency, PaymentMethod method, String instrument) {

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String toString() {
        return "ProviderCharge[merchantRef=" + merchantRef + ", amount=" + amount + ", currency=" + currency
                + ", method=" + method + ", instrument=***]";
    }

    /** Fluent builder with a validating {@link #build()}. */
    public static final class Builder {
        private String merchantRef;
        private long amount;
        private String currency;
        private PaymentMethod method;
        private String instrument;

        private Builder() {
        }

        public Builder merchantRef(String merchantRef) {
            this.merchantRef = merchantRef;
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

        /**
         * Validates and builds.
         *
         * @throws IllegalArgumentException when a field is missing or the amount is not positive
         */
        public ProviderCharge build() {
            if (merchantRef == null || merchantRef.isBlank()) {
                throw new IllegalArgumentException("merchantRef is required");
            }
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
            if (currency == null || currency.isBlank()) {
                throw new IllegalArgumentException("currency is required");
            }
            if (method == null) {
                throw new IllegalArgumentException("method is required");
            }
            if (instrument == null || instrument.isBlank()) {
                throw new IllegalArgumentException("instrument is required");
            }
            return new ProviderCharge(merchantRef, amount, currency, method, instrument);
        }
    }
}
