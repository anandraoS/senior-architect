package com.senior.pocketbank.repository.probe;

import com.senior.pocketbank.web.ApiError;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the rule "repository and model classes must not depend on
 * web classes" ({@code ArchitectureRules.repositoryAndModelMustNotDependOnWeb}): data access that knows an HTTP error
 * type cannot be used without the web layer. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class RepositoryUsesWebProbe {

    private ApiError error;

    /** Returns the web type, so that the field is used. */
    public ApiError error() {
        return error;
    }
}
