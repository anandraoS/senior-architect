package com.senior.pocketbank.entity.probe.usecasedep;

import com.senior.pocketbank.usecase.TransferRequest;

/**
 * PROBE, never instantiated, test-only. Violates rule R1 ("entity depends only on java.. and itself"): an entity reaching
 * OUTWARD to a use-case type. The violation probe test must see ArchUnit reject this class.
 */
@SuppressWarnings("unused")
public final class EntityDependsOnUsecaseProbe {

    private TransferRequest request;
}
