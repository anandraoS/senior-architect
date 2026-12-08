package com.senior.pocketbank.application.probe;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * VIOLATION PROBE (test-only, never instantiated, no annotation). Violates rule R3 "domain and application have no
 * org.springframework, jakarta or java.sql dependency" (and R2): an application class that holds a Spring JdbcClient.
 */
final class ApplicationUsesSpring {

    @SuppressWarnings("unused")
    private JdbcClient jdbc;
}
