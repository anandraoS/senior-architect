package com.senior.parcelpath.courier;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point of the courier simulator, the slow downstream of the ParcelPath lab (brief 3.3).
 * GENERATED / NOT EXECUTED.
 *
 * <p>Command line: {@code --port N} (default 20405, 0 = ephemeral) and {@code --delay-ms N} (default 0, 0..10000). An
 * invalid option prints a message on standard error and exits with status 2. After start it prints exactly one line on
 * standard output, {@code courier-sim listening on 127.0.0.1:<port>}, and runs until it is stopped (a shutdown hook
 * stops the server). It binds the loopback address only and has no authentication: it is a lab tool, not a product
 * component.
 *
 * <p>Tests use {@link #start(int, long)} directly and stop the returned {@link Handle}.
 */
public final class CourierSimMain {

    /** Default listening port. */
    public static final int DEFAULT_PORT = 20405;

    private static final String USAGE = "usage: CourierSimMain [--port 0..65535] [--delay-ms 0..10000]";

    private CourierSimMain() {
    }

    /** A running simulator: its bound port and a way to stop it. */
    public static final class Handle {
        private final HttpServer server;
        private final ExecutorService executor;
        private final CourierStats stats;

        private Handle(HttpServer server, ExecutorService executor, CourierStats stats) {
            this.server = server;
            this.executor = executor;
            this.stats = stats;
        }

        /** The port that was really bound (useful when started with port 0). */
        public int port() {
            return server.getAddress().getPort();
        }

        /** Stops the server immediately and interrupts handlers that are still inside their delay. Idempotent. */
        public void stop() {
            server.stop(0);
            executor.shutdownNow();
        }

        /** The live counters, for tests that want to look inside. */
        CourierStats stats() {
            return stats;
        }
    }

    /**
     * Starts a simulator on the loopback interface.
     *
     * @param port    TCP port, 0 for an ephemeral one
     * @param delayMs default delay of an ETA answer in milliseconds, 0..10000
     * @throws IOException              when the port cannot be bound
     * @throws IllegalArgumentException when an argument is out of range
     */
    public static Handle start(int port, long delayMs) throws IOException {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("port must be 0..65535");
        }
        if (delayMs < 0 || delayMs > CourierHandlers.MAX_DELAY_MS) {
            throw new IllegalArgumentException("delay-ms must be 0.." + CourierHandlers.MAX_DELAY_MS);
        }
        CourierStats stats = new CourierStats(delayMs);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        // Virtual thread per request: a handler that sleeps for seconds parks cheaply and never exhausts the simulator.
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        new CourierHandlers(stats).register(server);
        server.setExecutor(executor);
        server.start();
        return new Handle(server, executor, stats);
    }

    /** Parsed command line. */
    record Config(int port, long delayMs) {
    }

    /** Parses the command line; throws IllegalArgumentException with a short message for anything invalid. */
    static Config parse(String[] args) {
        int port = DEFAULT_PORT;
        long delayMs = 0;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--port") || arg.equals("--delay-ms")) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException(arg + " needs a value");
                }
                String value = args[++i];
                long number;
                try {
                    number = Long.parseLong(value.trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(arg + " must be an integer");
                }
                if (arg.equals("--port")) {
                    if (number < 0 || number > 65535) {
                        throw new IllegalArgumentException("--port must be 0..65535");
                    }
                    port = (int) number;
                } else {
                    if (number < 0 || number > CourierHandlers.MAX_DELAY_MS) {
                        throw new IllegalArgumentException("--delay-ms must be 0.." + CourierHandlers.MAX_DELAY_MS);
                    }
                    delayMs = number;
                }
            } else {
                throw new IllegalArgumentException("unknown option: " + arg);
            }
        }
        return new Config(port, delayMs);
    }

    /** Process entry point. */
    public static void main(String[] args) {
        Config config;
        try {
            config = parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("courier-sim: " + e.getMessage());
            System.err.println(USAGE);
            System.exit(2);
            return;
        }
        Handle handle;
        try {
            handle = start(config.port(), config.delayMs());
        } catch (IOException e) {
            System.err.println("courier-sim: cannot start: " + e.getMessage());
            System.exit(1);
            return;
        }
        CountDownLatch stopped = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            handle.stop();
            stopped.countDown();
        }, "courier-sim-shutdown"));
        System.out.println("courier-sim listening on 127.0.0.1:" + handle.port());
        System.out.flush();
        try {
            stopped.await(); // keep the main thread alive until the shutdown hook runs
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
