package com.senior.payplay.lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Test helper: runs {@link Cli#run} with captured streams and parses the {@code key=value} output. Not a test class.
 * GENERATED / NOT EXECUTED.
 *
 * <p>The parsed map keeps the FIRST value of a key, like the shell helper {@code kv} of the scenarios: the webhook
 * command prints its own {@code result=...} line before the dispatcher's final {@code result=done}.
 */
final class LabTestSupport {

    private LabTestSupport() {
    }

    /** Exit status, raw stdout, raw stderr, the output lines and the parsed key=value lines (first value wins). */
    record Result(int status, String stdout, String stderr, List<String> lines, Map<String, String> values) {
        String get(String key) {
            return values.get(key);
        }

        String lastLine() {
            return lines.isEmpty() ? "" : lines.get(lines.size() - 1);
        }
    }

    static Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status;
        try (PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
             PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            status = Cli.run(args, outStream, errStream);
        }
        String stdout = out.toString(StandardCharsets.UTF_8);
        String stderr = err.toString(StandardCharsets.UTF_8);
        List<String> lines = stdout.isEmpty() ? List.of() : Arrays.asList(stdout.split("\\R"));
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.putIfAbsent(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return new Result(status, stdout, stderr, lines, values);
    }
}
