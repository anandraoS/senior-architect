package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.bootstrap.TransactionExecutor;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R9 "nothing outside bootstrap depends on
 * bootstrap" (and R4): a driving adapter that opens a transaction itself through the composition root's executor.
 */
final class WebUsesBootstrap {

    @SuppressWarnings("unused")
    private TransactionExecutor executor;
}
