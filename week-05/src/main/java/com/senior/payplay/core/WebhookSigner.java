package com.senior.payplay.core;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Signs and verifies the simulated provider callbacks: HMAC-SHA256 of the raw body with the shared
 * webhook secret, written as lower-case hex.
 *
 * <p>Principles: never trust a callback you cannot authenticate; compare signatures in constant time
 * ({@link MessageDigest#isEqual}) so that the comparison leaks nothing about how many leading
 * characters matched. Known limitation (defect 3): one shared secret and no timestamp, so replay defence
 * rests on the remembered event ids only.
 */
public final class WebhookSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] key;

    public WebhookSigner(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("webhook secret must not be blank");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    /** Lower-case hex HMAC-SHA256 of the body. */
    public String sign(byte[] body) {
        try {
            // A Mac instance is not thread safe: create one per call (cheap).
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(body == null ? new byte[0] : body));
        } catch (GeneralSecurityException e) {
            // HmacSHA256 is mandatory in every JDK; reaching this is an environment defect.
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    /** True when the signature equals the HMAC of the body; false for null, wrong length or tampering. */
    public boolean verify(byte[] body, String signatureHex) {
        if (signatureHex == null) {
            return false;
        }
        byte[] expected = sign(body).getBytes(StandardCharsets.US_ASCII);
        byte[] given = signatureHex.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, given);
    }
}
