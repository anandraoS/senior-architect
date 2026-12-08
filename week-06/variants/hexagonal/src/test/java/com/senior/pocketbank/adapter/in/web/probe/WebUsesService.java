package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.application.service.TransferMoneyService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that holds the concrete application service instead of the input port.
 */
final class WebUsesService {

    @SuppressWarnings("unused")
    private TransferMoneyService service;
}
