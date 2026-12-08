package com.senior.pocketbank.adapter.out.fault.probe;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R7 "adapter.out.fault depends on no
 * persistence adapter, no driving adapter and not on bootstrap": the fault adapter that reads the memory store.
 */
final class FaultUsesPersistence {

    @SuppressWarnings("unused")
    private MemoryStore store;
}
