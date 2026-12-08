package com.senior.coinledger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ProjectionWorker;
import com.senior.coinledger.application.ReconciliationService;
import com.senior.coinledger.application.SnapshotService;
import com.senior.coinledger.application.WalletCommandHandler;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Composition root (config): creates the application services as beans. The services are plain classes with constructor
 * injection and carry no Spring annotation, so the domain and the use cases can be read, and tested, without a framework; THIS
 * class is the one place that knows how they are put together. The ports ({@code EventStore}, {@code SnapshotStore},
 * {@code ReadModelStore}, {@code CheckpointStore}) come from {@link MemoryWiring} or {@link JdbcWiring}: the services never learn
 * which adapter set runs underneath.
 *
 * <p>Every constructor call sits in its own bean method, so a changed constructor of a service is a one-line change here. The
 * projection worker bean exists in BOTH modes (the lab pauses and resumes it, and in manual mode that only flips a flag); the
 * thread itself is started by {@link ProjectionWorkerLifecycle}, and only in mode {@code auto}.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceWiring {

    /**
     * Reads and writes event payloads (schema versions, upcasting).
     *
     * @return the serde
     */
    @Bean
    public EventSerde eventSerde() {
        return new EventSerde();
    }

    /**
     * The strongly consistent read path (snapshot plus tail, or a full replay).
     *
     * @param events    the event store port
     * @param snapshots the snapshot store port
     * @param serde     the serde
     * @return the query service
     */
    @Bean
    public WalletQueryService walletQueryService(EventStore events, SnapshotStore snapshots, EventSerde serde) {
        return new WalletQueryService(events, snapshots, serde);
    }

    /**
     * Decides when to snapshot and takes snapshots.
     *
     * @param snapshots the snapshot store port
     * @param query     the query service
     * @param props     the bound properties (the snapshot interval)
     * @return the snapshot service
     */
    @Bean
    public SnapshotService snapshotService(SnapshotStore snapshots, WalletQueryService query,
                                           CoinLedgerProperties props) {
        return new SnapshotService(snapshots, query, props.snapshotEvery());
    }

    /**
     * The write side: load the aggregate, decide, append.
     *
     * @param events    the event store port
     * @param serde     the serde
     * @param query     the query service
     * @param snapshots the snapshot service
     * @return the command handler
     */
    @Bean
    public WalletCommandHandler walletCommandHandler(EventStore events, EventSerde serde, WalletQueryService query,
                                                     SnapshotService snapshots) {
        return new WalletCommandHandler(events, serde, query, snapshots);
    }

    /**
     * The projector: builds the read model from the event store.
     *
     * @param events      the event store port
     * @param readModel   the read model port
     * @param checkpoints the checkpoint port
     * @param serde       the serde
     * @param props       the bound properties (the rebuild batch)
     * @return the projection service
     */
    @Bean
    public ProjectionService projectionService(EventStore events, ReadModelStore readModel, CheckpointStore checkpoints,
                                               EventSerde serde, CoinLedgerProperties props) {
        return new ProjectionService(events, readModel, checkpoints, serde, props.batch());
    }

    /**
     * The polling loop around the projector (not started here).
     *
     * @param projection the projection service
     * @param props      the bound properties (batch and poll interval)
     * @return the worker
     */
    @Bean
    public ProjectionWorker projectionWorker(ProjectionService projection, CoinLedgerProperties props) {
        return new ProjectionWorker(projection, props.batch(), props.pollMs());
    }

    /**
     * Proves that events, projection and snapshots agree.
     *
     * @param events    the event store port
     * @param readModel the read model port
     * @param snapshots the snapshot store port
     * @param serde     the serde
     * @return the reconciliation service
     */
    @Bean
    public ReconciliationService reconciliationService(EventStore events, ReadModelStore readModel,
                                                       SnapshotStore snapshots, EventSerde serde) {
        return new ReconciliationService(events, readModel, snapshots, serde);
    }
}
