package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.contract.ContractChecker;
import com.senior.parcelpath.core.contract.HttpContractSuite;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code contract}: runs the REST contract against a running runtime and checks the consumer contracts.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Three kinds of check are executed and counted in {@code checks}: the core {@code HttpContractSuite} (one check
 * unit: it returns only the list of failures, so its internal number of assertions is not visible here), then the
 * consumer contract {@code consumer-v1-tracking.json} against {@code GET tracking PP-000050} and
 * {@code consumer-v1-history.json} against {@code GET history PP-000050}, both read from {@code --contracts}. Every
 * failure text is printed as one {@code failure=...} line and counted in {@code failures}; {@code contract_ok} is true
 * when there is none.
 *
 * <p>With {@code --mutate} one more check runs: the live tracking JSON is parsed, the top-level property
 * {@code status} is renamed to {@code state} (a breaking change for the v1 consumer) and the consumer checker must
 * report at least one failure: {@code mutation_detected=true}. The failures of that mutated check are expected and do
 * not count in {@code failures}.
 */
final class ContractCommand {

    private static final String PARCEL = "PP-000050";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private ContractCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("base", "contracts"), Set.of("mutate"));
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        Path contractsDir = contractsDirectory(args.required("contracts"));
        boolean mutate = args.flag("mutate");

        String trackingContract = readContract(contractsDir, "consumer-v1-tracking.json");
        String historyContract = readContract(contractsDir, "consumer-v1-history.json");

        List<String> failures = new ArrayList<>();
        int checks = 0;
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        String liveTracking = null;
        try {
            // 1. the full REST behaviour suite of the core module; no courier token is passed (null), the lab tool
            //    never handles the token
            checks++;
            failures.addAll(HttpContractSuite.run(base.url(), null));

            // 2. consumer contract for tracking
            checks++;
            liveTracking = fetch(client, base, "/api/v1/parcels/" + PARCEL + "/tracking", failures, "tracking");
            if (liveTracking != null) {
                failures.addAll(ContractChecker.check(trackingContract, liveTracking));
            }

            // 3. consumer contract for the first history page
            checks++;
            String liveHistory = fetch(client, base, "/api/v1/parcels/" + PARCEL + "/history", failures, "history");
            if (liveHistory != null) {
                failures.addAll(ContractChecker.check(historyContract, liveHistory));
            }
        } finally {
            client.close();
        }

        boolean mutationDetected = false;
        if (mutate) {
            checks++;
            if (liveTracking == null) {
                err.println("contract: no live tracking JSON, the mutation check cannot run");
            } else {
                String mutated = mutateRenameStatus(liveTracking);
                mutationDetected = !ContractChecker.check(trackingContract, mutated).isEmpty();
            }
        }

        out.println("checks=" + checks);
        out.println("failures=" + failures.size());
        out.println("contract_ok=" + failures.isEmpty());
        if (mutate) {
            out.println("mutation_detected=" + mutationDetected);
        }
        for (String failure : failures) {
            out.println("failure=" + Json.oneToken(failure, 300));
        }
        return 0;
    }

    /**
     * Renames the top-level property {@code status} to {@code state}, keeping every other property and the order. The
     * text is parsed and written again (a textual replace of {@code "status":} would also hit the nested
     * {@code lastEvent.status}).
     *
     * @throws IllegalStateException when the JSON object has no top-level {@code status}
     */
    static String mutateRenameStatus(String json) {
        Map<String, Object> original = Json.parseObject(json);
        if (!original.containsKey("status")) {
            throw new IllegalStateException("no top-level status property to rename");
        }
        Map<String, Object> mutated = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : original.entrySet()) {
            mutated.put(entry.getKey().equals("status") ? "state" : entry.getKey(), entry.getValue());
        }
        return Json.write(mutated);
    }

    private static Path contractsDirectory(String text) {
        Path dir;
        try {
            dir = Path.of(text);
        } catch (InvalidPathException e) {
            throw new Args.UsageException("--contracts is not a valid path");
        }
        if (!Files.isDirectory(dir)) {
            throw new Args.UsageException("--contracts must be an existing directory");
        }
        return dir;
    }

    private static String readContract(Path dir, String fileName) throws IOException {
        Path file = dir.resolve(fileName);
        if (!Files.isRegularFile(file)) {
            throw new Args.UsageException("contract file missing: " + fileName);
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /** GET on the base; returns the body for a 200, otherwise adds a failure text and returns null. */
    private static String fetch(HttpClient client, Loopback.Base base, String path, List<String> failures,
                                String label) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base.url() + path))
                .timeout(TIMEOUT).header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                failures.add(label + ": HTTP " + response.statusCode() + " instead of 200");
                return null;
            }
            return response.body();
        } catch (IOException e) {
            failures.add(label + ": request failed (" + e.getClass().getSimpleName() + ")");
            return null;
        }
    }
}
