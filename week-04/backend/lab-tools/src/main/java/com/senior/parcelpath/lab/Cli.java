package com.senior.parcelpath.lab;

import java.io.PrintStream;

/**
 * Command line entry point and dispatcher of the ParcelPath lab tools. GENERATED / NOT EXECUTED.
 *
 * <p>Usage: {@code java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*"
 * com.senior.parcelpath.lab.Cli <command> [options]} with the commands {@code parity}, {@code connbench},
 * {@code grpcbench}, {@code serbench}, {@code slowload}, {@code abort}, {@code contract} and {@code grpc-call}.
 *
 * <p>Output convention: standard output carries only {@code key=value} lines and, when the tool run succeeded, a final
 * {@code result=done}; diagnostics go to standard error. Exit status: 0 when the tool ran to completion (even when it
 * reports {@code parity_ok=false} or {@code contract_ok=false}: the scenario decides), 2 for a usage error (unknown
 * command or option, value out of range, a target that is not 127.0.0.1 or localhost), 3 for an unexpected exception.
 * {@code --help} prints the usage text on standard output and exits with 0 (no {@code result=done}).
 *
 * <p>Safety rule: the tools only target the local machine; see {@link Loopback}. {@link #run} is also what the tests
 * call, with their own streams.
 */
public final class Cli {

    private static final String USAGE = String.join(System.lineSeparator(),
            "usage: Cli <command> [options]",
            "commands:",
            "  parity     --rest URL --grpc HOST:PORT [--parcels 100]",
            "  connbench  --mode h1-new|h1-keepalive|h2c|tls-h1-new|tls-h1|tls-h2 --base URL [--requests 200]",
            "             [--cacert PEM] [--parcel PP-000001]",
            "  grpcbench  --target HOST:PORT --mode reuse|new-channel [--requests 200]",
            "  serbench   [--events 20] [--iterations 20000]",
            "  slowload   --base URL --requests N --concurrency C [--deadline-ms D] [--parcel PP-000050]",
            "             [--client-timeout-ms 8000]",
            "  abort      --base URL --requests K --abort-after-ms X [--deadline-ms D] [--parcel PP-000050]",
            "  contract   --base URL --contracts DIR [--mutate]",
            "  grpc-call  --target HOST:PORT --method GetTracking|ListHistory|GetEta --parcel ID [--limit N]",
            "             [--cursor C] [--deadline-ms D] [--cancel-after-ms X]",
            "output: key=value lines on stdout, final line result=done; diagnostics on stderr",
            "exit status: 0 ok, 2 usage error, 3 unexpected error",
            "hosts for --base/--rest/--target/--grpc must be 127.0.0.1 or localhost");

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
        String command = args[0];
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                out.println(USAGE);
                out.flush();
                return 0;
            }
        }
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        try {
            int status;
            switch (command) {
                case "parity":
                    status = ParityCommand.run(rest, out, err);
                    break;
                case "connbench":
                    status = ConnBenchCommand.run(rest, out, err);
                    break;
                case "grpcbench":
                    status = GrpcBenchCommand.run(rest, out, err);
                    break;
                case "serbench":
                    status = SerBenchCommand.run(rest, out, err);
                    break;
                case "slowload":
                    status = SlowLoadCommand.run(rest, out, err);
                    break;
                case "abort":
                    status = AbortCommand.run(rest, out, err);
                    break;
                case "contract":
                    status = ContractCommand.run(rest, out, err);
                    break;
                case "grpc-call":
                    status = GrpcCallCommand.run(rest, out, err);
                    break;
                default:
                    err.println("error: unknown command: " + printable(command));
                    err.println(USAGE);
                    return 2;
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
        } catch (Exception e) {
            err.println("error: unexpected " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return 3;
        }
    }

    /** Keeps a user-supplied word harmless in a diagnostic: printable ASCII only, at most 40 characters. */
    private static String printable(String text) {
        String cleaned = text.replaceAll("[^\\x20-\\x7E]", "?");
        return cleaned.length() <= 40 ? cleaned : cleaned.substring(0, 40);
    }
}
