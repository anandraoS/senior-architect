package com.senior.pocketbank.core.repository.probe;

import org.springframework.core.env.Environment;

/**
 * VIOLATION PROBE (never instantiated, test-only, deliberately NOT annotated so component scanning ignores it): a class in
 * the domain-service ring {@code core.repository} that depends on a Spring type. It violates
 * {@code ArchitectureRules.innerRingsAreFrameworkFree()}: the inner rings may not import {@code org.springframework}.
 */
public final class RepositoryUsesSpringProbe {

    private Environment environment;

    /** Returns the field so that the dependency is a real one in the class file. */
    public Environment environment() {
        return environment;
    }
}
