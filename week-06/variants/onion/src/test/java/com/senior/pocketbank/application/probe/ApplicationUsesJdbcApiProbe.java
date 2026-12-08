package com.senior.pocketbank.application.probe;

import java.sql.Connection;

/**
 * VIOLATION PROBE (never instantiated, test-only): a class in the application ring that uses a {@code java.sql} type. It
 * violates {@code ArchitectureRules.innerRingsAreFrameworkFree()}: the application ring may not touch a JDBC API.
 */
public final class ApplicationUsesJdbcApiProbe {

    private Connection connection;

    /** Returns the field so that the dependency is a real one in the class file. */
    public Connection connection() {
        return connection;
    }
}
