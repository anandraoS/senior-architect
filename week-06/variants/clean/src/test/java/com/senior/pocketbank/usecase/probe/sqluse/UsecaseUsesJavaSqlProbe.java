package com.senior.pocketbank.usecase.probe.sqluse;

import java.sql.Connection;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase"). It passes R2 on purpose, because java.sql lives under java..: only R6 catches a JDBC type in the use-case ring.
 */
@SuppressWarnings("unused")
public final class UsecaseUsesJavaSqlProbe {

    private Connection connection;
}
