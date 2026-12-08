package com.senior.coinledger.application.port;

import java.util.List;
import java.util.Optional;

/**
 * Port: storage of the read model (the wallet row and the history rows per member) written only by the projector.
 * Every method may throw {@link StoreException}.
 */
public interface ReadModelStore {

    /**
     * Finds the projected wallet.
     *
     * @param memberId the member id
     * @return the wallet row, or empty when nothing was projected for the member
     */
    Optional<WalletView> wallet(String memberId);

    /**
     * Lists the projected history.
     *
     * @param memberId the member id
     * @return the rows ordered by version (empty when unknown)
     */
    List<HistoryEntry> history(String memberId);

    /**
     * The last projected version of a member.
     *
     * @param memberId the member id
     * @return the version, 0 when unknown
     */
    int lastVersion(String memberId);

    /**
     * Appends one history row and updates the wallet row in ONE atomic step: the wallet balance becomes
     * {@code entry.balanceAfter()} and its last version {@code entry.version()}.
     *
     * @param memberId the member id
     * @param entry    the history row
     * @throws StoreException when a row with the same member and version already exists (the primary key is the last line
     *                        of defence: a row is never silently overwritten)
     */
    void append(String memberId, HistoryEntry entry);

    /** Removes every wallet and history row (the first step of a rebuild). */
    void clear();

    /**
     * Overwrites a wallet row balance, leaving the history untouched (lab corruption).
     *
     * @param memberId the member id
     * @param balance  the wrong balance to write
     * @return true when the member had a wallet row
     */
    boolean corrupt(String memberId, long balance);

    /** Removes everything (lab reset). */
    void reset();
}
