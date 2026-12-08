package com.senior.ordertown.platform.bus;

import java.util.List;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

/**
 * Composition root (bus): the lab failure switch. It holds the name of the ONE subscriber whose deliveries are made to fail
 * ({@code none} by default). The failure is STICKY (every delivery to that subscriber throws until the switch is set to
 * {@code none} or the lab is reset) and it is thrown by the BUS before the subscriber's own code runs, so the subscriber
 * needs no test hook at all: the module code under test is the production code.
 */
@Component
public class FailureSwitch {

    /** The disarmed value. */
    public static final String NONE = "none";

    /** Every accepted value of {@code /lab/fail?listener=}. */
    public static final List<String> VALID = List.of("billing", "fulfilment", "inventory", "ordering", NONE);

    private volatile String armed = NONE;

    /**
     * The failure the bus injects. A runtime exception, so it travels like any subscriber bug and is recorded by class name.
     */
    public static final class InjectedFailureException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Creates the failure.
         *
         * @param subscriber the subscriber whose delivery fails
         */
        public InjectedFailureException(String subscriber) {
            super("injected failure for subscriber " + subscriber);
        }
    }

    /**
     * Tells whether a value may be armed.
     *
     * @param listener a candidate value, may be null
     * @return true for billing, fulfilment, inventory, ordering or none (exact spelling)
     */
    public static boolean isValid(String listener) {
        return listener != null && VALID.contains(listener);
    }

    /**
     * Arms a subscriber (or disarms with {@code none}).
     *
     * @param listener one of {@link #VALID}
     * @throws DomainException {@code INVALID invalid_request} for another value; the switch is then unchanged
     */
    public void arm(String listener) {
        if (!isValid(listener)) {
            throw new DomainException(ErrorKind.INVALID, "invalid_request",
                    "listener must be one of billing, fulfilment, inventory, ordering, none");
        }
        this.armed = listener;
    }

    /**
     * Returns the armed listener.
     *
     * @return the name, {@code none} when disarmed
     */
    public String current() {
        return armed;
    }

    /**
     * Tells whether deliveries to a subscriber must fail now.
     *
     * @param subscriberName the subscriber name
     * @return true when this subscriber is armed
     */
    public boolean isArmedFor(String subscriberName) {
        return armed.equals(subscriberName);
    }

    /**
     * Throws the injected failure when the subscriber is armed; called by the bus before the subscriber runs.
     *
     * @param subscriberName the subscriber name
     * @throws InjectedFailureException when armed for that name
     */
    void failIfArmed(String subscriberName) {
        if (isArmedFor(subscriberName)) {
            throw new InjectedFailureException(subscriberName);
        }
    }

    /** Disarms the switch (lab reset). */
    public void reset() {
        this.armed = NONE;
    }
}
