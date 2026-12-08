# ADR-007: G1 as the default collector, generational ZGC as a measured comparison

## Status

- Decision status: ACCEPTED for Week 01 (the default is a choice of convenience and safety, not a verdict).
- Evidence status: GENERATED / NOT EXECUTED. No GC log exists. No winner is asserted anywhere in the scripts.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-lts.md), [ADR-006](ADR-006-bounded-lru-cache-with-leaky-baseline.md), [ADR-008](ADR-008-jfr-as-the-profiler.md).

## Context

### Business context

Collector choice trades throughput, pause time, CPU and memory footprint. Teams pick a collector from folklore ("ZGC is always better", "G1 is always fine"); the cost is either latency spikes on a pause-sensitive service or wasted CPU and memory on a small one. The lab compares both on the same bounded heap and workload so the learner practises deciding from evidence.

### Functional requirements

- `scripts/start.sh --gc g1|zgc` starts the service under either collector with identical heap (`-Xms` equals `-Xmx`).
- `scripts/gc-compare.sh` runs the standalone `GcWorkload` under both collectors with identical heap, live set, threads and duration, writing separate GC logs (`.run/logs/gc-compare-g1.log`, `.run/logs/gc-compare-zgc.log`) and result files.
- GC logging via `scripts/start.sh --gc-log FILE` using `-Xlog:gc*:file=FILE:time,uptime,level,tags` (FILE is the path passed to `--gc-log`).

### Non-functional requirements

- Fair comparison: same JVM, same heap, same workload, run sequentially (one JVM at a time) on a laptop with 8 cores shared with the load generator.
- Honest reporting: pause figures from GC beans and from logs are collector-specific; the log is the authority.
- Safety: bounded heap (default 512m) and bounded duration (5 to 300 seconds) so the host cannot be exhausted.

### Constraints

- Java 21: generational ZGC requires `-XX:+UseZGC -XX:+ZGenerational` (ADR-001); without the second flag Java 21 selects non-generational ZGC.
- Passively cooled Apple M1: thermal throttling distorts long runs ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 14.2).
- Heap is small (512 MiB) by design; production heaps are larger and results will not transfer.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. G1 default, with generational ZGC compared on demand | Yes (chosen) | G1 is the JDK's default on a machine of this size (UNVERIFIED; check the JVM's ergonomic selection), well understood, balanced. ZGC is the contrast for pause sensitivity. |
| B. Generational ZGC default | Yes | Rejected as default: on a small heap with few spare cores, concurrent GC threads compete with the application; a lab whose main subject is something else should start from the common baseline. |
| C. Non-generational ZGC | Yes | Rejected: less relevant on Java 21 once the generational variant exists; would add a third arm to a two-way comparison. |
| D. ParallelGC | Yes | Rejected as an arm: throughput collector with long pauses on larger heaps; useful for batch workloads, not part of the specified comparison (G1 versus ZGC). Can be added with one extra `run_one` line in `gc-compare.sh`. |
| E. Shenandoah | Conditional | Rejected: not present in every JDK distribution (vendor-dependent; UNVERIFIED), which breaks reproducibility. |
| F. SerialGC | Yes | Rejected: single-threaded; relevant only for tiny containers. |

## Decision

The service runs under G1 (`-XX:+UseG1GC`) unless `--gc zgc` is passed. G1 versus generational ZGC is compared under an identical bounded heap with `scripts/gc-compare.sh` (scenario S01-03) and, optionally, with the full service (`scripts/start.sh --gc zgc` plus the load commands of CMP-02). No collector is declared the winner; the scripted assertions check only that both runs completed and that each GC log shows the intended collector.

## Consequences

### Benefits

- A safe, repeatable A/B experiment with logs retained for later analysis in a GC log viewer.
- The learner sees both a throughput view (`ops_per_sec`) and a latency view (`op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`) from the same run.

### Costs

- Result resolution is coarse: `GcWorkload` histograms operation latency in power-of-two microsecond buckets and reports upper bounds, so differences of less than a factor of two are invisible.
- A 10-second default run (S01-03) is short; JIT warm-up and heap sizing are not separated (the workload has no explicit warm-up).

### Risks

- Misreading: pause counts from MXBeans differ in meaning between collectors; `gc-compare.sh` prints a note saying so.
- A defect found in review, now FIXED in the code (static, not executed; [17-VERIFICATION.md](../17-VERIFICATION.md) section 8 item 35): `GcWorkload` used to keep the original live-set list reachable, so replaced blocks might not become garbage and the live set could grow during a run. The code now sets the list variable to `null` after copying it to the array. Until a run confirms it, still read heap-after-GC in the log before trusting a comparison. UNVERIFIED.
- Results from a 512 MiB heap do not predict behaviour at multi-gigabyte heaps.

### Failure modes

- `-XX:+ZGenerational` rejected by a later JDK or a vendor build: the ZGC arm fails at start; `gc-compare.sh` exits with the JVM's error.
- `OutOfMemoryError` in the workload if the live set plus garbage exceeds the heap: the script stops under `set -e`; reduce `--live-mb`.
- Thermal throttling during the second run biases against whichever collector runs second (G1 runs first in `gc-compare.sh`).

### Operational burden

Low in the lab. In production: keep JVM flags in version control, track pause p99 and allocation stalls, retest after JDK upgrades.

## Reversibility and migration trigger

- Reversibility: HIGH. The collector is two JVM flags, changeable at the next restart with no code change.
- Migration trigger from G1 to ZGC: measured pause p99 above the latency SLO after tuning, with enough CPU and heap headroom; in the lab, only a measurement (not folklore) triggers it. Trigger back: concurrent GC CPU cost visible as throughput loss or allocation stalls.
- Path details: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-F).

## Evidence or pending experiment

- Scenario S01-03 (10 s each, heap 512m, live set 128 MiB, 2 threads): assertions are completion and collector identity only.
- Checks: C-04 (ZGC flags accepted).
- Comparison design, blank results table and counterexamples: [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md) CMP-02.
- Foundation context: [TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (G1 and ZGC rows for Week 01, "pending: not executed").
