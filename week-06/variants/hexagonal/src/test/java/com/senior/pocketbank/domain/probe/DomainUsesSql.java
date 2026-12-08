package com.senior.pocketbank.domain.probe;

import java.sql.Connection;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R3 "domain and application have no
 * org.springframework, jakarta or java.sql dependency": a domain class that holds a JDBC connection. R1 does NOT report
 * it (java.sql is inside {@code java..}), which is exactly why R3 exists as a rule of its own.
 */
final class DomainUsesSql {

    @SuppressWarnings("unused")
    private Connection connection;
}
