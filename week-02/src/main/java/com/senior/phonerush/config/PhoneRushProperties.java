package com.senior.phonerush.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code phonerush.*} properties. Defaults live in {@code application.properties}; the nested records
 * only describe the shape. Unsafe or unbounded choices are validated in {@link StrategyConfig}, not here.
 *
 * @param fixture     the seeded product and its stock
 * @param reservation reservation time-to-live and the checkout strategy
 * @param expiry      the background expiry worker
 * @param admission   bounded-admission lanes
 * @param admin       the administration token (empty means admin disabled)
 * @param lab         lab-only switches
 */
@ConfigurationProperties(prefix = "phonerush")
public record PhoneRushProperties(
        Fixture fixture, Reservation reservation, Expiry expiry, Admission admission, Admin admin, Lab lab) {

    /** Seeded SKU and initial stock. */
    public record Fixture(String sku, int stock) {
    }

    /** {@code mode} is {@code atomic} (correct) or {@code unsafe} (flawed baseline, lab only). */
    public record Reservation(int ttlSeconds, String mode) {
    }

    /** The expiry worker: enabled flag, period in milliseconds and the maximum rows swept per run. */
    public record Expiry(boolean workerEnabled, long intervalMs, int batch) {
    }

    /** {@code mode} is {@code bounded} or {@code unbounded} (lab only); one {@link Lane} per class of work. */
    public record Admission(String mode, Lane checkout, Lane read) {
    }

    /** Limits of one admission lane. */
    public record Lane(int maxConcurrent, int maxQueue, long maxWaitMs) {
    }

    /** Administration token; empty disables the admin endpoints. */
    public record Admin(String token) {
    }

    /** Lab switch and the optional gap that widens the unsafe read-modify-write window. */
    public record Lab(boolean enabled, long unsafeGapMs) {
    }
}
