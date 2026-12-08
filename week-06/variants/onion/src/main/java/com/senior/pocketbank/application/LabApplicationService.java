package com.senior.pocketbank.application;

import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the lab use cases (reset, arm a failure point, describe the running variant). The web
 * adapter exposes them only when lab mode is on. It also states, in one constant, where this variant places its
 * transaction boundary (the lesson of the week).
 */
public final class LabApplicationService {

    /** The variant name reported by {@code /lab/info}. */
    public static final String VARIANT = "onion";

    /** Where the transaction boundary lives in this variant. */
    public static final String TRANSACTION_PLACEMENT =
            "application service uses the UnitOfWork interface owned by the domain ring";

    private final UnitOfWork unitOfWork;
    private final FixtureRepository fixture;
    private final FaultSwitch faults;
    private final String persistence;
    private final boolean labEnabled;

    /**
     * Creates the service.
     *
     * @param unitOfWork  transaction boundary, an interface of the domain ring
     * @param fixture     the demo-state reset of the active persistence adapter
     * @param faults      remote control of the failure-injection seam
     * @param persistence the active persistence adapter name, {@code jdbc} or {@code memory}
     * @param labEnabled  whether lab mode is on
     */
    public LabApplicationService(UnitOfWork unitOfWork, FixtureRepository fixture, FaultSwitch faults,
                                 String persistence, boolean labEnabled) {
        this.unitOfWork = unitOfWork;
        this.fixture = fixture;
        this.faults = faults;
        this.persistence = persistence;
        this.labEnabled = labEnabled;
    }

    /**
     * Restores the demo state and disarms the failure point.
     *
     * @return the reset result
     */
    public ResetResult reset() {
        int accounts = unitOfWork.inTransaction(fixture::reset);
        faults.arm(FailurePoint.NONE);
        return new ResetResult("reset", accounts);
    }

    /**
     * Arms a failure point by name.
     *
     * @param at {@code NONE}, {@code AFTER_DEBIT} or {@code AFTER_CREDIT}; anything else (or null) is refused and leaves
     *           the armed point unchanged
     * @return the point now armed
     * @throws InvalidInputException for an unknown name
     */
    public FailureView armFailure(String at) {
        if (at == null) {
            throw InvalidInputException.invalidRequest();
        }
        FailurePoint point;
        try {
            point = FailurePoint.valueOf(at);
        } catch (IllegalArgumentException e) {
            throw InvalidInputException.invalidRequest();
        }
        faults.arm(point);
        return new FailureView(point.name());
    }

    /**
     * Describes the running variant.
     *
     * @return the lab info
     */
    public LabInfo info() {
        return new LabInfo(VARIANT, persistence, TRANSACTION_PLACEMENT, faults.current().name(), labEnabled);
    }
}
