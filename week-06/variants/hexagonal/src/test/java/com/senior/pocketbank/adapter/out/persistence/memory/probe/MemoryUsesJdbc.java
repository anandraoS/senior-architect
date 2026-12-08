package com.senior.pocketbank.adapter.out.persistence.memory.probe;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R6b "persistence.memory does not depend
 * on persistence.jdbc": a memory adapter that delegates to a JDBC adapter (two interchangeable technologies coupled).
 */
final class MemoryUsesJdbc {

    @SuppressWarnings("unused")
    private JdbcAccountAdapter jdbcAdapter;
}
