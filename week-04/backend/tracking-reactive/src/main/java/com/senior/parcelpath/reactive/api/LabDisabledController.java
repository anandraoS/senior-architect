package com.senior.parcelpath.reactive.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;

import reactor.core.publisher.Mono;

/**
 * Answers every {@code /lab/**} request with 404 {@code not_found} while lab mode is off, for every HTTP method, so that the
 * lab path family looks exactly like any other unknown path. Exists only when {@code parcelpath.lab.enabled} is false or
 * absent, so it never competes with the real {@link LabController}.
 */
@RestController
@ConditionalOnProperty(prefix = "parcelpath.lab", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public Mono<Void> notFound() {
        return Mono.error(new ParcelPathException(404, "not_found", "not found"));
    }
}
