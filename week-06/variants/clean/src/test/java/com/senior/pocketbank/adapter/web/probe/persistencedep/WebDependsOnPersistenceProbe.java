package com.senior.pocketbank.adapter.web.probe.persistencedep;

import com.senior.pocketbank.adapter.persistence.memory.MemoryAccountGateway;

/**
 * PROBE, never instantiated, test-only. Violates rule R4a ("adapter.web does not depend on adapter.persistence"): a
 * controller-side class that grabs a concrete gateway and bypasses the use case.
 */
@SuppressWarnings("unused")
public final class WebDependsOnPersistenceProbe {

    private MemoryAccountGateway gateway;
}
