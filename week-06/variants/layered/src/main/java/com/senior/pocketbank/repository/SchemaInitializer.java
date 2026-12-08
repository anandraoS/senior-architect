package com.senior.pocketbank.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Applies {@code db/schema.sql} statement by statement at startup and seeds the two fixture accounts when they are
 * missing (architectural role: infrastructure bean of the data layer; the layered variant needs it in every run because
 * it only supports jdbc). Not Boot's {@code spring.sql.init}: the project keeps the schema step visible and testable.
 *
 * <p>{@code @DependsOn("startupChecks")} makes a refused configuration (blank password, memory persistence) report its
 * clear message BEFORE this bean tries to open a connection. The dependency is by bean NAME, so the repository package
 * keeps no compile-time dependency on the service package.
 */
@Component
@DependsOn("startupChecks")
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc", matchIfMissing = true)
public class SchemaInitializer implements InitializingBean {

    private static final String SCHEMA_RESOURCE = "db/schema.sql";

    private final JdbcClient jdbc;
    private final AccountRepository accounts;

    /**
     * Creates the initializer.
     *
     * @param jdbc     the JDBC client over the application's data source
     * @param accounts used to seed the fixture accounts
     */
    public SchemaInitializer(JdbcClient jdbc, AccountRepository accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    @Override
    public void afterPropertiesSet() {
        String script;
        try (InputStream in = new ClassPathResource(SCHEMA_RESOURCE).getInputStream()) {
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + SCHEMA_RESOURCE + " from the classpath", e);
        }
        for (String statement : splitStatements(script)) {
            jdbc.sql(statement).update();
        }
        accounts.seedFixtureIfAbsent();
    }

    /**
     * Splits a SQL script into statements: full-line {@code --} comments are dropped, the rest is cut at each
     * semicolon, blank pieces are skipped. The schema file follows the matching rule (no semicolon inside a literal).
     *
     * @param script the script text
     * @return the statements in file order, without the terminating semicolon
     */
    public static List<String> splitStatements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R", -1)) {
            if (!line.strip().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String piece : withoutComments.toString().split(";")) {
            String statement = piece.strip();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }
}
