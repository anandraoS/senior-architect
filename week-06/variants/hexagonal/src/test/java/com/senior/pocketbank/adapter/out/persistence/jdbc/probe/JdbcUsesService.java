package com.senior.pocketbank.adapter.out.persistence.jdbc.probe;

import com.senior.pocketbank.application.service.AuditService;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R5 "adapter.out depends on
 * application.port.out, domain, java.. and the Spring JDBC libraries only": a driven adapter that calls an application
 * service (the arrow of the hexagon pointing the wrong way).
 */
final class JdbcUsesService {

    @SuppressWarnings("unused")
    private AuditService audit;
}
