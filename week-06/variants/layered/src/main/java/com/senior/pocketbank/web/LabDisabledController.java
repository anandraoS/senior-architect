package com.senior.pocketbank.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers every {@code /lab/**} request, any method, with 404 {@code not_found} while lab mode is off (architectural role:
 * guard controller of the WEB layer). It exists only when {@code pocketbank.lab.enabled} is false or absent, so it never
 * competes with the real {@link LabController}, and it makes the answer independent of how Spring resolves an unmapped
 * method on a path family (404 and not 405, so the family does not reveal that it is special).
 */
@RestController
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "false", matchIfMissing = true)
public class LabDisabledController {

    /** Handles all HTTP methods (no {@code method} restriction on the mapping). */
    @RequestMapping("/lab/**")
    public void notFound() {
        throw ApiException.notFound();
    }
}
