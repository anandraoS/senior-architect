package com.senior.parcelpath.mvc.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Answers every {@code /lab/**} request with 404 {@code not_found} while lab mode is off. Without it the static resource
 * handler (mapped to {@code /**}) would answer a POST with 405 instead of 404, revealing that the path family is special.
 * Exists only when {@code parcelpath.lab.enabled} is false or absent, so it never competes with the real {@code LabController}.
 */
@RestController
@ConditionalOnProperty(name = "parcelpath.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw new ParcelPathException(404, "not_found", "not found");
    }
}
