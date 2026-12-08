package com.senior.payplay.provider.vendor;

/**
 * Operating mode of one simulated vendor. {@code DOWN}: every call throws the vendor's own connection exception (the
 * adapter turns that into NOT_PROCESSED). {@code SLOW}: every call is delayed by the configured milliseconds first.
 */
public enum VendorMode {
    UP, DOWN, SLOW
}
