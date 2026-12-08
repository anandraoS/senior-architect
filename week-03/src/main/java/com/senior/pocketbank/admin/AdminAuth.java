package com.senior.pocketbank.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.api.ApiException;

/**
 * Token check for the admin endpoints.
 *
 * <p>Secure by default: while {@code pocketbank.admin.token} is empty the admin endpoints answer 503 to everyone, even a caller
 * that presents a token. With a token configured, a missing or wrong token gives 401. The comparison is constant-time
 * ({@link MessageDigest#isEqual}) so response timing does not leak the token. The token is never logged. There is no rate limit
 * on guesses (documented limitation; the server is bound to loopback).
 */
@Component
public class AdminAuth {

    private final byte[] token;

    public AdminAuth(@Value("${pocketbank.admin.token:}") String token) {
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    public void require(String presented) {
        if (token.length == 0) {
            throw new ApiException(503, "admin_disabled", "admin endpoints are disabled: no admin token is configured");
        }
        if (presented == null || !MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, "unauthorized", "missing or invalid admin token");
        }
    }
}
