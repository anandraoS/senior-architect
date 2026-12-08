package com.senior.coinledger.application;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.projectiontest.FakeEventStore;
import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the reconciliation: the events are the truth; the projection and the snapshot are checked
 * against a full replay. A projection that is merely behind is NOT a problem.
 */
class ReconciliationServicePlainTest {

    private final ProjectionRig rig = new ProjectionRig();

    private ReconcileReport.MemberReport only(ReconcileReport report) {
        assertEquals(1, report.members().size());
        return report.members().get(0);
    }

    private static boolean anyProblemContains(ReconcileReport.MemberReport member, String text) {
        return member.problems().stream().anyMatch(p -> p.contains(text));
    }

    @Test
    void anEmptyStoreIsConsistentWithNoMembers() {
        ReconcileReport report = rig.reconciliation.reconcile();

        assertTrue(report.consistent());
        assertTrue(report.members().isEmpty());
    }

    @Test
    void aFullyProjectedMemberIsOk() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals("M1", m.memberId());
        assertEquals(2, m.headVersion());
        assertEquals(70L, m.replayBalance());
        assertEquals(2, m.projectionVersion());
        assertEquals(70L, m.projectionBalance());
        assertFalse(m.lagging());
        assertNull(m.snapshotVersion());
        assertNull(m.snapshotBalance());
        assertTrue(m.ok());
        assertTrue(m.problems().isEmpty());
        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void membersAreOrderedByNumericIdThenText() {
        rig.events.putEarned("M10", 1, "A");
        rig.events.putEarned("M2", 1, "A");
        rig.events.putEarned("M1", 1, "A");

        List<ReconcileReport.MemberReport> members = rig.reconciliation.reconcile().members();

        assertEquals("M1", members.get(0).memberId());
        assertEquals("M2", members.get(1).memberId());
        assertEquals("M10", members.get(2).memberId());
    }

    @Test
    void aProjectionBehindTheHeadIsLaggingButNotAProblem() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.events.putRedeemed("M1", 30, "B");

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertTrue(m.lagging());
        assertEquals(1, m.projectionVersion());
        assertEquals(100L, m.projectionBalance());
        assertEquals(2, m.headVersion());
        assertEquals(70L, m.replayBalance());
        assertTrue(m.ok());
        assertTrue(report.consistent());
    }

    @Test
    void aMemberThatWasNeverProjectedIsLaggingWithBalanceZero() {
        rig.events.putEarned("M1", 100, "A");

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertTrue(m.lagging());
        assertEquals(0, m.projectionVersion());
        assertEquals(0L, m.projectionBalance());
        assertTrue(m.ok());
    }

    @Test
    void aCorruptedBalanceAtTheHeadIsFlaggedAndARebuildHealsIt() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.readModel.corrupt("M1", 999);

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertFalse(report.consistent());
        assertFalse(m.ok());
        assertEquals(999L, m.projectionBalance());
        assertEquals(70L, m.replayBalance());
        // the wallet row differs from the replay AND the history rows no longer add up to it
        assertEquals(2, m.problems().size());
        assertTrue(anyProblemContains(m, "differs from the replay balance"));
        assertTrue(anyProblemContains(m, "history rows add up to 70"));

        rig.projection.rebuild();

        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void aCorruptedBalanceOfALaggingProjectionIsStillCaughtByTheHistoryCheck() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.events.putRedeemed("M1", 30, "B");
        rig.readModel.corrupt("M1", 5);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertTrue(m.lagging());
        assertFalse(m.ok());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "history rows add up to 100"));
    }

    @Test
    void historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight() {
        rig.events.putEarned("M1", 100, "A");
        // a hand-made projection: right wallet balance, wrong points in the history row
        rig.readModel.append("M1", new HistoryEntry(1, "EV-000001", "PointsEarned", 40, "A",
                FakeEventStore.RECORDED_AT, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.lagging());
        assertFalse(m.ok());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "history rows add up to 40"));
    }

    @Test
    void aCorrectSnapshotIsReportedAndOk() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 2, 70));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(2, m.snapshotVersion().intValue());
        assertEquals(70L, m.snapshotBalance().longValue());
        assertTrue(m.ok());
    }

    @Test
    void anOlderCorrectSnapshotIsComparedAtItsOwnVersion() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.events.putEarned("M1", 5, "C");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 1, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(1, m.snapshotVersion().intValue());
        assertTrue(m.ok());
        assertEquals(75L, m.replayBalance());
    }

    @Test
    void aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 2, 999));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.ok());
        assertEquals(70L, m.replayBalance());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "snapshot balance 999"));

        // healing: deleting the snapshot makes the member consistent again, nothing else changes
        rig.snapshots.deleteAll();
        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void aSnapshotAboveTheHeadIsFlagged() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 7, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.ok());
        assertEquals(7, m.snapshotVersion().intValue());
        assertTrue(anyProblemContains(m, "greater than the head version"));
    }

    @Test
    void legacyEventsAreUpcastForTheReplay() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putLegacyEarned("M1", 50);
        rig.events.putLegacyRedeemed("M1", 20);
        rig.projection.step(10);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(130L, m.replayBalance());
        assertEquals(3, m.headVersion());
        assertTrue(m.ok());
    }

    @Test
    void aStreamThatCannotBeReplayedIsReportedAsAProblemInsteadOfFailingTheReport() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRaw("M1", 2, 2, "NoSuchEvent", "{\"points\":1,\"reason\":\"X\"}", "c-bad");

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertFalse(report.consistent());
        assertFalse(m.ok());
        assertTrue(anyProblemContains(m, "cannot be replayed at version 2"));
        assertEquals(100L, m.replayBalance());
    }

    @Test
    void oneBadMemberMakesTheWholeReportInconsistentButNotTheOthers() {
        rig.events.putEarned("M1", 10, "A");
        rig.events.putEarned("M2", 20, "A");
        rig.projection.step(10);
        rig.readModel.corrupt("M2", 1);

        ReconcileReport report = rig.reconciliation.reconcile();

        assertFalse(report.consistent());
        assertTrue(report.members().get(0).ok());
        assertFalse(report.members().get(1).ok());
    }
}
