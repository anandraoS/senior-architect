package com.senior.pocketbank.adapter.out.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Applies {@code db/schema.sql} statement by statement through {@link JdbcClient} and then makes sure the fixture accounts
 * exist. Created by the composition root only when {@code pocketbank.persistence=jdbc} (Boot's own {@code spring.sql.init}
 * is deliberately not used). Every statement is idempotent ({@code IF NOT EXISTS}), so a restart keeps the data.
 *
 * <p>Splitting: the script has no dollar quoting and no semicolon inside a string; full-line {@code --} comments are
 * dropped first and the rest is cut at each semicolon.
 */
public final class SchemaInitializer {

    private static final String RESOURCE = "/db/schema.sql";

    private final JdbcClient jdbc;
    private final JdbcFixtureAdapter fixture;

    /**
     * Creates the initializer.
     *
     * @param jdbc    the JDBC client over the application data source
     * @param fixture the adapter that seeds the fixture accounts
     */
    public SchemaInitializer(JdbcClient jdbc, JdbcFixtureAdapter fixture) {
        this.jdbc = jdbc;
        this.fixture = fixture;
    }

    /** Runs the schema script and seeds the fixture; invoked once at startup as the bean's init method. */
    public void initialize() {
        for (String statement : splitStatements(readScript())) {
            jdbc.sql(statement).update();
        }
        fixture.ensureFixture();
    }

    /**
     * Cuts a script into single statements.
     *
     * @param script the script text
     * @return the non-empty statements without comments and without the terminating semicolon
     */
    public static List<String> splitStatements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }

    private static String readScript() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("classpath resource " + RESOURCE + " is missing");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
