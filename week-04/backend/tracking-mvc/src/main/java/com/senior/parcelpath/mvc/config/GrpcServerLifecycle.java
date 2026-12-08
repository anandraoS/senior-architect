package com.senior.parcelpath.mvc.config;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.mvc.grpc.ParcelTrackingGrpcService;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

/**
 * Starts and stops the grpc-java server (plaintext, 127.0.0.1) together with the Spring context.
 *
 * <p>Threading decision (brief 3.5): when the runtime mode is {@code mvc-virtual} the handlers run on a
 * virtual-thread-per-task executor owned by this class, so a blocking {@code GetEta} costs no platform thread; in
 * {@code mvc-platform} mode grpc's own default executor (an unbounded cached pool of platform threads) is used, which keeps the
 * comparison honest: a fixed pool would add a capacity limit that Tomcat's pool does not have in the same shape.
 *
 * <p>The phase is just below the embedded web server's, so gRPC starts shortly before Tomcat accepts requests and stops after
 * Tomcat has stopped. Shutdown is graceful for two seconds, then forced.
 */
@Component
public class GrpcServerLifecycle implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(GrpcServerLifecycle.class);
    private static final long GRACE_SECONDS = 2;

    private final ParcelPathProperties props;
    private final RuntimeInfo runtimeInfo;
    private final ParcelTrackingGrpcService service;
    private Server server;
    private ExecutorService virtualExecutor;
    private volatile boolean running;

    /**
     * Creates the lifecycle.
     *
     * @param props       gRPC settings
     * @param runtimeInfo receives the bound port and tells the thread mode
     * @param service     the one gRPC service implementation
     */
    public GrpcServerLifecycle(ParcelPathProperties props, RuntimeInfo runtimeInfo, ParcelTrackingGrpcService service) {
        this.props = props;
        this.runtimeInfo = runtimeInfo;
        this.service = service;
    }

    @Override
    public synchronized void start() {
        if (running) {
            return;
        }
        if (!props.grpc().enabled()) {
            LOG.info("gRPC server disabled (parcelpath.grpc.enabled=false)");
            runtimeInfo.setGrpcPort(-1);
            return;
        }
        // 127.0.0.1 only: the plaintext lab endpoint must not be reachable from the network.
        NettyServerBuilder builder = NettyServerBuilder.forAddress(new InetSocketAddress("127.0.0.1", props.grpc().port()))
                .maxInboundMessageSize(props.grpc().maxInboundMessageBytes())
                .addService(service);
        if (runtimeInfo.virtualThreads()) {
            virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();
            builder.executor(virtualExecutor);
        }
        try {
            server = builder.build().start();
        } catch (IOException e) {
            closeExecutor();
            throw new IllegalStateException("gRPC server could not bind 127.0.0.1:" + props.grpc().port() + ": "
                    + e.getMessage(), e);
        }
        runtimeInfo.setGrpcPort(server.getPort());
        running = true;
        LOG.info("gRPC server listening on 127.0.0.1:{} (handlers on {})", server.getPort(),
                runtimeInfo.virtualThreads() ? "virtual threads" : "grpc default executor");
    }

    @Override
    public synchronized void stop() {
        if (server == null) {
            running = false;
            return;
        }
        server.shutdown();
        try {
            if (!server.awaitTermination(GRACE_SECONDS, TimeUnit.SECONDS)) {
                server.shutdownNow();
                server.awaitTermination(GRACE_SECONDS, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            server.shutdownNow();
            Thread.currentThread().interrupt();
        }
        closeExecutor();
        server = null;
        running = false;
    }

    private void closeExecutor() {
        if (virtualExecutor != null) {
            virtualExecutor.shutdownNow();
            virtualExecutor = null;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 10;
    }
}
