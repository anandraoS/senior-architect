# ADR-016: A multi-module Maven build and bash scripts that select the runtime mode at start

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. No script was run, no module was built, and bash 3.2 and macOS tool behaviour (`lsof`, `nc`, `curl`, process groups) are UNVERIFIED (check C-16); Maven resolution of the pinned dependencies is UNVERIFIED (C-01, C-02). Limits: 17 section 8 items 19, 20, 21 and 22 (OPEN); items 24 and 27 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-005](ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md), [ADR-013](ADR-013-loopback-token-and-lab-endpoints.md), [ADR-015](ADR-015-webflux-variant-for-nonblocking-courier-dependency.md).

## Context

### Business context

The week compares three runtimes and several protocols with one slow downstream. A learner must be able to start exactly one runtime plus the simulator, switch runtimes in one command, run twelve scenarios that restart things by themselves, and always get back to a known state. That is operations work in miniature: reproducible start, bounded wait, clean stop, no leftover processes.

### Functional requirements

- Six Maven modules under one aggregator POM: `core`, `grpc-contract`, `tracking-mvc`, `tracking-reactive`, `courier-sim`, `lab-tools`.
- `bash scripts/build.sh` runs `mvn -q -Dmaven.test.skip=true package` once and checks the artefacts: `backend/tracking-mvc/target/tracking-mvc-1.0.0.jar`, `backend/tracking-reactive/target/tracking-reactive-1.0.0.jar`, `backend/courier-sim/target/classes`, `backend/lab-tools/target/classes` and `target/lib/*` (maven-dependency-plugin copy of the dependencies). Tests are neither compiled nor run there, so a broken test never blocks the lab.
- `bash scripts/start.sh --runtime mvc-platform|mvc-virtual|reactive [--tomcat-threads N] [--lab] [--tls] [--unbounded-courier] [--courier-delay-ms N] [--no-courier] [--grpc-off] [--heap 512m]`: validates before it builds or stops anything, stops a running tracking runtime, refuses a port held by a foreign process, starts the simulator, generates the token, starts the JVM and waits at most 60 seconds for REST, gRPC, TLS and courier. There is no `--port`: the ports are fixed (20401 to 20405).
- `stop.sh`, `health.sh`, `seed.sh`, `test.sh [--module NAME]`, `run-scenario.sh S04-NN|all|list`, `tls-setup.sh`, `courier.sh start|stop|delay N|stats|reset`, `grpc.sh`, `reset.sh --yes` (stops everything and deletes `.run/`, refusing anything that is not exactly `<project>/.run`).
- Scenarios that need another mode restart the runtime themselves and restore the default (`start.sh --lab`) in their exit trap.

### Non-functional requirements

- bash 3.2 compatible (the macOS default): no associative arrays, no `mapfile`; arrays are never empty under `set -u`.
- Secrets never on a command line; the JVM gets a scrubbed environment (ADR-013); `env.example` contains only two non-secret keys (`PARCELPATH_HEAP`, `PARCELPATH_TOMCAT_THREADS`) and is read as data, never sourced.
- Timed windows must not include a build: every script that needs a jar calls `ensure_built` first, which compares source and POM times with the artefacts.

### Constraints

- No Maven Wrapper is committed; `JAVA_HOME` is never read or changed (`java` and `mvn` on `PATH`; Java 21 is checked by `require_java21`).
- No Docker and no installation by the lab.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Multi-module Maven build, bash scripts, one runtime mode per start via flags (chosen) | Yes | Shared `core` without copy-paste, one build command, runtime choice is a flag; scripts are readable and auditable. |
| B. One module with Maven or Spring profiles | Yes | Fewer POMs; MVC, WebFlux and gRPC dependencies conflict on one class path (two web stacks cannot be one application type). |
| C. One Docker Compose service per runtime | Yes | Isolation and a production-like layout; needs Docker, which this week deliberately does not use. |
| D. A Makefile | Yes | Concise; bash 3.2 and make quirks on macOS add little over plain scripts. |
| E. Gradle | Yes | Flexible build; the curriculum standardises on Maven. |
| F. Run from the IDE only | No | Not reproducible, not scriptable, not testable by scenarios. |

Selection criteria, in order: (1) one runtime at a time, switched by a flag, (2) shared rules in a module without Spring, (3) no hidden global state (everything under `.run/`), (4) safe to run repeatedly.

## Decision

Option A.

