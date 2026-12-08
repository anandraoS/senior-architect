package com.senior.pocketbank.infrastructure.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.LabApplicationService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the lab endpoints {@code POST /lab/reset}, {@code POST /lab/failure?at=...} and
 * {@code GET /lab/info}, present only with {@code pocketbank.lab.enabled=true}. Loopback only and without a token (ADR-014,
 * known defect 5): never enable lab mode outside a lab. POST bodies are ignored (they are empty).
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    private final LabApplicationService lab;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param lab    the lab use cases
     * @param mapper the single web-layer mapper
     */
    public LabController(LabApplicationService lab, JsonMapper mapper) {
        this.lab = lab;
        this.mapper = mapper;
    }

    /** Restores the demo state and disarms the failure point. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        return Responses.ok(mapper, lab.reset());
    }

    /** Arms a failure point (400 invalid_request for any other value, the armed point is left alone). */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        return Responses.ok(mapper, lab.armFailure(at));
    }

    /** Describes the running variant. */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return Responses.ok(mapper, lab.info());
    }
}
