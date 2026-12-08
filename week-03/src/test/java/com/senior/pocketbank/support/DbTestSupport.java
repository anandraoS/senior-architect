package com.senior.pocketbank.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Where the tests find their REAL PostgreSQL (never H2). Settings come only from the environment:
 * {@code POCKETBANK_TEST_JDBC_URL} (optional, defaults to the Compose database with schema {@code pocketbank_test}) and
 * {@code PB_DB_PASSWORD} (required, never has a default and is never printed). A missing password or an unreachable
 * database throws an {@link AssertionError} so the tests FAIL loudly instead of being skipped.
 */
public final class DbTestSupport {

    public static final String URL_ENV = "POCKETBANK_TEST_JDBC_URL";
    public static final String PASSWORD_ENV = "PB_DB_PASSWORD";
    public static final String DEFAULT_URL =
            "jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test";
    public static final String USERNAME = "pocketbank_app";

    private static final String HINT =
            "Run the tests with `bash scripts/test.sh` from the week-03 folder: it starts the Compose PostgreSQL database"
                    + " and passes the URL and the generated application password through the environment.";

    private static boolean verified;

    private DbTestSupport() {
    }

    /** The JDBC URL from the environment, or the documented default. */
    public static String jdbcUrl() {
        String value = System.getenv(URL_ENV);
        String url = value == null || value.isBlank() ? DEFAULT_URL : value.trim();
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new AssertionError(URL_ENV + " must be a jdbc:postgresql: URL (these tests never use H2 or any other"
                    + " in-memory database). " + HINT);
        }
        return url;
    }

    /** The application password from the environment; fails with a clear message when it is absent. */
    public static String password() {
        String value = System.getenv(PASSWORD_ENV);
        if (value == null || value.isBlank()) {
            throw new AssertionError("The environment variable " + PASSWORD_ENV + " is not set, so the tests cannot log in"
                    + " to the test database. " + HINT);
        }
        return value;
    }

    /**
     * Opens one connection (5 second limit) and closes it again. Throws {@link AssertionError} when the password is missing
     * or the database cannot be reached. A success is remembered for the rest of the JVM run.
     */
    public static synchronized void requireDatabase() {
        if (verified) {
            return;
        }
        String url = jdbcUrl();
        try (Connection connection = DriverManager.getConnection(url, properties())) {
            if (!connection.isValid(5)) {
                throw new AssertionError("The test database at " + describe(url) + " answered but the connection is not"
                        + " valid. " + HINT);
            }
        } catch (SQLException e) {
            throw new AssertionError("The test database at " + describe(url) + " is not reachable or refused the login ("
                    + e.getClass().getSimpleName() + "). The tests need a real PostgreSQL and do NOT skip without one. "
                    + HINT, e);
        }
        verified = true;
    }

    /** A new auto-commit connection to the test schema as the application role; the caller closes it. */
    public static Connection connect() throws SQLException {
        requireDatabase();
        return DriverManager.getConnection(jdbcUrl(), properties());
    }

    /** The properties for {@code @DynamicPropertySource}: datasource URL, user and password. Verifies the database first. */
    public static Map<String, String> springProperties() {
        requireDatabase();
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("spring.datasource.url", jdbcUrl());
        properties.put("spring.datasource.username", USERNAME);
        properties.put("spring.datasource.password", password());
        return properties;
    }

    private static Properties properties() {
        Properties properties = new Properties();
        properties.setProperty("user", USERNAME);
        properties.setProperty("password", password());
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("connectTimeout", "5");
        return properties;
    }

    /** The URL without its query part, so a message can never carry a password given as a URL parameter. */
    private static String describe(String url) {
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }
}
