package com.senior.pocketbank.adapter.persistence.jdbc.probe.memorydep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;

/**
 * PROBE, never instantiated, test-only. Violates rule R4c ("adapter.persistence.jdbc does not depend on
 * adapter.persistence.memory"): one persistence adapter leaning on its alternative.
 */
@SuppressWarnings("unused")
public final class JdbcDependsOnMemoryProbe {

    private MemoryStore store;
}
