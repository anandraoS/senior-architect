package com.senior.pocketbank.adapter.out.persistence.jdbc.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R6a "persistence.jdbc does not depend on
 * persistence.memory": a JDBC adapter that borrows the memory store (two interchangeable technologies coupled).
 */
final class JdbcUsesMemory {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
