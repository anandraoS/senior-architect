package com.senior.coinledger.application;

import java.util.List;

/**
 * Result type of {@link ReconciliationService#reconcile()}: the write side (events) checked against the
 * read side (projection) and the optimisation (snapshot), member by member.
 *
 * @param consistent true when every member is {@code ok}
 * @param members    one entry per member that has events, ordered by member id
 */
public record ReconcileReport(boolean consistent, List<MemberReport> members) {

    /** Defensive copy so the report is immutable. */
    public ReconcileReport {
        members = List.copyOf(members);
    }

    /**
     * Findings for ONE member.
     *
     * @param memberId          member id
     * @param headVersion       number of events in the stream (full replay)
     * @param replayBalance     balance from a FULL replay of the stream, never through a snapshot
     * @param projectionVersion last version the read model has applied (0 when none)
     * @param projectionBalance read model wallet balance (0 when none)
     * @param lagging           the projection is behind the head; this is NOT a problem
     * @param snapshotVersion   version of the stored snapshot, or null when there is none
     * @param snapshotBalance   balance of the stored snapshot, or null when there is none
     * @param ok                true when {@code problems} is empty
     * @param problems          one text per finding
     */
    public record MemberReport(String memberId, int headVersion, long replayBalance,
                               int projectionVersion, long projectionBalance, boolean lagging,
                               Integer snapshotVersion, Long snapshotBalance,
                               boolean ok, List<String> problems) {

        /** Defensive copy so the entry is immutable. */
        public MemberReport {
            problems = List.copyOf(problems);
        }
    }
}
