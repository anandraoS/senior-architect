package com.senior.pocketbank.adapter.out.persistence.memory.probe;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R8 "adapter.out.persistence depends on no
 * fault adapter, no driving adapter and not on bootstrap": a persistence adapter that holds the lab fault adapter.
 */
final class PersistenceUsesFault {

    @SuppressWarnings("unused")
    private LabFaultAdapter faults;
}
