package com.senior.payplay.core;

import com.senior.payplay.domain.PayPlayException;

/**
 * The single place of the gateway's business error codes and their message texts (brief 3.1 and 3.7).
 *
 * <p>Principle: one code, one message, one place. Messages never contain the instrument, a secret, a
 * class name or a stack trace. Codes owned by other packages ({@code illegal_transition},
 * {@code idempotency_abandoned}, {@code request_in_progress}) are not repeated here.
 */
public final class Errors {

    private Errors() {
    }

    public static PayPlayException invalidIdempotencyKey() {
        return new PayPlayException(400, "invalid_idempotency_key",
                "Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
    }

    public static PayPlayException invalidRequest(String detail) {
        return new PayPlayException(400, "invalid_request", detail);
    }

    public static PayPlayException invalidWait() {
        return new PayPlayException(400, "invalid_wait", "waitMs must be an integer from 0 to 5000");
    }

    public static PayPlayException invalidPaymentId() {
        return new PayPlayException(400, "invalid_payment_id", "payment id must look like PAY-000001");
    }

    public static PayPlayException invalidOrderId() {
        return new PayPlayException(400, "invalid_order_id", "order id must look like O1");
    }

    public static PayPlayException invalidCurrency() {
        return new PayPlayException(400, "invalid_currency", "only the currency INR is supported");
    }

    public static PayPlayException unsupportedMethod() {
        return new PayPlayException(400, "unsupported_method", "method must be one of CARD, UPI, WALLET");
    }

    public static PayPlayException invalidInstrument() {
        return new PayPlayException(400, "invalid_instrument", "the instrument is not valid for this payment method");
    }

    public static PayPlayException unsupportedProvider() {
        return new PayPlayException(400, "unsupported_provider", "the requested provider is not enabled");
    }

    public static PayPlayException invalidRefundAmount() {
        // Same text as Payment.MSG_REFUND_AMOUNT (package-private there): one code, one text.
        return new PayPlayException(400, "invalid_refund_amount", "Refund amount must be at least 1");
    }

    public static PayPlayException invalidWebhook() {
        return new PayPlayException(400, "invalid_webhook",
                "webhook body must be a JSON object with exactly eventId, merchantRef and a known event");
    }

    public static PayPlayException webhookSignatureInvalid() {
        return new PayPlayException(401, "webhook_signature_invalid", "webhook signature is missing or does not verify");
    }

    public static PayPlayException unknownOrder() {
        return new PayPlayException(404, "unknown_order", "the order does not exist");
    }

    public static PayPlayException paymentNotFound() {
        return new PayPlayException(404, "payment_not_found", "the payment does not exist");
    }

    public static PayPlayException unknownProvider() {
        return new PayPlayException(404, "unknown_provider", "the provider is not enabled");
    }

    public static PayPlayException orderAlreadyPaid() {
        return new PayPlayException(409, "order_already_paid", "another payment of this order already succeeded");
    }

    public static PayPlayException paymentInProgress() {
        return new PayPlayException(409, "payment_in_progress", "another payment of this order is still in progress");
    }

    public static PayPlayException invalidRefundState() {
        // Same text as Payment.MSG_REFUND_STATE: the service pre-checks (to spare the provider call), Payment.addRefund re-checks.
        return new PayPlayException(409, "invalid_refund_state", "Only a succeeded or partially refunded payment can be refunded");
    }

    public static PayPlayException amountMismatch() {
        return new PayPlayException(422, "amount_mismatch", "the amount does not equal the order total");
    }

    public static PayPlayException providerNotCapable() {
        return new PayPlayException(422, "provider_not_capable", "the requested provider does not support this method");
    }

    public static PayPlayException noProviderForMethod() {
        return new PayPlayException(422, "no_provider_for_method", "no enabled provider can handle this method");
    }

    public static PayPlayException idempotencyKeyReused() {
        return new PayPlayException(422, "idempotency_key_reused", "this Idempotency-Key was used with a different request");
    }

    public static PayPlayException refundExceedsCaptured() {
        // Same text as Payment.MSG_REFUND_EXCEEDS.
        return new PayPlayException(422, "refund_exceeds_captured", "Refund amount exceeds the refundable amount of the payment");
    }

    public static PayPlayException refundDeclined() {
        return new PayPlayException(422, "refund_declined", "the provider declined the refund");
    }

    public static PayPlayException providerUnavailable() {
        return new PayPlayException(502, "provider_unavailable", "the provider could not process the refund, retry later");
    }

    public static PayPlayException internalError() {
        return new PayPlayException(500, "internal_error", "internal error");
    }
}
