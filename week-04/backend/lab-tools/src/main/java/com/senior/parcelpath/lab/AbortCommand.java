package com.senior.parcelpath.lab;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code abort}: clients that give up. GENERATED / NOT EXECUTED.
 *
 * <p>Starts {@code --requests} concurrent clients (virtual threads). Each opens a raw TCP connection to the base host
 * and port, writes {@code GET /api/v1/parcels/<parcel>/eta HTTP/1.1} with {@code Host}, an optional
 * {@code X-Deadline-Ms} and {@code Connection: close}, waits {@code --abort-after-ms}, then closes the socket without
 * reading anything. That is exactly the client disconnect whose propagation (or not) to the courier call the lab
 * observes: WebFlux and gRPC cancel the courier call, Spring MVC does not (known defect 7).
 *
 * <p>Output: {@code requests} (clients started) and {@code aborted} (clients whose socket this tool closed after
 * having sent the request; a client that could not connect is not counted and is reported on standard error). The wait
 * is a plain {@link Thread#sleep(long)} because the delay before the abort IS the thing under test.
 */
final class AbortCommand {

    private static final int CONNECT_TIMEOUT_MS = 2000;

    private AbortCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "requests", "abort-after-ms", "deadline-ms", "parcel"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 1, 1, 2000);
        long abortAfterMs = args.longValue("abort-after-ms", 200, 0, 60_000);
        String parcel = args.parcel("parcel", "PP-000050");
        boolean sendDeadline = args.has("deadline-ms");
        long deadlineMs = args.longValue("deadline-ms", -1, 1, 3_600_000);

        StringBuilder text = new StringBuilder()
                .append("GET /api/v1/parcels/").append(parcel).append("/eta HTTP/1.1\r\n")
                .append("Host: ").append(base.host()).append(':').append(base.port()).append("\r\n");
        if (sendDeadline) {
            text.append("X-Deadline-Ms: ").append(deadlineMs).append("\r\n");
        }
        text.append("Connection: close\r\n\r\n");
        byte[] request = text.toString().getBytes(StandardCharsets.US_ASCII);

        AtomicInteger aborted = new AtomicInteger();
        // close() of the executor waits for all tasks; each task is bounded by connect timeout + abortAfterMs
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < requests; i++) {
                executor.execute(() -> {
                    try (Socket socket = new Socket()) {
                        socket.connect(new InetSocketAddress(base.host(), base.port()), CONNECT_TIMEOUT_MS);
                        OutputStream output = socket.getOutputStream();
                        output.write(request);
                        output.flush();
                        Thread.sleep(abortAfterMs); // the delay before giving up is the thing under test
                        aborted.incrementAndGet();
                        // leaving the try block closes the socket: the abort
                    } catch (IOException e) {
                        err.println("abort client failed: " + e.getClass().getSimpleName());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }
        out.println("requests=" + requests);
        out.println("aborted=" + aborted.get());
        return 0;
    }
}
