package com.senior.coinledger.web;

import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Web layer: the ONE place where the lab endpoints touch {@link ProjectionService}. Every call and every assumption about the
 * shape of its result types sits here, so a change of the projector's API is a change of this file only.
 *
 * <p>Results are handed to {@link ApiJson#write} as they are: the result records of the projector (step, rebuild, status) are
 * declared with the component names and the order of the JSON bodies of brief section 3.3, so the contract field order is the
 * declaration order of those records. The delivery outcome travels as its name ({@code APPLIED}, {@code DUPLICATE_IGNORED},
 * {@code HELD_OUT_OF_ORDER}).
 */
final class ProjectionFacade {

    private final ProjectionService service;

    ProjectionFacade(ProjectionService service) {
        this.service = service;
    }

    /** One projector pass of at most {@code max} events; the result is the JSON body of {@code /lab/projection/step}. */
    Object step(int max) {
        return service.step(max);
    }

    /** Delivers one stored event directly, ignoring the checkpoint order; returns the outcome name. */
    String deliver(StoredEvent event) {
        return String.valueOf(service.deliver(event));
    }

    /** Clears the read model and the checkpoint and replays everything; the result is the body of {@code /rebuild}. */
    Object rebuild() {
        return service.rebuild();
    }

    /** The cumulative counters; the result is the body of {@code /lab/projection/status}. */
    Object status(String mode, boolean paused) {
        return service.status(mode, paused);
    }

    /** Clears the held events and the counters (under the projector lock). */
    void reset() {
        service.reset();
    }

    /**
     * Lab reset of the whole world: runs the store resets AND clears the projector state while the projector lock is held, so
     * no projector pass can interleave with the clearing of the stores.
     */
    void resetAll(Runnable storeResets) {
        service.resetAll(storeResets);
    }
}
