package com.senior.pocketbank.adapter.in.web.probe;

import com.senior.pocketbank.adapter.out.persistence.jdbc.JdbcAccountAdapter;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R4 "adapter.in depends on
 * application.port.in only": a driving adapter that reaches a driven adapter directly (the classic layered shortcut).
 */
final class WebUsesPersistenceAdapter {

    @SuppressWarnings("unused")
    private JdbcAccountAdapter repository;
}
