package com.senior.coinledger.adapter.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Adapter (jdbc) helper: applies the idempotent classpath script {@code coinledger-schema.sql} once at startup,
 * statement by statement through {@link JdbcClient} (Boot's {@code spring.sql.init} is deliberately not used). Every
 * statement is {@code CREATE ... IF NOT EXISTS}, so a restart keeps the data.
 *
 * <p>Constructor shape: {@code new JdbcSchema(JdbcClient)}. The wiring in {@code config} calls {@link #apply()} (for
 * example as the init method of the bean); {@link #afterPropertiesSet()} does the same so the bean also works without
 * an explicit init method. The class is only created when {@code coinledger.storage=jdbc}.
 */
public final class JdbcSchema implements InitializingBean {

    private static final String RESOURCE = "/coinledger-schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the schema applier.
     *
     * @param jdbc the JDBC client of the pool built for the {@code coinledger} schema
     */
    public JdbcSchema(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Applies every statement of the script; safe to call any number of times. */
    public void apply() {
        for (String statement : statements(loadScript())) {
            JdbcSupport.guard("schema script", () -> jdbc.sql(statement).update());
        }
    }

    @Override
    public void afterPropertiesSet() {
        apply();
    }

    /**
     * Reads the schema script from the class path.
     *
     * @return the script text
     */
    public static String loadScript() {
        try (InputStream in = JdbcSchema.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("coinledger-schema.sql is missing from the class path");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Splits a script into statements: lines that start with two dashes are dropped, the rest is cut at each semicolon.
     * The script must not contain a semicolon inside a literal.
     *
     * @param script the script text
     * @return the non-empty statements without the trailing semicolon, in order
     */
    public static List<String> statements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> result = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.strip();
            if (!statement.isEmpty()) {
                result.add(statement);
            }
        }
        return result;
    }
}
