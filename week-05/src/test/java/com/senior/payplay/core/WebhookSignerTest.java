package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HMAC-SHA256 signing and constant-time verification; the expected value is computed with javax.crypto itself. */
class WebhookSignerTest {

    private static final String SECRET = "unit-" + UUID.randomUUID();
    private static final byte[] BODY =
            "{\"eventId\":\"evt-0000001\",\"merchantRef\":\"PAY-000001\",\"event\":\"payment.succeeded\"}"
                    .getBytes(StandardCharsets.UTF_8);

    private final WebhookSigner signer = new WebhookSigner(SECRET);

    /** Independent computation of the reference value. */
    private static String reference(String secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }

    @Test
    void signMatchesTheReferenceHmacAndIsLowerCaseHex() throws Exception {
        String sig = signer.sign(BODY);
        assertEquals(reference(SECRET, BODY), sig);
        assertEquals(64, sig.length());
        assertTrue(sig.matches("[0-9a-f]{64}"), sig);
        assertEquals(sig, signer.sign(BODY), "deterministic");
    }

    @Test
    void verifyAcceptsTheRightSignatureAndRejectsATamperedBody() {
        String sig = signer.sign(BODY);
        assertTrue(signer.verify(BODY, sig));
        byte[] tampered = BODY.clone();
        tampered[10] ^= 1;
        assertFalse(signer.verify(tampered, sig));
        assertFalse(signer.verify(new byte[0], sig));
    }

    @Test
    void verifyRejectsATamperedSignature() {
        String sig = signer.sign(BODY);
        char first = sig.charAt(0);
        String flipped = (first == '0' ? '1' : '0') + sig.substring(1);
        assertFalse(signer.verify(BODY, flipped));
        char last = sig.charAt(63);
        String flippedLast = sig.substring(0, 63) + (last == '0' ? '1' : '0');
        assertFalse(signer.verify(BODY, flippedLast));
    }

    @Test
    void verifyHandlesSignaturesOfOtherLengthsWithoutThrowing() {
        String sig = signer.sign(BODY);
        assertFalse(signer.verify(BODY, null));
        assertFalse(signer.verify(BODY, ""));
        assertFalse(signer.verify(BODY, "abc"));
        assertFalse(signer.verify(BODY, sig.substring(0, 63)));
        assertFalse(signer.verify(BODY, sig + "0"));
        assertFalse(signer.verify(BODY, sig + sig));
    }

    @Test
    void theContractIsLowerCaseHexOnly() {
        String sig = signer.sign(BODY);
        // 64 hex characters without a single letter a-f is astronomically unlikely, so upper-casing changes the text
        assertNotEquals(sig, sig.toUpperCase());
        assertFalse(signer.verify(BODY, sig.toUpperCase()));
    }

    @Test
    void differentSecretsSignDifferentlyAndABlankSecretIsRefused() throws Exception {
        String other = "other-" + UUID.randomUUID();
        WebhookSigner otherSigner = new WebhookSigner(other);
        assertNotEquals(signer.sign(BODY), otherSigner.sign(BODY));
        assertEquals(reference(other, BODY), otherSigner.sign(BODY));
        assertFalse(otherSigner.verify(BODY, signer.sign(BODY)));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner(""));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner("   "));
        assertThrows(IllegalArgumentException.class, () -> new WebhookSigner(null));
    }
}
