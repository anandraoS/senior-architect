package com.senior.coinledger.config;

import java.time.Clock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.coinledger.adapter.memory.InMemoryCheckpointStore;
import com.senior.coinledger.adapter.memory.InMemoryEventStore;
import com.senior.coinledger.adapter.memory.InMemoryReadModelStore;
import com.senior.coinledger.adapter.memory.InMemorySnapshotStore;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Composition root (config): the in-memory adapter set, the DEFAULT ({@code coinledger.storage=memory}, also when the property
 * is absent). Exactly one adapter set exists in either mode; the set that is not chosen is never even instantiated. No
 * {@code DataSource} exists in this mode: the DataSource auto-configuration is excluded on the application class and the pool is
 * built by hand in {@link JdbcWiring}.
 *
 * <p>ASSUMED constructor shapes (author E2): {@code InMemoryEventStore(Clock)} and no-argument constructors for the other
 * three. Each constructor call sits in ONE private factory method, so a different shape is a one-line change.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "coinledger.storage", havingValue = "memory", matchIfMissing = true)
public class MemoryWiring {

    /**
     * The in-memory event store.
     *
     * @param clock the time source for {@code recordedAt}
     * @return the store
     */
    @Bean
    public EventStore eventStore(Clock clock) {
        return newEventStore(clock);
    }

    /**
     * The in-memory snapshot store.
     *
     * @return the store
     */
    @Bean
    public SnapshotStore snapshotStore() {
        return newSnapshotStore();
    }

    /**
     * The in-memory read model store.
     *
     * @return the store
     */
    @Bean
    public ReadModelStore readModelStore() {
        return newReadModelStore();
    }

    /**
     * The in-memory checkpoint store.
     *
     * @return the store
     */
    @Bean
    public CheckpointStore checkpointStore() {
        return newCheckpointStore();
    }

    private static EventStore newEventStore(Clock clock) {
        return new InMemoryEventStore(clock);
    }

    private static SnapshotStore newSnapshotStore() {
        return new InMemorySnapshotStore();
    }

    private static ReadModelStore newReadModelStore() {
        return new InMemoryReadModelStore();
    }

    private static CheckpointStore newCheckpointStore() {
        return new InMemoryCheckpointStore();
    }
}
