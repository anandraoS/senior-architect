package com.senior.payplay.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.payplay.config.PayPlayProperties;
import com.senior.payplay.core.PaymentFacade;

import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/admin/reconcile}: resolves PENDING and UNKNOWN payments against the providers' own records.
 * 503 {@code admin_disabled} while no admin token is configured (secure default: no token, no operation), 401
 * {@code unauthorized} for a missing or wrong {@code X-Admin-Token}. The comparison takes the same time for any content and any
 * length: both sides are hashed with SHA-256 first and the digests are compared with {@link MessageDigest#isEqual}
 * (known defect 10: one shared token, no rotation, no rate limit).
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final PaymentFacade facade;
    private final PayPlayProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param facade the single seam to the payment engine
     * @param props  properties (the admin token, never logged)
     * @param mapper the single web-layer mapper
     */
    public AdminController(PaymentFacade facade, PayPlayProperties props, JsonMapper mapper) {
        this.facade = facade;
        this.props = props;
        this.mapper = mapper;
    }

    /** Runs one reconciliation pass; the request body, if any, is ignored. */
    @PostMapping("/reconcile")
    public ResponseEntity<String> reconcile(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        authorize(token);
        return Responses.ok(mapper, facade.reconcile());
    }

    private void authorize(String presented) {
        String expected = props.adminToken();
        if (expected == null || expected.isBlank()) {
            throw ApiErrors.adminDisabled();
        }
        boolean ok = presented != null && MessageDigest.isEqual(sha256(expected), sha256(presented));
        if (!ok) {
            throw ApiErrors.unauthorized();
        }
    }

    private static byte[] sha256(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
