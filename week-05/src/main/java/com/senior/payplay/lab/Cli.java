package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;

/**
 * Command line entry point and dispatcher of the PayPlay lab tool (JDK classes only: no Jackson, no Spring).
 * GENERATED / NOT EXECUTED.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.payplay.lab.Cli <command> [options]} with the commands
 * {@code duplicates}, {@code webhook}, {@code timeline} and {@code changecost}.
 *
 * <p>Output convention: standard output carries only {@code key=value} lines, one per line, and, when the command ran
 * to completion, a final {@code result=done}; diagnostics go to standard error. Exit status: 0 when the command ran
 * (even when the gateway answered with an error status: the scenario judges it), 2 for a usage error (unknown command
 * or option, value out of range, a target that is not 127.0.0.1 or localhost, a bad secret file), 3 when a request
 * could not be made (connection refused, timeout) or another unexpected exception occurred. {@code --help} prints the
 * usage text on standard output and exits with 0 (no {@code result=done}).
 *
 * <p>Safety rules: the tool only targets the local machine ({@link Loopback}); the webhook secret is read from a file,
 * never from the command line, and is never printed.
 *
 * <p>Pattern: a plain Command dispatcher; {@link #run} is what the tests call, with their own streams.
 */
public final class Cli {

    private static final String USAGE = String.join(System.lineSeparator(),
            "usage: Cli <command> [options]",
            "commands:",
            "  duplicates --base URL --count N --mode same-key|different-keys [--order O1]",
            "             [--method CARD|UPI|WALLET] [--instrument TEXT] [--concurrency C] [--amount MINOR]",
            "  webhook    --base URL --merchant-ref PAY-000001 --event payment.succeeded|payment.declined|payment.failed",
            "             --event-id ID (--secret-file FILE | --bad-signature) [--provider upinet]",
            "  timeline   --base URL --payment-id PAY-000001 [--timeout-ms 5000] [--interval-ms 50]",
            "  changecost --root DIR",
            "output: key=value lines on stdout, final line result=done; diagnostics on stderr",
            "exit status: 0 ok, 2 usage error, 3 a request could not be made",
            "hosts for --base must be 127.0.0.1 or localhost");

    private Cli() {
    }

    /** Process entry point: runs the command and exits with its status. */
    public static void main(String[] args) {
        int status = run(args, System.out, System.err);
        System.out.flush();
        System.err.flush();
        System.exit(status);
    }

    /**
     * Runs one command line.
     *
     * @param args the command followed by its options
     * @param out  receives the {@code key=value} lines
     * @param err  receives usage text on errors and all diagnostics
     * @return the exit status: 0, 2 or 3
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 0) {
            err.println("error: missing command");
            err.println(USAGE);
            return 2;
        }
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                out.println(USAGE);
                out.flush();
                return 0;
            }
        }
        String command = args[0];
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        try {
            int status;
            switch (command) {
                case "duplicates" -> status = DuplicatesCommand.run(rest, out, err);
                case "webhook" -> status = WebhookCommand.run(rest, out, err);
                case "timeline" -> status = TimelineCommand.run(rest, out, err);
                case "changecost" -> status = ChangeCostCommand.run(rest, out, err);
                default -> {
                    err.println("error: unknown command: " + printable(command));
                    err.println(USAGE);
                    return 2;
                }
            }
            if (status == 0) {
                out.println("result=done");
            }
            out.flush();
            return status;
        } catch (Args.UsageException e) {
            err.println("error: " + e.getMessage());
            err.println("run with --help for the usage");
            return 2;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            err.println("error: interrupted");
            return 3;
        } catch (IOException e) {
            // connection refused, timeout, reset: the request could not be made
            err.println("error: request failed: " + e.getClass().getSimpleName());
            return 3;
        } catch (Exception e) {
            err.println("error: unexpected " + e.getClass().getSimpleName());
            return 3;
        }
    }

    /** Keeps a user-supplied word harmless in a diagnostic: printable ASCII only, at most 40 characters. */
    private static String printable(String text) {
        String cleaned = text.replaceAll("[^\\x20-\\x7E]", "?");
        return cleaned.length() <= 40 ? cleaned : cleaned.substring(0, 40);
    }
}
