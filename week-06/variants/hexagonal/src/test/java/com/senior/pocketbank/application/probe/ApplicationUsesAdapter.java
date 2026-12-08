package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R2 "application depends only on domain,
 * itself and java..": an application class that reaches into a persistence adapter instead of going through a port.
 */
final class ApplicationUsesAdapter {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
