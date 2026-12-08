package com.senior.pocketbank.domain.probe;

import com.senior.pocketbank.application.probe.CycleApplicationSide;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Together with {@link CycleApplicationSide} violates rule
 * R10 "no cycles between the top-level packages": the domain slice points at the application slice and back.
 */
public final class CycleDomainSide {

    @SuppressWarnings("unused")
    private CycleApplicationSide other;
}
