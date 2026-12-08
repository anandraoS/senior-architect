package com.senior.fulfilment.config;

import org.springframework.stereotype.Component;

/**
 * Configuration: the holder of the current lab mode, shared by the lab controller (writer) and the shipment controller
 * (reader). The mode is sticky: it stays until it is set again or reset. The field is volatile, so a change made by one
 * request thread is seen by the next request on any thread. It only ever changes through {@code /lab/**}, so with the lab
 * flag off it stays {@link Mode#NORMAL}.
 */
@Component
public class LabMode {

    /** The behaviours the lab can switch between. */
    public enum Mode {
        /** Answer as specified. */
        NORMAL,
        /** Answer every shipment request 503 service_unavailable. */
        FAIL,
        /** Delay every shipment answer by {@code fulfilment.lab.slow-ms}, then answer normally. */
        SLOW,
        /** Answer normally and add {@code "estimatedDeliveryDays":2} to every shipment object (contract evolution). */
        EVOLVED;

        /**
         * Parses a mode name; exact upper-case spelling only.
         *
         * @param name text from the query string, may be null
         * @return the mode, or null when the name is not one of the four
         */
        public static Mode parse(String name) {
            for (Mode mode : values()) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return null;
        }
    }

    private volatile Mode current = Mode.NORMAL;

    /**
     * The current mode.
     *
     * @return never null
     */
    public Mode current() {
        return current;
    }

    /**
     * Sets the mode.
     *
     * @param mode the new mode, not null
     */
    public void set(Mode mode) {
        this.current = java.util.Objects.requireNonNull(mode, "mode");
    }

    /** Back to {@link Mode#NORMAL}. */
    public void reset() {
        this.current = Mode.NORMAL;
    }
}