- [Parent POM](../../pom.xml): `spring-boot-starter-parent:4.0.0`, imports `grpc-bom`, pins `protobuf-java`, surefire `forkCount` 1 with `reuseForks` true (Spring tests of a module share in-memory state per context and never run in parallel) and the system property `parcelpath.contracts.dir` (`${project.basedir}/../../contracts`).
- [build.sh](../../scripts/build.sh): one Maven invocation, artefact check, `touch` of the artefacts so `ensure_built` does not rebuild an unchanged tree; exits 1 with a pointer to checks C-01 and C-02.
- [start.sh](../../scripts/start.sh): the validation (runtime name, heap pattern, thread and delay ranges, `--unbounded-courier` needs `--lab`, `--tls` needs the mvc runtimes and the keystore files) happens before anything is built or stopped; the flags become non-secret `--parcelpath.*` and `--spring.threads.virtual.enabled` program arguments; state files `mode`, `port`, `lab`, `tls-enabled`, `grpc`, pids and logs live under `.run/` (item 24, FIXED in the files: the TLS flag file is `.run/tls-enabled`, `.run/tls/` is only the keystore directory); on failure it prints the last 30 log lines, stops what it started and exits 1.
- [test.sh](../../scripts/test.sh): `mvn -q test` or `-pl backend/NAME -am test`; the Spring tests start their own servers on ephemeral ports with a fake courier, so a running lab does not matter; ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `PB_*` are removed first.
- [run-scenario.sh](../../scripts/run-scenario.sh): `list`, a single id, or `all` (prepares each scenario, continues after a failure, prints a PASS, FAIL, SKIPPED table; exit 2 from a scenario, meaning precondition missing, counts as FAIL in `all`).
- Worked example: `bash scripts/start.sh --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500 --lab` is the second arm of S04-10; `bash scripts/start.sh --lab` restores the default.

## Rejected alternatives and reasons

- B: class-path and application-type conflicts.
- C: needs Docker; a later week.
- D and E: no gain for this project.
- F: not repeatable.

## Consequences

### Positive

- `core` is built and tested without Spring (`bash scripts/test.sh --module core`): the rules, cursor, budget and checker run in seconds.
- Switching runtime is one command; scenarios can compare runtimes by restarting and always restore the default.
- Failure is explicit: a start that does not become ready in 60 seconds stops everything it started and shows the log tail.

### Negative

- Maven needs network access on the first run (Boot, grpc-java, `protoc`, plugin binaries), and `-Dmaven.test.skip=true` means test code is not compiled by `build.sh`.
- Scripts are code to maintain: several defects came from them (items 24, 27 FIXED; items 19, 20, 21 OPEN). `health.sh` checks gRPC with a TCP connect, not `grpc-call` (item 19); `run-scenario.sh` cannot pass `--with-tests` to S04-11 (item 20); a missing `java`, `mvn` or `keytool` makes a scenario exit 1 (via `need_cmd`) not 2 and no scenario uses the SKIPPED convention (item 21).
- `HttpContractSuite` assumes a fresh fixture, so S04-11 relies on the restarts of the runner (item 22).
- The scripts target macOS and Linux; Windows needs Git Bash or WSL and is not verified here.

## Risks and failure modes

- A stale jar after a source change: `ensure_built` compares times, but a clock skew or a copied tree can defeat it; run `bash scripts/build.sh` explicitly.
- A port held by another process: `start.sh` refuses and prints the owner hint; `lsof` and `nc` behaviour on macOS is UNVERIFIED (C-16).
- A scenario interrupted midway leaves a non-default runtime running; the exit trap restores the default, and `bash scripts/reset.sh --yes` is the last resort.
- Bash 3.2 constructs that fail only on the Mac (an empty array under `set -u`, `local` in odd places); the scripts avoid the known ones but were not run.

## Operational burden

Medium for a lab: twelve scripts and twelve scenarios; each script has a header with usage, effects and exit status.

## Reversibility

HIGH: scripts are text; modules can be merged or split with limited POM changes.

## Evidence and verification

- No Java test exercises the scripts; the scenarios do, indirectly: S04-05, S04-08, S04-10, S04-11 and S04-12 restart the runtime themselves, and the PREDICTED execution of all scenarios is NOT RUN.
- Static review only: items 24 and 27 were found by reading the scripts and fixed in the files; neither fix is run.
- Pending checks: C-01, C-02, C-16, C-17.

## Migration trigger

Reconsider if: a CI runner without bash 3.2 behaviour issues becomes the main target (use bash 5 features or a Makefile); the project needs containers (Compose per runtime); the module count grows (a BOM module for versions); a wrapper becomes acceptable (add `mvnw` and pin the Maven version).

## Links

- [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-22 local orchestration)
- [../02-SETUP.md](../02-SETUP.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../10-TESTING.md](../10-TESTING.md), [../06c-SOURCE-LISTING-SCRIPTS.md](../06c-SOURCE-LISTING-SCRIPTS.md)
- Known limitations: [17 section 8 item 19](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md), [item 27](../17-VERIFICATION.md)
