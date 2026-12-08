package com.senior.pocketbank.adapter.out.fault.probe;

import com.senior.pocketbank.bootstrap.UseCaseConfig;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R9 "nothing outside bootstrap depends on
 * bootstrap" (and R7): an adapter that depends on the composition root.
 */
final class FaultUsesBootstrap {

    @SuppressWarnings("unused")
    private UseCaseConfig config;
}
