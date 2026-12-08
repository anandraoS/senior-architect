package com.senior.pocketbank.usecase.probe.adapterdep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;

/**
 * PROBE, never instantiated, test-only. Violates rule R2 ("usecase depends only on entity, usecase and java.."): a use case
 * that names a concrete persistence adapter instead of a gateway interface.
 */
@SuppressWarnings("unused")
public final class UsecaseDependsOnAdapterProbe {

    private MemoryStore store;
}
