package com.senior.pocketbank.usecase.probe.springuse;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase") and R2: a use case that holds a Spring JDBC client.
 */
@SuppressWarnings("unused")
public final class UsecaseUsesSpringProbe {

    private JdbcClient jdbc;
}
