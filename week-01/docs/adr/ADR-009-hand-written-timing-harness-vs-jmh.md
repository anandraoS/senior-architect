# ADR-009: Hand-written timing harness for the lookup comparison instead of JMH

## Status

- Decision status: ACCEPTED for Week 01, scoped to "indicative, direction-only" results.
- Evidence status: GENERATED / NOT EXECUTED. No timing was taken.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-005](ADR-005-inverted-index-vs-linear-scan.md), [ADR-008](ADR-008-jfr-as-the-profiler.md), [ADR-010](ADR-010-custom-load-generator-vs-k6-jmeter.md).

## Context

### Business context

Scenario S01-09 shows that looking up a book by SKU in an `ArrayList` is O(N) while a `HashMap` is expected O(1), and that an `ArrayList` accessed by position is also O(1), which is why it remains the right structure for iteration and positional access. The point is choosing a structure by access pattern, with a number the learner can see. Microbenchmarks are famously easy to get wrong (JIT warm-up, dead-code elimination, constant folding, cache effects), so the method matters as much as the result.

### Functional requirements

- Time three patterns on the same synthetic books: `arraylist_scan` (linear scan by SKU), `hashmap_get`, `arraylist_index` (by position).
- Report minimum, mean and maximum nanoseconds per lookup over several rounds, plus a checksum.
- Parameters: `--size` (100..2,000,000), `--lookups` (1..1,000,000), `--rounds` (1..20).

### Non-functional requirements

- Runs offline with the JDK only; no extra dependency or annotation processor.
- Readable in one file so the learner can see exactly what is timed.
- Honest labelling: results are INDICATIVE, never a benchmark.

### Constraints

- No dependency beyond Spring Boot starters in the POM (ADR-002).
- Generation is static: no JMH archetype could be resolved or run.
- Same laptop runs everything; background load unknown.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Hand-written harness (`LookupBenchmark`): one discarded warm-up round, N measured rounds, checksum printed, `System.nanoTime` around each batch | Yes (chosen) | No dependency, transparent, adequate to show a difference of orders of magnitude. Limits documented. |
| B. JMH (`jmh-core` plus annotation processor, forks, `Blackhole`) | Yes | The correct tool for rigorous numbers: forked JVMs, controlled warm-up, dead-code protection, statistical output. Rejected for Week 01 because it adds a build dependency and plugin configuration that could not be verified offline; designated as the follow-up whenever a decision depends on a ratio smaller than about an order of magnitude. |
| C. JUnit test with timing assertions | Yes | Rejected: timing assertions in unit tests are flaky by construction; the project keeps correctness assertions and performance experiments separate. |
| D. JFR alone | Weak | Rejected: JFR attributes CPU, it does not time an isolated operation. |
| E. Time a request over HTTP | Yes | Rejected: framework and network noise swamp a 10-microsecond difference; used for search in S01-04 where the difference is large. |

## Decision

Use a small hand-written harness (`LookupBenchmark`, wrapper `scripts/lookup-bench.sh`) for S01-09, discard the first round, repeat the measured rounds, print a checksum so the JIT cannot eliminate the work, and label every figure INDICATIVE. State in the documents that JMH is the rigorous alternative and name the conditions under which it must replace the harness.

## Consequences

### Benefits

- Zero setup; the learner reads the whole method in 100 lines.
- The scripted assertions check ordering only (hash lookup and index access faster than the scan, checksum present), not magnitudes, so the scenario stays robust.

### Costs

- Remaining distortions the harness cannot rule out: on-stack replacement of the timed loops, a single JVM so profile pollution between the three patterns, loop-invariant code motion, CPU frequency changes on a passively cooled laptop, and integer-nanosecond rounding of means.
- Single batch per pattern per round; no confidence intervals.

### Risks

- A learner quotes the ratio as a benchmark. Mitigation: every document labels it INDICATIVE, and `S01-09.sh` prints "INDICATIVE, hand-written harness".
- Over-fitting to the synthetic keys (`positions[i] = (i * 7919) mod size`): scan cost depends on the average position of the keys.

### Failure modes

- Hash mean rounds to 0 ns on an unusually fast run: the scenario prints "n/a" for the ratio instead of dividing by zero, and the "faster than" assertion still holds, but the ratio is then uninformative; raise `--lookups` or use JMH.
- Dead-code elimination if the checksum were removed: the scan or hash loop could vanish and report absurd values.

### Operational burden

None beyond running the script. Any decision with business impact must be backed by a JMH run or a production-like load test.

## Reversibility and migration trigger

- Reversibility: HIGH. Replacing the harness with JMH changes one class and one script; the scenario's assertions remain valid.
- Migration trigger to JMH: (1) a decision depends on a ratio below about 10x; (2) the learner needs confidence intervals; (3) the build gains a verified JMH setup. Mark the migration as a pending experiment in [11-PERFORMANCE.md](../11-PERFORMANCE.md) section 12.

## Evidence or pending experiment

- Scenario S01-09 (`bash scripts/run-scenario.sh S01-09`). Assertions: scan slower than hash and index, checksum printed. PREDICTED to pass, not run.
- Comparison design and blank results table: [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md) CMP-01.
- Pending experiment: the same three patterns under JMH with forks and `Blackhole`. Not generated. Compare the JMH ratio with the harness ratio and record the discrepancy.
