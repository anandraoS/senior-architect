package com.senior.parcelpath.lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test helper: runs {@link Cli#run} with captured streams and parses the {@code key=value} output. Not a test class.
 * GENERATED / NOT EXECUTED.
 */
final class LabTestSupport {

    private LabTestSupport() {
    }

    /** Exit status, raw stdout, raw stderr and the parsed key=value lines of one run (last value wins per key). */
    record Result(int status, String stdout, String stderr, Map<String, String> values) {
        String get(String key) {
            return values.get(key);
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
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : stdout.split("\\R")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return new Result(status, stdout, stderr, values);
    }
}
