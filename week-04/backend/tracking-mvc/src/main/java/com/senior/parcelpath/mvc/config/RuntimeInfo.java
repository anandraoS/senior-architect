package com.senior.parcelpath.mvc.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Facts about the running tracking-mvc process: the runtime mode and the ports that were actually bound. The REST port is filled
 * by a listener on the web server start; the gRPC and TLS ports are filled by {@code GrpcServerLifecycle} and
 * {@code TlsConnectorConfig}. Tests autowire this bean to find the ephemeral ports (property value 0).
 */
@Component
public class RuntimeInfo {

    private final boolean virtualThreads;
    private final int tomcatMaxThreads;
    private volatile int restPort = -1;
    private volatile int grpcPort = -1;
    private volatile int tlsPort = -1;

    /**
     * Creates the bean.
     *
     * @param virtualThreads   value of {@code spring.threads.virtual.enabled}
     * @param tomcatMaxThreads value of {@code server.tomcat.threads.max} (only used by platform threads, still reported)
     */
    public RuntimeInfo(@Value("${spring.threads.virtual.enabled:false}") boolean virtualThreads,
                       @Value("${server.tomcat.threads.max:200}") int tomcatMaxThreads) {
        this.virtualThreads = virtualThreads;
        this.tomcatMaxThreads = tomcatMaxThreads;
    }

    /** Runtime mode name: {@code mvc-virtual} or {@code mvc-platform}. */
    public String mode() {
        return virtualThreads ? "mvc-virtual" : "mvc-platform";
    }

    /** True when Tomcat (and the gRPC executor) use virtual threads. */
    public boolean virtualThreads() {
        return virtualThreads;
    }

    /** Configured Tomcat maximum worker threads (never null in the MVC runtime). */
    public Integer tomcatMaxThreads() {
        return tomcatMaxThreads;
    }

    /** Bound REST port, or -1 before the web server started. */
    public int restPort() {
        return restPort;
    }

    /** Bound gRPC port, or -1 when gRPC is disabled (or not started yet). */
    public int grpcPort() {
        return grpcPort;
    }

    /** Bound port of the TLS connector, or -1 when TLS is disabled (or not started yet). */
    public int tlsPort() {
        return tlsPort;
    }

    /** Records the bound gRPC port. */
    public void setGrpcPort(int port) {
        this.grpcPort = port;
    }

    /** Records the bound TLS connector port. */
    public void setTlsPort(int port) {
        this.tlsPort = port;
    }

    /** Records the bound REST port once the embedded web server is up (the first connector is the REST one). */
    @EventListener
    public void onWebServerInitialized(WebServerInitializedEvent event) {
        this.restPort = event.getWebServer().getPort();
    }
}
