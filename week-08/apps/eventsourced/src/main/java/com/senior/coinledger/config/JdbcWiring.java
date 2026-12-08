package com.senior.coinledger.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.adapter.jdbc.JdbcCheckpointStore;
import com.senior.coinledger.adapter.jdbc.JdbcEventStore;
import com.senior.coinledger.adapter.jdbc.JdbcReadModelStore;
import com.senior.coinledger.adapter.jdbc.JdbcSchema;
import com.senior.coinledger.adapter.jdbc.JdbcSnapshotStore;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.SnapshotStore;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Composition root (config): the PostgreSQL adapter set, created ONLY when {@code coinledger.storage=jdbc}. In memory mode no
 * {@code DataSource} exists at all: the DataSource auto-configuration is excluded on the application class and the pool is built
 * here, by hand, from the typed properties.
 *
 * <ul>
 *   <li>The pool: HikariCP, at most 10 connections, {@code connectionTimeout} 3000 ms, so a database that is down fails the
 *       start fast instead of hanging. The URL and the user come from {@code coinledger.db.*}; the password only from the
 *       environment variable {@code CL_DB_PASSWORD} (through {@code coinledger.db.password}). It is handed to the pool and
 *       nowhere else: never logged, never part of a message.</li>
 *   <li>ONE {@code DataSource} feeds both the {@code JdbcClient} and the {@code TransactionTemplate}
 *       ({@code DataSourceTransactionManager}), so a transaction opened by the template is the one the client's statements run
 *       in.</li>
 *   <li>The schema script ({@code JdbcSchema}, idempotent) runs once at startup, before any adapter exists.</li>
 * </ul>
 *
 * <p>Each adapter constructor call sits in ONE private factory method, so a different constructor shape is a one-line change.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "coinledger.storage", havingValue = "jdbc")
public class JdbcWiring {

    private static final int MAX_POOL_SIZE = 10;
    private static final long CONNECTION_TIMEOUT_MS = 3000L;

    /**
     * The connection pool.
     *
     * @param props the bound properties (URL, user, password)
     * @return the pool; it connects at creation, so an unreachable database refuses the start
     */
    @Bean(destroyMethod = "close")
    public HikariDataSource coinLedgerDataSource(CoinLedgerProperties props) {
        CoinLedgerProperties.Db db = props.db();
        HikariConfig config = new HikariConfig();
        config.setPoolName("coinledger");
        config.setJdbcUrl(db.url());
        config.setUsername(db.user());
        config.setPassword(db.password());
        config.setMaximumPoolSize(MAX_POOL_SIZE);
        config.setConnectionTimeout(CONNECTION_TIMEOUT_MS);
        return new HikariDataSource(config);
    }

    /**
     * The JDBC client over the pool.
     *
     * @param dataSource the pool
     * @return the client
     */
    @Bean
    public JdbcClient coinLedgerJdbcClient(DataSource dataSource) {
        return JdbcClient.create(dataSource);
    }

    /**
     * The transaction template over the SAME pool.
     *
     * @param dataSource the pool
     * @return the template
     */
    @Bean
    public TransactionTemplate coinLedgerTransactions(DataSource dataSource) {
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    /**
     * Applies the idempotent schema script (the bean's {@code afterPropertiesSet} runs it once, at startup).
     *
     * @param jdbc the JDBC client
     * @return the schema applier
     */
    @Bean
    public JdbcSchema jdbcSchema(JdbcClient jdbc) {
        return newSchema(jdbc);
    }

    /**
     * The PostgreSQL event store.
     *
     * @param jdbc         the JDBC client
     * @param transactions the transaction template
     * @param clock        the time source for {@code recordedAt}
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public EventStore eventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        return newEventStore(jdbc, transactions, clock);
    }

    /**
     * The PostgreSQL snapshot store.
     *
     * @param jdbc the JDBC client
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public SnapshotStore snapshotStore(JdbcClient jdbc) {
        return newSnapshotStore(jdbc);
    }

    /**
     * The PostgreSQL read model store.
     *
     * @param jdbc         the JDBC client
     * @param transactions the transaction template
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public ReadModelStore readModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return newReadModelStore(jdbc, transactions);
    }

    /**
     * The PostgreSQL checkpoint store.
     *
     * @param jdbc the JDBC client
     * @return the store
     */
    @Bean
    @DependsOn("jdbcSchema")
    public CheckpointStore checkpointStore(JdbcClient jdbc) {
        return newCheckpointStore(jdbc);
    }

    private static JdbcSchema newSchema(JdbcClient jdbc) {
        return new JdbcSchema(jdbc);
    }

    private static EventStore newEventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        return new JdbcEventStore(jdbc, transactions, clock);
    }

    private static SnapshotStore newSnapshotStore(JdbcClient jdbc) {
        return new JdbcSnapshotStore(jdbc);
    }

    private static ReadModelStore newReadModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcReadModelStore(jdbc, transactions);
    }

    private static CheckpointStore newCheckpointStore(JdbcClient jdbc) {
        return new JdbcCheckpointStore(jdbc);
    }
}
