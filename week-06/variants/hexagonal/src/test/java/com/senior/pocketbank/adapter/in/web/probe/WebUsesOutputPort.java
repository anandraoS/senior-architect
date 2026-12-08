package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that talks to an output port, bypassing the use case.
 */
final class WebUsesOutputPort {

    @SuppressWarnings("unused")
    private LoadAccountsPort accounts;
}
