package com.senior.pocketbank.service.probe;

import com.senior.pocketbank.web.ApiError;

/**
 * PROBE, never instantiated and never a Spring bean. Violates the layered rule "web is accessed by nobody"
 * ({@code ArchitectureRules.layeredDependenciesPointDownward}): a service-layer class that knows an HTTP error type points
 * UPWARD in the layer stack. Used only by {@code ArchitectureViolationProbeTest}.
 */
public final class ServiceUsesWebProbe {

    private ApiError error;

    /** Returns the web type, so that the field is used. */
    public ApiError error() {
        return error;
    }
}
