# ADR-010: Custom JDK-only load generator instead of k6 or JMeter for Week 01

## Status

- Decision status: ACCEPTED for Week 01 only. Later weeks that need heavier load profiles use k6 or JMeter (specification section 7A.D).
- Evidence status: GENERATED / NOT EXECUTED. The load generator has no automated test among the 68 tests; its behaviour is described from reading the source.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-009](ADR-009-hand-written-timing-harness-vs-jmh.md), [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md), [ADR-012](ADR-012-shell-scripts-maven-wrapper-bootstrap.md).

## Context

### Business context

Every scenario needs a repeatable, bounded, safe way to put load on the local service and read throughput, latency percentiles and error counts. The load model matters: a closed model hides overload (coordinated omission by construction), an open model exposes it. The lab also needs a guarantee that it can never be pointed at another machine.

### Functional requirements

- Closed model (`--users N`): N virtual users send the next request when the previous one finishes.
- Open model (`--mode open --rate R`): requests are scheduled at R per second regardless of responses; latency is measured from the intended send time; more than `--max-inflight` outstanding requests means further arrivals are dropped and counted as errors; `percentiles_optimistic=true` is printed when drops exist or when any timeout or connection error occurred.
- `--requests N` (closed only) for exact request counts; `--warmup`, `--duration`, `--timeout-ms`.
- URL placeholders `{n}` (sequence) and `{c}` (customer id 1..100).
- Output as key=value lines (`throughput_rps`, `p50_ms`, `p95_ms`, `p99_ms`, `errors`, `timeouts`, `dropped`, `generator_max_lag_ms`, status counts) for scripts to assert on.

### Non-functional requirements

- Loopback only: the target host must be `127.0.0.1`, `localhost` or `[::1]`, checked before any request after expanding placeholders; scheme must be `http`; credentials in the URL are refused.
- Hard bounds: users 1..64, rate 1..2000, duration 1..300 s, warm-up 0..60 s, max-inflight 1..1024, timeout 100..60,000 ms.
- No installation; runs from `target/classes` with `java -cp`.

### Constraints

- Nothing installed on the generation machine; nothing the learner must install for Week 01.
- The generator shares CPU and memory with the application and the profiler on one passively cooled laptop ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 14.1).
- Latency samples are kept in memory as a growable `long[]`, sorted once at the end.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Custom `LoadGenerator` in `lab/` (JDK `HttpClient`, platform threads for closed mode, virtual-thread executor for open mode) | Yes (chosen) | Zero install, built-in loopback guard, both models, intended-send-time latency, key=value output for assertions, the learner can read all of it. |
| B. k6 | Yes | Strong open-model executors and thresholds; rejected for Week 01 because it is a separate install (and scripting in JavaScript), unnecessary for a loopback lab with a few hundred requests per second. Required later by the specification (million-user labs). |
| C. Apache JMeter | Yes | Capable but heavy (JVM plus GUI or XML test plans); closed thread-group model by default. Rejected for Week 01. |
| D. wrk or wrk2 | Yes | wrk2 corrects coordinated omission; rejected because it is a native build and needs installation. |
| E. `curl` in a shell loop | Yes | Rejected as load tool: process spawn cost dominates; used only for sample requests and assertions. |
| F. `ab`, `hey`, `vegeta`, Gatling | Yes | Rejected: installation or Scala toolchain; no gain for this scope. |

## Decision

Use the custom `LoadGenerator` (wrapper `scripts/load.sh`) for all Week 01 scenarios. Keep the loopback guard and the numeric bounds as non-negotiable. Document its limits (below) and require every performance claim to state the model (closed or open), the rate or user count, the warm-up and whether the generator itself was healthy (`generator_max_lag_ms`, `dropped`).

## Consequences

### Benefits

- Safe by construction: it cannot target an external host and cannot exceed documented bounds.
- Open mode records latency from the intended send time, so queueing inside the generator is counted rather than hidden.
- Output is directly consumable by the scenario assertions (`kv "$LOAD" errors`).

### Costs

- It is hand-rolled: no HDR histogram, no steady-state detection, no distributed mode, no ramp profile. All samples are held in memory (about 8 bytes each), fine for the bounded run lengths.
- `throughput_rps` divides completed requests (any status code that returned) by measured seconds, so error responses count as completed throughput; read it together with `success_2xx` and `errors` (item 4 of [17-VERIFICATION.md](../17-VERIFICATION.md) section 8).
- The bound of 2,000 requests per second in open mode may be below the service's capacity for the indexed engine (see [19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md) section 6.1), so the open model cannot always saturate it from one laptop.
- Percentiles cover completed requests only; timeouts, connection errors and dropped arrivals have no latency sample. FIXED in the review round (static, not executed): `percentiles_optimistic=true` is now printed when `dropped > 0` OR `timeouts + connection_errors > 0` (item 3 of [17-VERIFICATION.md](../17-VERIFICATION.md) section 8), and statuses, timeouts and connection errors are counted only inside the measured window, with `sent` still counting every request (item 36). The flag is a warning, not a correction: the survivors' percentiles remain flattering. No automated test covers this accounting yet.

### Risks

- The generator saturating the laptop produces optimistic latencies. `generator_max_lag_ms` is the only warning in open mode; closed mode has no equivalent.
- MacOS default file-descriptor limit (check C-14) can cap open-mode concurrency near the default `--max-inflight 256`.
- No test exists for the generator (percentile arithmetic, loopback guard, placeholder expansion are unverified by automation). Listed as pending in [10-TESTING.md](../10-TESTING.md).

### Failure modes

- Non-loopback URL: refused with exit status 2 and a message.
- Server slower than the open-model rate: drops and `percentiles_optimistic=true`.
- Connection failures: counted under `status_connection_error` (measured window only), included in `errors`, and they also set `percentiles_optimistic=true`.

### Operational burden

Low: no tool installation. Documentation burden: the limits above must be repeated wherever results are interpreted ([11-PERFORMANCE.md](../11-PERFORMANCE.md)).

## Reversibility and migration trigger

- Reversibility: HIGH. Scenarios call `scripts/load.sh`; a k6 or JMeter wrapper could emit the same key=value lines.
- Migration triggers: need for ramping profiles, distributed generation or HDR percentiles; Weeks 02, 13, 15, 20 and 24 load labs (specified to use k6 or JMeter); suspicion that the generator is the bottleneck (`generator_max_lag_ms` large).
- See [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 6.

## Evidence or pending experiment

- Used by S01-01, S01-02, S01-04, S01-05, S01-06.
- Pending checks: C-14 (file-descriptor limit for open-model load). Pending test: unit tests for `LoadGenerator.requireLoopback`, `expand` and percentile selection.
- Pending experiment: run one identical closed-model workload through k6 and through `LoadGenerator` and compare p50 and p99 (not generated).
- Method background: [11-PERFORMANCE.md](../11-PERFORMANCE.md) (open versus closed, coordinated omission).
