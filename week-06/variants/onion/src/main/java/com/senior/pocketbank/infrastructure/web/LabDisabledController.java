package com.senior.pocketbank.infrastructure.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Infrastructure (web adapter): answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode
 * is off, so the lab path family never reveals itself through a 405. Exists only when {@code pocketbank.lab.enabled} is
 * false or absent, so it never competes with {@link LabController}.
 */
@RestController
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw new ApiException(ApiError.notFound());
    }
}
