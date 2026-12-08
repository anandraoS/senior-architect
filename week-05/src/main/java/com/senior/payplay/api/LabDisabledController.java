package com.senior.payplay.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode is off. Without it an
 * unmapped method on a path family that exists only in lab mode could answer 405 instead of 404 and reveal that the family is
 * special. Exists only when {@code payplay.lab.enabled} is false or absent, so it never competes with the real
 * {@link LabController}.
 */
@RestController
@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw ApiErrors.notFound();
    }
}
