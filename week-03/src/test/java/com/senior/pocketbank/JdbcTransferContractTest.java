package com.senior.pocketbank;

import java.util.EnumSet;
import java.util.Set;

import com.senior.pocketbank.domain.Strategy;

/**
 * The transfer contract against the primary adapter: PostgreSQL through {@code JdbcClient} and {@code TransactionTemplate}
 * ({@code pocketbank.persistence=jdbc}, which is also the default of the shared base context, so this class reuses that one
 * cached application context). Supports all four strategies, including the flawed lab baseline.
 */
class JdbcTransferContractTest extends TransferContractTest {

    @Override
    protected String persistenceName() {
        return "jdbc";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.allOf(Strategy.class);
    }
}
