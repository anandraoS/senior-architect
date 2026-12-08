# ADR-013: No containers in Week 01

## Status

- Decision status: ACCEPTED for Week 01. Superseded in intent from Week 02 onward, where PostgreSQL and other dependencies run in containers.
- Evidence status: GENERATED / NOT EXECUTED. The container-related claims below are reasoning, not measurements.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-in-memory-catalogue-no-database.md), [ADR-007](ADR-007-g1-default-with-zgc-comparison.md), [ADR-012](ADR-012-shell-scripts-maven-wrapper-bootstrap.md).

## Context

### Business context

Week 01 teaches how the JVM behaves: heap sizing, garbage collection, JIT, profiling, thread states. Those results depend on how much memory and CPU the JVM sees and on how the operating system schedules it. Containers, especially on macOS where Docker runs inside a Linux virtual machine, change both, and they are the subject of Week 17.

### Functional requirements

- Every scenario starts its own JVM process on the host, with explicit `-Xms`/`-Xmx` and collector flags.
- Heap-after-GC, GC logs, thread dumps and JFR recordings are read from that process through `jcmd` and the `.run/` folder.
- No dependency other than the service itself (ADR-003).

### Non-functional requirements

- Direct, honest JVM measurements: the heap limit is the flag that was passed, not a cgroup-derived ergonomic default.
- Low setup burden: reuse the installed JDK and Maven; no image pulls, no VM sizing.
- Disposable, bounded failure injection (64 MiB drill JVM) that cannot affect other workloads.

### Constraints

- Generate, do not install: nothing may be installed on the generation machine, and the learner's machine is a single 16 GB laptop where Docker Desktop would take a fixed slice of RAM.
- Docker on macOS adds a virtual machine layer; memory and CPU limits apply to that VM and file sharing and networking add overhead ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 14.1).
- The curriculum introduces containers deliberately at Week 17 (Compose versus kind or k3d).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Run everything on the host JVM (chosen) | Yes | Fewest moving parts; JVM flags map one-to-one to observed behaviour; failure injection is a plain process. |
| B. Package the app as a container image and run it with Docker Compose | Yes | Rejected: introduces the Docker VM, cgroup ergonomics (`MaxRAMPercentage`, CPU quotas) and image build steps that would confound GC and CPU comparisons; adds disk and RAM cost; teaches nothing Week 01 needs. |
| C. Testcontainers for integration tests | Yes | Rejected: the integration tests use Spring's own random-port server and an in-memory catalogue; there is no external dependency to containerise. |
| D. Dev container or VM for tool isolation | Yes | Rejected: heavier than the problem; the scripts already isolate state in `.run/`. |
| E. Build an image with Jib or buildpacks (without running it) | Yes | Rejected: unrunnable without installing tooling; no scenario would use it. |

## Decision

Week 01 uses no containers: no Dockerfile, no Compose file, no Testcontainers. The application and all lab tools run as host JVM processes with explicit flags. Container behaviour of the JVM is acknowledged as a gap (below) and deferred to Week 17.

## Consequences

### Benefits

- Heap limits, GC choice and flags are exactly those written in the command, so scenario thresholds can be reasoned about directly.
- Start-up in seconds; no image downloads; no extra daemon memory.
- The disposable OOM drill and every other fault injection are plain processes bounded by `-Xmx`, a duration or a safety cap, with a trap-based cleanup.

### Costs

- Not demonstrated: container-aware JVM sizing (percent-of-RAM heap, CPU quotas affecting GC thread counts), container OOM kills versus Java `OutOfMemoryError`, and image-level concerns (base image, non-root user, health probes). These are labelled "not demonstrated" in `04-CONCEPTS.md` and covered in Week 17.
- No isolation from other host software: results are affected by whatever else runs on the Mac.

### Risks

- A learner may assume a heap value measured on the host holds inside a container. The documents state that ergonomics differ and that results must be re-measured there ([14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)).
- Port 20101 may collide with another local program (`start.sh` checks and refuses).

### Failure modes

- Host memory pressure from other applications distorts GC and latency results; mitigate by closing other applications and recording the environment in the run header ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 15.1).
- Leftover process after a failed script: `stop.sh` handles the pid file; `reset.sh --yes` removes `.run/`.

### Operational burden

Lowest of the options. The same commands run on any macOS or Linux host with a JDK 21.

## Reversibility and migration trigger

- Reversibility: HIGH. The service is a plain executable jar with loopback binding; a Dockerfile can be added later without code change (the bind address would need to become configurable for container networking, which is a deliberate security decision to be taken then).
- Migration trigger: Week 17 (container orchestration labs); a need to demonstrate container-aware JVM ergonomics or container OOM behaviour; any dependency that is only available as a container (PostgreSQL from Week 02).
- Path: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 2 (evolution map) and [14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md).

## Evidence or pending experiment

- Not applicable as an executed experiment: this ADR records a deliberate omission. The supporting check is that every scenario script (S01-01 .. S01-10) starts only host JVM processes through `scripts/start.sh`, `scripts/gc-compare.sh`, `scripts/oom-drill.sh` or `scripts/lookup-bench.sh`, which can be verified by reading them.
- Pending experiment (Week 17): run the same service in a container with a memory limit and compare the JVM's default heap and GC ergonomics with the explicit flags used here. Not generated for Week 01.
- Foundation context: [CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (container orchestration entry) and [ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).
