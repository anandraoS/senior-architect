package com.senior.pocketbank.adapter.persistence.memory.probe.jdbcdep;

import com.senior.pocketbank.adapter.persistence.jdbc.JdbcAccountGateway;

/**
 * PROBE, never instantiated, test-only. Violates rule R4d ("adapter.persistence.memory does not depend on
 * adapter.persistence.jdbc"): the in-memory adapter leaning on the SQL one.
 */
@SuppressWarnings("unused")
public final class MemoryDependsOnJdbcProbe {

    private JdbcAccountGateway gateway;
}
