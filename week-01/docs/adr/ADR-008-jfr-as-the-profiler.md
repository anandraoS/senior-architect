# ADR-008: Java Flight Recorder as the profiler for CPU and allocation analysis

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. The text layout of `jfr print` that `scripts/jfr-hotspots.sh` parses is UNVERIFIED on the Mac.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-lts.md), [ADR-005](ADR-005-inverted-index-vs-linear-scan.md), [ADR-007](ADR-007-g1-default-with-zgc-comparison.md), [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md).

## Context

### Business context

"The service is slow" and "the heap is churning" are not actionable. A profile names the method or allocation site so the fix targets the real cause instead of a guess. The profiler must be available on the learner's Mac without installing anything and safe to leave on in production-like settings.

### Functional requirements

- CPU profile: `jdk.ExecutionSample` stacks, summarised as top frames and as application frames present in the sampled stacks (S01-04).
- Allocation profile: `jdk.ObjectAllocationSample` stacks and allocated classes (S01-06).
- Capture at start-up (`scripts/start.sh --jfr .run/FILE.jfr`, written when the JVM exits) and summarise with `scripts/jfr-hotspots.sh FILE.jfr cpu|alloc|summary`.
- Complementary views: thread dumps (`scripts/thread-dump.sh`, S01-05), GC logs (`--gc-log`), class histograms (`jcmd PID GC.class_histogram`, S01-01).

### Non-functional requirements

- Low overhead; sampling rather than instrumenting.
- Ships with the JDK; works on macOS Apple Silicon.
- Output can be inspected by script and by a GUI (JDK Mission Control reads the same file).
- Recordings must be treated as sensitive: they can contain the process environment (see Consequences).

### Constraints

- Nothing may be installed (generate, do not install).
- `FILE` must live under `.run/` and match a safe character set (`start.sh` validation).
- Java 21 (`jfr` and `jcmd` from the same JDK; check C-18).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. JFR (bundled), `settings=profile`, `dumponexit=true` | Yes (chosen) | Built in, low overhead, covers CPU samples, allocation samples, GC and lock events in one file, readable with the bundled `jfr` tool and with JMC. |
| B. async-profiler | Yes | Excellent flame graphs; rejected as the primary tool because it is a separate native install and its macOS Apple Silicon support and permissions would need verification. Named as a production alternative in CMP-05. Not executed. |
| C. VisualVM or JMC as the capture tool | Yes | JMC is retained as the GUI reader for JFR files; live attach tools were rejected as the primary path because they need a GUI and are not scriptable. |
| D. Commercial profilers (YourKit, JProfiler) | Yes | Rejected: licensing and installation; conceptual comparison only. |
| E. Repeated thread dumps ("poor man's profiler") | Yes | Kept as a complement (S01-05), rejected as the CPU profiler: low sample count, no allocation view. |
| F. Metrics only (Micrometer, actuator) | Yes | Kept for trend signals (heap, GC), rejected as the profiler: metrics say that something is slow, not where. |
| G. Bytecode instrumentation or APM agent | Yes | Rejected: higher overhead and distortion; not needed for the questions asked. |

## Decision

Use JFR with the `profile` settings for CPU and allocation analysis, started with the JVM through `scripts/start.sh --jfr` (dump on exit), summarised with `scripts/jfr-hotspots.sh`. Use thread dumps and GC logs as complementary tools. Name async-profiler and others in the comparison document, but do not depend on them.

## Consequences

### Benefits

- One tool, no installation, scriptable summary with an assertion on the top frames (S01-04 asserts `LinearBookSearch.search` appears; S01-06 asserts `LabController.allocate` appears; both PREDICTED).
- Allocation sampling (`jdk.ObjectAllocationSample`) shows who allocates without the cost of tracing every allocation.

### Costs

- Sampling resolution: the `profile` settings sample execution at a fixed interval (about 10 to 20 ms per the JDK settings; verify), so short runs produce few samples. S01-04 records about 24 seconds of load across both engines.
- The awk parser in `jfr-hotspots.sh` depends on the textual layout of `jfr print` (a line `stackTrace = [`, frames, a closing `]`). A JDK change breaks it silently into "no samples" (C-05).
- Stack depth: plain `jfr print` shows only the top frames of each stack by default (5), so the application frame could fall below the cut (defect item 1 of [17-VERIFICATION.md](../17-VERIFICATION.md) section 8). `scripts/jfr-hotspots.sh` now passes `--stack-depth 64` (FIXED in the code, static and not executed; verify the option on the Mac, check C-05); a stack deeper than 64 frames is still truncated.

### Risks

- Sensitive data: a JFR file includes environment variable events. `scripts/start.sh` hands the admin token to the JVM through `BOOKNEST_ADMIN_TOKEN`, so a recording can contain it (check C-13). Treat everything under `.run/` as sensitive; delete with `bash scripts/reset.sh --yes`.
- The recording is written only when the JVM exits; a SIGKILL before the dump loses it (C-20). `scripts/stop.sh` sends SIGTERM first for that reason.

### Failure modes

- Empty recording: the scenario assertion "JFR recorded CPU samples" fails (recording too short or the event is disabled).
- Parser mismatch: samples present in `jfr print` output but `execution_samples=0`.
- Attribution error: inlining and JIT-compiled frames can attribute cost to a caller; interpret top frames together with the inclusive application frames the script prints.

### Operational burden

Low. In production the same tool runs continuously at low overhead; recordings need a protected store and a review for sensitive data before sharing.

## Reversibility and migration trigger

- Reversibility: HIGH. Profiles are an investigative tool; no code depends on JFR.
- Migration trigger to additional tools: flame graphs or wall-clock profiling needed (async-profiler); fleet-wide continuous profiling (a managed profiling service); JFR parse breakage on a new JDK (fall back to `jfr print` by hand or to JMC).
- See [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-A for JDK upgrades and the C-05 recheck).

## Evidence or pending experiment

- Scenarios S01-04 (CPU hotspot) and S01-06 (allocation analysis).
- Checks: C-05 (print layout), C-13 (token exposure through process listing and JFR environment events), C-18 (tools on `PATH` from the same JDK), C-20 (SIGTERM lets the JFR file be written).
- Comparison, commands and blank results: [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md) CMP-05. Security discussion: [12-SECURITY.md](../12-SECURITY.md).
