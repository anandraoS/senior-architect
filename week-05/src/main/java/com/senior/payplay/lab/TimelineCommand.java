package com.senior.payplay.lab;

import java.io.PrintStream;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * {@code timeline}: polls one payment until its status is final (or a time limit passes) and reports how the status
 * moved. GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --payment-id PAY-000001 [--timeout-ms 5000] [--interval-ms 50]}. The tool sends
 * {@code GET /api/v1/payments/<id>} every {@code interval-ms} until the {@code status} is neither {@code CREATED} nor
 * {@code PENDING} (so {@code UNKNOWN}, {@code SUCCEEDED}, {@code DECLINED} and the others end the poll) or until
 * {@code timeout-ms} has passed. A non-200 answer ends the poll at once and is reported as {@code http_<code>} (for
 * example {@code http_404}).
 *
 * <p>Output: {@code first_status} (status of the first answer), {@code final_status} (the last status seen; still
 * {@code PENDING} when the time limit ended the poll), {@code polls} (number of requests), {@code elapsed_ms} (from the
 * first request until the last answer). If the first request cannot be made the command ends with status 3.
 */
final class TimelineCommand {

    private static final Pattern PAYMENT_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    private TimelineCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "payment-id", "timeout-ms", "interval-ms"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        args.required("payment-id");
        String paymentId = args.matching("payment-id", null, PAYMENT_ID,
                "an identifier such as PAY-000001 (letters, digits, '.', '_', '-')");
        long timeoutMs = args.longValue("timeout-ms", 5000, 1, 600_000);
        long intervalMs = args.longValue("interval-ms", 50, 1, 60_000);
        String url = base.url() + "/api/v1/payments/" + paymentId;

        HttpClient client = Http.newClient();
        String first = null;
        String last = null;
        int polls = 0;
        long begin = System.nanoTime();
        long deadline = begin + timeoutMs * 1_000_000L;
        try {
            while (true) {
                Http.Reply reply = Http.get(client, url, Duration.ofSeconds(10));
                polls++;
                String status;
                if (reply.status() == 200) {
                    status = Json.stringValue(reply.body(), "status");
                    if (status == null) {
                        status = "unreadable";
                    }
                } else {
                    status = "http_" + reply.status();
                }
                if (first == null) {
                    first = status;
                }
                last = status;
                boolean inFlight = status.equals("CREATED") || status.equals("PENDING");
                if (!inFlight || System.nanoTime() >= deadline) {
                    break;
                }
                long leftMs = Math.max(1, (deadline - System.nanoTime()) / 1_000_000L);
                Thread.sleep(Math.min(intervalMs, leftMs));
            }
        } finally {
            client.close();
        }
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000L;
        out.println("first_status=" + first);
        out.println("final_status=" + last);
        out.println("polls=" + polls);
        out.println("elapsed_ms=" + elapsedMs);
        return 0;
    }
}
