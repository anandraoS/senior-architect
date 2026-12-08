package com.senior.pocketbank.entity.probe.jakartause;

import jakarta.servlet.http.HttpServletRequest;

/**
 * PROBE, never instantiated, test-only. Violates rule R6 ("no org.springframework, jakarta or java.sql in entity and
 * usecase") and R1: an entity that knows the servlet API.
 */
@SuppressWarnings("unused")
public final class EntityUsesJakartaProbe {

    private HttpServletRequest request;
}
