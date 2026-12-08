package com.senior.pocketbank.adapter.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Interface adapter (jdbc persistence): applies {@code db/schema.sql} once at startup, statement by statement through
 * {@link JdbcClient} (Boot's {@code spring.sql.init} is deliberately not used). Every statement is idempotent, so a restart
 * keeps the data. It is only created when {@code pocketbank.persistence=jdbc}, so the memory mode never connects.
 */
public final class SchemaInitializer implements InitializingBean {

    private static final String RESOURCE = "/db/schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the initializer.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public SchemaInitializer(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        for (String statement : statements(loadScript())) {
            jdbc.sql(statement).update();
        }
    }

    /**
     * Reads the schema script from the class path.
     *
     * @return the script text
     */
    public static String loadScript() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("db/schema.sql is missing from the class path");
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
