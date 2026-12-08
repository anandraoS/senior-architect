package com.senior.payplay.provider.vendor;

import java.util.Objects;

/**
 * The mode switch of one simulated vendor (UP, DOWN, SLOW with a delay). Mode and delay are published together as one
 * immutable value so a concurrent call never sees a half-applied change.
 */
final class VendorControl {

    private record Setting(VendorMode mode, long delayMs) {
    }

    private volatile Setting setting = new Setting(VendorMode.UP, 0);

    void set(VendorMode mode, long delayMs) {
        Objects.requireNonNull(mode, "mode");
        if (delayMs < 0) {
            throw new IllegalArgumentException("delayMs cannot be negative");
        }
        setting = new Setting(mode, mode == VendorMode.SLOW ? delayMs : 0);
    }

    void reset() {
        setting = new Setting(VendorMode.UP, 0);
    }

    VendorMode mode() {
        return setting.mode();
    }

    long delayMs() {
        return setting.delayMs();
    }

    boolean isDown() {
        return setting.mode() == VendorMode.DOWN;
    }

    /**
     * Applies the SLOW delay (nothing in the other modes).
     *
     * @return false when the thread was interrupted during the delay (interrupt flag restored): the caller must abort
     *         before recording anything
     */
    boolean pass() {
        Setting s = setting;
        if (s.mode() == VendorMode.SLOW && s.delayMs() > 0) {
            return VendorSupport.sleep(s.delayMs());
        }
        return true;
    }
}
