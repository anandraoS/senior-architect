package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: thrown by a {@link FulfilmentPort} when the shipment cannot be created. It is
 * unchecked on purpose: the subscriber lets it propagate, the event bus records the delivery as {@code FAILED}, and the
 * lab redelivery heals the order later (eventual consistency instead of a half-failed request).
 *
 * <p>The message must never carry a secret or a response body; it names what went wrong in general words.
 */
public class FulfilmentUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what went wrong, in general words
     */
    public FulfilmentUnavailableException(String message) {
        super(message);
    }

    /**
     * Creates the exception with the underlying cause.
     *
     * @param message what went wrong, in general words
     * @param cause   the underlying failure
     */
    public FulfilmentUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
