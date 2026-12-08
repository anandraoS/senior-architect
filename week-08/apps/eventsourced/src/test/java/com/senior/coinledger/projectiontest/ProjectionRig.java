package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ReconciliationService;

/**
 * Test-local wiring of the projector and the reconciliation service over the four fakes.
 *
 * <p>ASSUMPTION about another author's class: {@link EventSerde} has a public no-argument constructor.
 * If it does not, this is the one place to adapt.
 */
public final class ProjectionRig {

    /** Rebuild batch used by the rig; small so that tests cross batch borders. */
    public static final int REBUILD_BATCH = 2;

    public final FakeEventStore events = new FakeEventStore();
    public final FakeReadModelStore readModel = new FakeReadModelStore();
    public final FakeCheckpointStore checkpoints = new FakeCheckpointStore();
    public final FakeSnapshotStore snapshots = new FakeSnapshotStore();
    public final EventSerde serde = new EventSerde();
    public final ProjectionService projection =
            new ProjectionService(events, readModel, checkpoints, serde, REBUILD_BATCH);
    public final ReconciliationService reconciliation =
            new ReconciliationService(events, readModel, snapshots, serde);
}
