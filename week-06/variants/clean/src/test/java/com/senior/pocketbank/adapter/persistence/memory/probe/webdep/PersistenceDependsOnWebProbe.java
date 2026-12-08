package com.senior.pocketbank.adapter.persistence.memory.probe.webdep;

import com.senior.pocketbank.adapter.web.ApiError;

/**
 * PROBE, never instantiated, test-only. Violates rule R4b ("adapter.persistence does not depend on adapter.web"): a storage
 * class that knows the HTTP error body.
 */
@SuppressWarnings("unused")
public final class PersistenceDependsOnWebProbe {

    private ApiError error;
}
