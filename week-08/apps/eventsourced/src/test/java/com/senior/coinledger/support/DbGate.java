package com.senior.coinledger.support;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

import org.junit.jupiter.api.Assumptions;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Test support: the gate for every database test. A database test runs only when the environment variable
 * {@code CL_DB_PASSWORD} is set AND {@code 127.0.0.1:20805} accepts a TCP connection (the PostgreSQL of
 * {@code scripts/db-up.sh}); otherwise {@link #require()} aborts the test through a JUnit assumption, which counts as
 * SKIPPED, never as failed.
 *
 * <p>The password is read from the environment only and is never printed, logged or put in a message; the URL carries no
 * credentials. The database tests use the real schema {@code coinledger} and empty its tables, so do not run them while a
 * jdbc-mode application serves traffic you care about.
 */
public final class DbGate {

    /** Loopback host of the lab database. */
    public static final String HOST = "127.0.0.1";
    /** Published port of the lab database. */
    public static final int PORT = 20805;
    /** JDBC URL without credentials; the schema is selected with {@code currentSchema}. */
    public static final String URL = "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger";
    /** The application role (never a superuser). */
    public static final String USER = "coinledger_app";

    private DbGate() {
    }

    /**
     * Tells whether the database tests can run: password variable present and the port accepts a connection.
     *
     * @return true when both hold
     */
    public static boolean available() {
        String password = System.getenv("CL_DB_PASSWORD");
        if (password == null || password.isBlank()) {
            return false;
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, PORT), 500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Skips (JUnit assumption) the calling test or test class unless {@link #available()} is true. */
    public static void require() {
        Assumptions.assumeTrue(available(),
                "database not available: set CL_DB_PASSWORD and start 127.0.0.1:20805 (bash scripts/db-up.sh)");
    }

    /**
     * Builds a small Hikari pool against the lab database as {@code coinledger_app}, with the password taken from the
     * environment. The caller closes it. Call {@link #require()} first.
     *
     * @param maxPoolSize the maximum number of connections
     * @return the pool
     */
    public static HikariDataSource newDataSource(int maxPoolSize) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setUsername(USER);
        config.setPassword(System.getenv("CL_DB_PASSWORD"));
        config.setMaximumPoolSize(maxPoolSize);
        config.setConnectionTimeout(3000);
        config.setPoolName("coinledger-test");
        return new HikariDataSource(config);
    }
}
