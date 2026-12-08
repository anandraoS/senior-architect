package com.senior.parcelpath.mvc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code parcelpath.*} properties (brief 3.8). Defaults live in {@code application.properties}; the nested
 * records only describe the shape. Cross-field rules (lab-only options, TLS keystore, deadline ordering, port ranges) are
 * enforced by {@link StartupChecks}. Registered by {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param grpc         gRPC server settings
 * @param tls          optional TLS connector settings
 * @param courier      courier simulator client settings
 * @param deadline     request deadline budget settings
 * @param lab          lab switch and lab-only options
 * @param courierToken shared secret for courier event posts (empty means courier updates are disabled); never logged
 */
@ConfigurationProperties("parcelpath")
public record ParcelPathProperties(Grpc grpc, Tls tls, Courier courier, Deadline deadline, Lab lab, String courierToken) {

    /**
     * gRPC server settings.
     *
     * @param enabled               false skips the gRPC server entirely
     * @param port                  listen port on 127.0.0.1 (0 picks a free port, used by tests)
     * @param maxInboundMessageBytes largest accepted inbound message; bigger ones fail with RESOURCE_EXHAUSTED
     */
    public record Grpc(boolean enabled, int port, int maxInboundMessageBytes) {
    }

    /**
     * Local TLS connector settings. The keystore password only comes from the environment.
     *
     * @param enabled          true adds the extra TLS connector
     * @param port             listen port on 127.0.0.1 (0 picks a free port)
     * @param keystorePath     PKCS12 keystore file
     * @param keystorePassword keystore password (never printed)
     * @param keyAlias         alias of the key entry inside the keystore
     */
    public record Tls(boolean enabled, int port, String keystorePath, String keystorePassword, String keyAlias) {

        /** Masks the password so that logging the whole properties object can never leak it. */
        @Override
        public String toString() {
            return "Tls[enabled=" + enabled + ", port=" + port + ", keystorePath=" + keystorePath
                    + ", keystorePassword=***, keyAlias=" + keyAlias + "]";
        }
    }

    /**
     * Courier client settings.
     *
     * @param baseUrl          base URL of the courier simulator, for example {@code http://127.0.0.1:20405}
     * @param connectTimeoutMs TCP connect timeout of the shared HTTP client
     */
    public record Courier(String baseUrl, int connectTimeoutMs) {
    }

    /**
     * Deadline budget (brief 3.4).
     *
     * @param defaultMs budget when the client sends no {@code X-Deadline-Ms}
     * @param maxMs     largest accepted budget
     * @param reserveMs time kept back for answering after the courier call ends
     */
    public record Deadline(long defaultMs, long maxMs, long reserveMs) {
    }

    /**
     * Lab-only switches.
     *
     * @param enabled          true exposes {@code /lab/**} and allows the lab-only options
     * @param unboundedCourier true makes the ETA call wait without any timeout (flawed baseline, needs {@code enabled})
     */
    public record Lab(boolean enabled, boolean unboundedCourier) {
    }

    /** Masks the courier token so that logging the whole properties object can never leak it. */
    @Override
    public String toString() {
        return "ParcelPathProperties[grpc=" + grpc + ", tls=" + tls + ", courier=" + courier + ", deadline=" + deadline
                + ", lab=" + lab + ", courierToken=***]";
    }
}
