package com.senior.coinledger.application;

import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Reconciliation: proves (or disproves) that the derived data agrees with the source of truth.
 *
 * <p>The events are the truth. For every member the service replays the WHOLE stream (never through a
 * snapshot, because the snapshot is one of the things being checked) and compares the result with the read
 * model and with the snapshot. A projection that is merely BEHIND the head is normal for an asynchronous
 * read model and is reported as {@code lagging}, not as a problem.
 *
 * <p>Cost: every call replays every stream, O(total events): fine for a lab, wrong for load.
 *
 * <p>A plain class: wired in the composition root, no Spring annotation.
 */
public final class ReconciliationService {

    private static final String EARNED = "PointsEarned";
    private static final String REDEEMED = "PointsRedeemed";

    private final EventStore events;
    private final ReadModelStore readModel;
    private final SnapshotStore snapshots;
    private final EventSerde serde;

    /** Creates the service over the three stores and the serde. */
    public ReconciliationService(EventStore events, ReadModelStore readModel, SnapshotStore snapshots,
                                 EventSerde serde) {
        this.events = events;
        this.readModel = readModel;
        this.snapshots = snapshots;
        this.serde = serde;
    }

    /** Checks every member that has at least one event, ordered by member id. */
    public ReconcileReport reconcile() {
        List<String> memberIds = new ArrayList<>(events.memberIds());
        Comparator<String> byNumber = Comparator.comparingLong(ReconciliationService::numericPart);
        memberIds.sort(byNumber.thenComparing(Comparator.<String>naturalOrder()));
        List<ReconcileReport.MemberReport> reports = new ArrayList<>();
        boolean consistent = true;
        for (String memberId : memberIds) {
            ReconcileReport.MemberReport report = reconcileMember(memberId);
            consistent &= report.ok();
            reports.add(report);
        }
        return new ReconcileReport(consistent, reports);
    }

    private ReconcileReport.MemberReport reconcileMember(String memberId) {
        // Read the derived data BEFORE the stream: while the projector runs concurrently the projection can
        // then only be behind the replay, never ahead of it, so a live system does not produce false alarms.
        Optional<WalletView> wallet = readModel.wallet(memberId);
        List<HistoryEntry> history = readModel.history(memberId);
        Optional<Snapshot> snapshot = snapshots.find(memberId);
        List<StoredEvent> stream = events.loadStream(memberId, 0);

        List<String> problems = new ArrayList<>();

        // Full replay; balances.get(v - 1) is the balance at version v.
        List<Long> balances = new ArrayList<>();
        WalletState state = WalletState.empty(memberId);
        for (StoredEvent stored : stream) {
            try {
                WalletEvent event = serde.toDomain(stored);
                state = state.apply(event);
                balances.add(state.balance());
            } catch (RuntimeException e) {
                problems.add("stream cannot be replayed at version " + stored.version()
                        + " (" + e.getClass().getSimpleName() + ")");
                break;
            }
        }
        int headVersion = stream.isEmpty() ? 0 : stream.get(stream.size() - 1).version();
        long replayBalance = balances.isEmpty() ? 0L : balances.get(balances.size() - 1);

        int projectionVersion = wallet.map(WalletView::lastVersion).orElse(0);
        long projectionBalance = wallet.map(WalletView::balance).orElse(0L);
        boolean lagging = projectionVersion < headVersion;

        if (projectionVersion > headVersion) {
            problems.add("projection version " + projectionVersion + " is ahead of the event store head "
                    + headVersion);
        } else if (projectionVersion == headVersion && projectionBalance != replayBalance) {
            problems.add("projection balance " + projectionBalance + " differs from the replay balance "
                    + replayBalance + " at head version " + headVersion);
        }

        checkHistory(history, projectionVersion, projectionBalance, problems);

        Integer snapshotVersion = null;
        Long snapshotBalance = null;
        if (snapshot.isPresent()) {
            snapshotVersion = snapshot.get().version();
            snapshotBalance = snapshot.get().balance();
            if (snapshotVersion > headVersion) {
                problems.add("snapshot version " + snapshotVersion + " is greater than the head version "
                        + headVersion);
            } else if (snapshotVersion < 0 || snapshotVersion > balances.size()) {
                problems.add("snapshot version " + snapshotVersion + " cannot be checked against the replay");
            } else {
                long expected = snapshotVersion == 0 ? 0L : balances.get(snapshotVersion - 1);
                if (snapshotBalance != expected) {
                    problems.add("snapshot balance " + snapshotBalance + " differs from the replay balance "
                            + expected + " at snapshot version " + snapshotVersion);
                }
            }
        }

        return new ReconcileReport.MemberReport(memberId, headVersion, replayBalance, projectionVersion,
                projectionBalance, lagging, snapshotVersion, snapshotBalance, problems.isEmpty(), problems);
    }

    /**
     * The history rows (up to the version the wallet row claims) must add up to the wallet balance. Rows
     * above that version are ignored: they can only come from a projector pass running concurrently.
     */
    private static void checkHistory(List<HistoryEntry> history, int walletVersion, long walletBalance,
                                     List<String> problems) {
        long sum = 0;
        for (HistoryEntry row : history) {
            if (row.version() > walletVersion) {
                continue;
            }
            if (EARNED.equals(row.type())) {
                sum += row.points();
            } else if (REDEEMED.equals(row.type())) {
                sum -= row.points();
            } else {
                problems.add("history row at version " + row.version() + " has an unknown type");
                return;
            }
        }
        if (sum != walletBalance) {
            problems.add("history rows add up to " + sum + " but the projection balance is " + walletBalance);
        }
    }

    /** Numeric part of an id like M12 (for ordering); ids that do not parse sort last. */
    private static long numericPart(String memberId) {
        try {
            return Long.parseLong(memberId.substring(1));
        } catch (RuntimeException e) {
            return Long.MAX_VALUE;
        }
    }
}
