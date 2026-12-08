package com.senior.coinledger.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Composition root (config): typed view of the {@code coinledger.*} properties. Defaults live in
 * {@code application.properties}; the records only describe the shape, and every range and cross-field rule is enforced by
 * {@link StartupChecks} BEFORE any bean is created. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * <p>The database password is bound here (from the environment variable {@code CL_DB_PASSWORD} through
 * {@code coinledger.db.password}) and must never leave this object: {@link Db#toString()} hides it, so no log line or exception
 * message that prints the properties can leak it.
 *
 * @param storage    {@code memory} or {@code jdbc}
 * @param projection the projector settings
 * @param snapshot   the snapshot settings
 * @param lab        the lab switch
 * @param db         the database settings (used only in storage mode jdbc)
 */
@ConfigurationProperties("coinledger")
public record CoinLedgerProperties(String storage, Projection projection, Snapshot snapshot, Lab lab, Db db) {

    /**
     * The projector settings.
     *
     * @param mode   {@code auto} (a worker thread polls) or {@code manual} (only the lab step endpoint projects)
     * @param pollMs the worker's pause between passes, 10..5000
     * @param batch  events per pass and per rebuild batch, 1..1000
     */
    public record Projection(String mode, int pollMs, int batch) {
    }

    /**
     * The snapshot settings.
     *
     * @param every a snapshot is saved when the version is a multiple of this value; 0 turns snapshots off; 0..1000
     */
    public record Snapshot(int every) {
    }

    /**
     * The lab switch.
     *
     * @param enabled true exposes {@code /lab/**} (guarded, loopback only)
     */
    public record Lab(boolean enabled) {
    }

    /**
     * The database settings.
     *
     * @param url      the JDBC URL (loopback only, no credentials in it)
     * @param user     the database user
     * @param password the database password, from the environment only
     */
    public record Db(String url, String user, String password) {

        /**
         * Describes the settings without the password.
         *
         * @return a text that never contains the password
         */
        @Override
        public String toString() {
            return "Db[url=" + url + ", user=" + user + ", password=<hidden>]";
        }
    }

    /**
     * Returns the storage mode for reporting and wiring.
     *
     * @return the configured mode, {@code memory} when absent
     */
    public String storageMode() {
        return storage == null ? "memory" : storage;
    }

    /**
     * Returns the projection mode.
     *
     * @return the configured mode, {@code auto} when absent
     */
    public String projectionMode() {
        return projection == null || projection.mode() == null ? "auto" : projection.mode();
    }

    /**
     * Returns the worker poll interval.
     *
     * @return milliseconds, 100 when absent
     */
    public int pollMs() {
        return projection == null || projection.pollMs() == 0 ? 100 : projection.pollMs();
    }

    /**
     * Returns the batch size.
     *
     * @return events per pass, 100 when absent
     */
    public int batch() {
        return projection == null || projection.batch() == 0 ? 100 : projection.batch();
    }

    /**
     * Returns the snapshot interval.
     *
     * @return the interval, 0 (off) when absent; the shipped default in {@code application.properties} is 5
     */
    public int snapshotEvery() {
        return snapshot == null ? 0 : snapshot.every();
    }

    /**
     * Tells whether the lab endpoints are on.
     *
     * @return false when the lab block is absent
     */
    public boolean labEnabled() {
        return lab != null && lab.enabled();
    }
}
