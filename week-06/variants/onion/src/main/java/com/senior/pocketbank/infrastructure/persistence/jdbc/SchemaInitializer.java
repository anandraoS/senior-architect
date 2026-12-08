package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;

/**
 * Infrastructure (JDBC adapter): creates the tables of this variant's schema and seeds the two demo accounts at startup.
 * It runs {@code db/schema.sql} statement by statement through {@link JdbcClient} (not Boot's {@code spring.sql.init}); the
 * script is idempotent ({@code CREATE ... IF NOT EXISTS}) and the seed never overwrites an existing account, so a restart
 * keeps the data. Registered only when {@code pocketbank.persistence=jdbc}; it depends on {@code startupChecks} so a missing
 * password is reported clearly before any connection attempt.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
@DependsOn("startupChecks")
public class SchemaInitializer implements InitializingBean {

    private static final String SCHEMA_RESOURCE = "db/schema.sql";

    private final JdbcClient jdbc;

    /**
     * Creates the initializer.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public SchemaInitializer(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        initialize();
    }

    /** Applies the schema script and seeds the fixture accounts that are absent. Safe to call repeatedly. */
    public void initialize() {
        for (String statement : readStatements()) {
            jdbc.sql(statement).update();
        }
        for (Account account : DemoAccounts.fixture()) {
            jdbc.sql(JdbcSql.ACCOUNT_SEED_IF_ABSENT)
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
    }

    /** Reads the script, drops {@code --} comment lines and splits at semicolons (the script has none inside a statement). */
    static List<String> readStatements() {
        String script;
        try (InputStream in = SchemaInitializer.class.getClassLoader().getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("classpath resource " + SCHEMA_RESOURCE + " is missing");
            }
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + SCHEMA_RESOURCE, e);
        }
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            String statement = part.strip();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }
}
