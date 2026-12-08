package com.senior.parcelpath.lab;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/**
 * Builds an {@link SSLContext} that trusts exactly one X.509 certificate read from a PEM file (the self-signed local
 * certificate of the lab, brief 3.6). GENERATED / NOT EXECUTED.
 *
 * <p>The default JDK trust store is deliberately NOT consulted: the context trusts that one certificate and nothing
 * else, so a connection to any other server fails verification. Hostname verification is not done here; callers turn it
 * on through the endpoint identification algorithm {@code HTTPS} (the JDK HttpClient does it by default, the raw TLS
 * sockets of {@code connbench} set it explicitly).
 */
public final class PemTrust {

    private PemTrust() {
    }

    /**
     * Reads the certificate from {@code pemFile} and returns a TLS context that trusts only it.
     *
     * @throws IOException              when the file cannot be read
     * @throws GeneralSecurityException when the file does not hold a valid X.509 certificate
     */
    public static SSLContext contextFor(Path pemFile) throws IOException, GeneralSecurityException {
        Certificate certificate;
        try (InputStream in = Files.newInputStream(pemFile)) {
            // The JDK X.509 factory accepts both DER and PEM ("-----BEGIN CERTIFICATE-----") input.
            certificate = CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
        KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
        trustStore.load(null, null); // empty in-memory store
        trustStore.setCertificateEntry("parcelpath-localhost", certificate);

        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(trustStore);

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }
}
