package com.senior.payplay.port;

/**
 * The result codes and message texts that the provider layer (adapters and decorators) hands to the core.
 *
 * <p>Principle: one place per code and per message text (a constant), so an adapter, a decorator and a test can never
 * disagree about the spelling of {@code provider_timeout}. The codes travel in {@link ProviderResult#code()} and end up
 * as the payment's {@code failureCode}; the texts never contain an instrument, a class name or a stack trace.</p>
 */
public final class ProviderCodes {

    /** The provider could not be reached at all: certainly nothing was processed (safe to fail over). */
    public static final String PROVIDER_DOWN = "provider_down";
    /** The provider did not answer in time: the charge may or may not exist (never fail over). */
    public static final String PROVIDER_TIMEOUT = "provider_timeout";
    /** The provider failed in an unexpected way: ambiguous, treated as unknown. */
    public static final String PROVIDER_ERROR = "provider_error";
    /** The calling thread was interrupted while it waited for the provider. */
    public static final String PROVIDER_INTERRUPTED = "provider_interrupted";
    /** The call could not even be submitted because the provider layer was already closed. */
    public static final String PROVIDER_CLOSED = "provider_closed";
    /** A refund referred to a merchant reference the vendor never charged. */
    public static final String UNKNOWN_CHARGE = "unknown_charge";
    /** A status query found no record at the vendor. */
    public static final String NO_RECORD = "no_record";
    /** The adapter does not serve this payment method. */
    public static final String UNSUPPORTED_METHOD = "unsupported_method";
    /** The vendor refused the instrument as malformed. */
    public static final String INVALID_INSTRUMENT = "invalid_instrument";

    public static final String MSG_DOWN = "The provider could not be reached; nothing was processed.";
    public static final String MSG_DOWN_QUERY = "The provider could not be reached; its answer is not known.";
    public static final String MSG_TIMEOUT = "The provider did not answer in time; the outcome is unknown.";
    public static final String MSG_ERROR = "The provider failed in an unexpected way; the outcome is unknown.";
    public static final String MSG_INTERRUPTED = "The wait for the provider was interrupted; the outcome is unknown.";
    public static final String MSG_CLOSED = "The provider layer is shut down; nothing was processed.";
    public static final String MSG_UNKNOWN_CHARGE = "The provider has no charge for this reference.";
    public static final String MSG_NO_RECORD = "The provider has no record for this reference.";
    public static final String MSG_UNSUPPORTED_METHOD = "The provider does not serve this payment method.";
    public static final String MSG_INVALID_INSTRUMENT = "The provider refused the instrument.";

    private ProviderCodes() {
    }
}
