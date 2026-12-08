package com.senior.pocketbank.application.probe;

import com.senior.pocketbank.domain.probe.CycleDomainSide;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Together with {@code CycleDomainSide} violates rule R10
 * "no cycles between the top-level packages": the application slice points at the domain slice and back.
 */
public final class CycleApplicationSide {

    @SuppressWarnings("unused")
    private CycleDomainSide other;
}
