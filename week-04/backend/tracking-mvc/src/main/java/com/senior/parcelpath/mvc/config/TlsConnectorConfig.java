package com.senior.parcelpath.mvc.config;

import java.nio.file.Path;

import org.apache.catalina.connector.Connector;
import org.apache.coyote.http2.Http2Protocol;
import org.apache.tomcat.util.net.SSLHostConfig;
import org.apache.tomcat.util.net.SSLHostConfigCertificate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Adds a second Tomcat connector for local TLS (brief 3.6) next to the cleartext connector: TLS 1.3 and 1.2 only, ALPN offering
 * {@code h2} and {@code http/1.1}, a PKCS12 keystore created by {@code scripts/tls-setup.sh}. It listens on 127.0.0.1 only and
 * serves exactly the same routes as the cleartext connector. Exists only when {@code parcelpath.tls.enabled=true}.
 *
 * <p>UNVERIFIED (check C-05): the programmatic additional connector, the Tomcat 11 {@code SSLHostConfig} /
 * {@code SSLHostConfigCertificate} calls and ALPN negotiation of {@code h2} through {@code Http2Protocol} were written against
 * the Tomcat 11 API but never executed. The keystore password only arrives through the environment and is never logged.
 */
@Component
@ConditionalOnProperty(prefix = "parcelpath.tls", name = "enabled", havingValue = "true")
public class TlsConnectorConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    private final ParcelPathProperties props;
    private final RuntimeInfo runtimeInfo;
    private volatile Connector connector;

    /**
     * Creates the customizer.
     *
     * @param props       bound properties (the TLS block is validated by {@link StartupChecks})
     * @param runtimeInfo receives the bound TLS port after the start
     */
    public TlsConnectorConfig(ParcelPathProperties props, RuntimeInfo runtimeInfo) {
        this.props = props;
        this.runtimeInfo = runtimeInfo;
    }

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        ParcelPathProperties.Tls tls = props.tls();

        Connector tlsConnector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        tlsConnector.setPort(tls.port());
        // Loopback only: the self-signed lab certificate must never be reachable from the network.
        tlsConnector.setProperty("address", "127.0.0.1");
        tlsConnector.setScheme("https");
        tlsConnector.setSecure(true);
        tlsConnector.setProperty("SSLEnabled", "true");

        SSLHostConfig hostConfig = new SSLHostConfig();
        hostConfig.setHostName("_default_");
        // TLS 1.3 and 1.2 only: TLS 1.1 and older are refused during the handshake.
        hostConfig.setProtocols("TLSv1.3+TLSv1.2");

        SSLHostConfigCertificate certificate = new SSLHostConfigCertificate(hostConfig, SSLHostConfigCertificate.Type.RSA);
        // Absolute path: a relative path would be resolved against Tomcat's base directory, not the working directory.
        certificate.setCertificateKeystoreFile(Path.of(tls.keystorePath()).toAbsolutePath().toString());
        certificate.setCertificateKeystorePassword(tls.keystorePassword());
        certificate.setCertificateKeystoreType("PKCS12");
        certificate.setCertificateKeyAlias(tls.keyAlias());
        hostConfig.addCertificate(certificate);
        tlsConnector.addSslHostConfig(hostConfig);

        // UNVERIFIED (C-05): with the HTTP/2 upgrade protocol registered on a TLS connector, ALPN offers h2 before http/1.1.
        tlsConnector.addUpgradeProtocol(new Http2Protocol());

        this.connector = tlsConnector;
        factory.addAdditionalConnectors(tlsConnector);
    }

    /** After the web server started, publishes the port that was really bound (matters when the configured port is 0). */
    @EventListener
    public void onWebServerInitialized(WebServerInitializedEvent event) {
        Connector started = this.connector;
        if (started != null) {
            runtimeInfo.setTlsPort(started.getLocalPort());
        }
    }
}
