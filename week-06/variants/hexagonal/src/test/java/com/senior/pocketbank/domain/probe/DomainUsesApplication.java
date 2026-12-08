package com.senior.pocketbank.domain.probe;

import com.senior.pocketbank.application.service.TransferMoneyService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R1 "domain depends only on java.. and the
 * domain itself": a domain class that holds an application service.
 */
final class DomainUsesApplication {

    @SuppressWarnings("unused")
    private TransferMoneyService service;
}
