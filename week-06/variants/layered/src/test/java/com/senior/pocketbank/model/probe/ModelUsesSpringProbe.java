package com.senior.pocketbank.model.probe;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the rule "model classes must not depend on
 * org.springframework" ({@code ArchitectureRules.modelMustNotDependOnSpring}): a passive model class that holds a
 * {@code JdbcClient} is no longer passive. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class ModelUsesSpringProbe {

    private JdbcClient client;

    /** Returns the Spring type, so that the field is used. */
    public JdbcClient client() {
        return client;
    }
}
