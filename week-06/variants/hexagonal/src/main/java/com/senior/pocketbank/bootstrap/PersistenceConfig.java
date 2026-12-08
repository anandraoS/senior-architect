package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcFixtureAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcLedgerAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcTransferStoreAdapter;
import com.senior.pocketbank.adapter.out.persistence.jdbc.SchemaInitializer;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryAccountAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryFixtureAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryLedgerAdapter;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;
import com.senior.pocketbank.adapter.out.persistence.memory.MemoryTransferStoreAdapter;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Chooses the persistence adapters by the property {@code pocketbank.persistence}: swapping {@code memory} and
 * {@code jdbc} changes ONLY which of the two nested configurations is active here, never a line of the application core
 * or of the web adapter. The adapters are plain classes (no annotations); each configuration also provides the matching
 * {@link TransactionExecutor}, because the transaction mechanism must fit the adapters (a JDBC transaction manager for
 * JDBC, the shared store's lock and snapshot for memory).
 *
 * <p>The memory configuration is chosen for every value except {@code jdbc}, so an unknown value still builds the
 * context far enough for {@link StartupChecks} to refuse it with its clear message.
 */
@Configuration(proxyBeanMethods = false)
public class PersistenceConfig {

    /** The PostgreSQL adapters (active for {@code pocketbank.persistence=jdbc}). */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcPersistence {

        @Bean
        JdbcAccountAdapter jdbcAccountAdapter(DataSource dataSource) {
            return new JdbcAccountAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcTransferStoreAdapter jdbcTransferStoreAdapter(DataSource dataSource) {
            return new JdbcTransferStoreAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcLedgerAdapter jdbcLedgerAdapter(DataSource dataSource) {
            return new JdbcLedgerAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        JdbcFixtureAdapter jdbcFixtureAdapter(DataSource dataSource) {
            return new JdbcFixtureAdapter(JdbcClient.create(dataSource));
        }

        @Bean
        TransactionExecutor springTransactionExecutor(PlatformTransactionManager transactionManager) {
            return new SpringTransactionExecutor(transactionManager);
        }

        /** Applies db/schema.sql and seeds the fixture once at startup (after the startup checks passed). */
        @Bean(initMethod = "initialize")
        @DependsOn("startupChecks")
        SchemaInitializer schemaInitializer(DataSource dataSource, JdbcFixtureAdapter fixture) {
            return new SchemaInitializer(JdbcClient.create(dataSource), fixture);
        }
    }

    /** The in-process adapters (active unless {@code pocketbank.persistence=jdbc}). */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnExpression("!'${pocketbank.persistence:memory}'.equalsIgnoreCase('jdbc')")
    static class MemoryPersistence {

        @Bean
        MemoryStore memoryStore() {
            return new MemoryStore();
        }

        @Bean
        MemoryAccountAdapter memoryAccountAdapter(MemoryStore store) {
            return new MemoryAccountAdapter(store);
        }

        @Bean
        MemoryTransferStoreAdapter memoryTransferStoreAdapter(MemoryStore store) {
            return new MemoryTransferStoreAdapter(store);
        }

        @Bean
        MemoryLedgerAdapter memoryLedgerAdapter(MemoryStore store) {
            return new MemoryLedgerAdapter(store);
        }

        @Bean
        MemoryFixtureAdapter memoryFixtureAdapter(MemoryStore store) {
            return new MemoryFixtureAdapter(store);
        }

        @Bean
        TransactionExecutor memoryTransactionExecutor(MemoryStore store) {
            return new MemoryTransactionExecutor(store);
        }
    }
}
