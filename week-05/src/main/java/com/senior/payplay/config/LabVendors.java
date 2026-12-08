package com.senior.payplay.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.Errors;
import com.senior.payplay.provider.vendor.VendorMode;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;

/**
 * Lab-side view of the vendor simulators, so that the web layer (which must not import {@code provider.vendor}) can list and
 * steer them without knowing their types: snapshots are handed out as plain objects that the mapper serialises.
 *
 * <p>Principle: Protected Variations. The architecture rule "api imports nothing from provider.vendor" stays true because this
 * class is the single bridge, and it lives in {@code config}, where wiring knowledge belongs.
 */
@Component
public class LabVendors {

    private static final long DEFAULT_SLOW_DELAY_MS = 500;
    private static final long MAX_DELAY_MS = 5000;
    private static final Pattern NUMBER = Pattern.compile("^[0-9]{1,5}$");

    private final VendorSimulators vendors;

    /**
     * Creates the bridge.
     *
     * @param vendors the simulators
     */
    public LabVendors(VendorSimulators vendors) {
        this.vendors = vendors;
    }

    /** All vendor snapshots, ascending by name. */
    public List<Object> snapshots() {
        return new ArrayList<Object>(vendors.snapshots());
    }

    /** Clears every vendor ledger and sets every vendor back to UP. */
    public void reset() {
        vendors.resetAll();
    }

    /**
     * Sets a vendor's mode and returns its new snapshot.
     *
     * @param name    vendor name (404 {@code unknown_provider} when unknown)
     * @param mode    UP, DOWN or SLOW (400 {@code invalid_request} otherwise)
     * @param delayMs optional delay text, only valid with SLOW, 0..5000 (SLOW without it uses 500 ms)
     * @return the snapshot after the change
     */
    public Object setMode(String name, String mode, String delayMs) {
        if (find(name) == null) {
            throw Errors.unknownProvider();
        }
        VendorMode parsed;
        try {
            parsed = VendorMode.valueOf(mode == null ? "" : mode);
        } catch (IllegalArgumentException e) {
            throw Errors.invalidRequest("mode must be UP, DOWN or SLOW");
        }
        long delay = 0;
        if (delayMs != null) {
            if (parsed != VendorMode.SLOW) {
                throw Errors.invalidRequest("delayMs is only valid with mode SLOW");
            }
            if (!NUMBER.matcher(delayMs).matches() || Long.parseLong(delayMs) > MAX_DELAY_MS) {
                throw Errors.invalidRequest("delayMs must be an integer from 0 to " + MAX_DELAY_MS);
            }
            delay = Long.parseLong(delayMs);
        } else if (parsed == VendorMode.SLOW) {
            delay = DEFAULT_SLOW_DELAY_MS;
        }
        vendors.setMode(name, parsed, delay);
        return find(name);
    }

    private VendorSnapshot find(String name) {
        for (VendorSnapshot snapshot : vendors.snapshots()) {
            if (snapshot.name().equals(name)) {
                return snapshot;
            }
        }
        return null;
    }
}
