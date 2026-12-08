# ADR-001: Java 21 (LTS) as the language and runtime level

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. No JDK was run while writing this record. Claims about JDK behaviour are marked UNVERIFIED until the checks below are executed on the Mac.
- Decided: 2026-12-07 (generation date). Owner: curriculum author. Applies to every later week unless a later ADR supersedes it.
- Related: [ADR-002](ADR-002-spring-boot-4-spring-mvc.md), [ADR-007](ADR-007-g1-default-with-zgc-comparison.md), [ADR-008](ADR-008-jfr-as-the-profiler.md), [ADR-013](ADR-013-no-containers-in-week-01.md).

## Context

### Business context

BookNest is a fictional online bookstore used as a JVM performance laboratory. The learner needs one stable, long-supported Java release so that every command in the Week 01 documents behaves the same on the personal Apple Silicon MacBook Air for the whole 24-week curriculum. The lab teaches JVM internals (garbage collectors, JFR, virtual threads, records, immutability), so the language level is itself part of the subject matter.

### Functional requirements

- Records for immutable values (`Book`, `Customer`, `SearchQuery`, `CacheStats`, `ImportReport`).
- `switch` expressions (used in `CacheConfig`, `SearchEngines`, `SyntheticData`) and `instanceof` patterns (used in `ApiExceptionHandler`).
- `HttpClient`, `Executors.newVirtualThreadPerTaskExecutor()` (used by `LoadGenerator` open mode) and the `--vthreads` switch of `scripts/start.sh`.
- The generational ZGC flags `-XX:+UseZGC -XX:+ZGenerational` used by `scripts/start.sh --gc zgc` and `scripts/gc-compare.sh`.
- `jcmd Thread.dump_to_file -format=json` (lists virtual threads) used by `scripts/thread-dump.sh --json`.

### Non-functional requirements

- Long-term support: security fixes for the duration of the curriculum.
- Availability on Apple Silicon (aarch64) from at least one free distribution; reuse of an already installed JDK where possible.
- Bundled diagnostics: `jcmd`, `jfr`, JDK Flight Recorder must ship in the JDK (ADR-008).
- Reproducibility: scripts must fail fast when the wrong major version is on `PATH`.

### Constraints

- The master specification fixes Java 21 for the curriculum (spec section 4, Week 01 row, and section 4A).
- `scripts/lib.sh` `require_java21` parses `java -version` and refuses any major version other than 21. It never reads or changes `JAVA_HOME`.
- `pom.xml` sets `java.version` to 21. Spring Boot 4.0.0 (ADR-002) must support it (UNVERIFIED, check C-01).
- Nothing may be installed on the generation machine (static generation only).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Java 21 LTS | Yes (chosen) | Virtual threads and record/switch patterns are final. Generational ZGC is available behind an explicit flag, so a G1-versus-ZGC comparison is possible (ADR-007). Widely packaged for aarch64. |
| B. Java 17 LTS | Yes | Older LTS with the widest legacy footprint. Rejected: no virtual threads (the platform-versus-virtual comparison in `18` would be impossible), no generational ZGC, no `Thread.dump_to_file` JSON dump of virtual threads. A learner would study a runtime the curriculum later leaves behind. |
| C. A newer LTS than 21 (for example Java 25) | Yes, as a later migration | Rejected for Week 01: the specification pins 21, JDK output formats and flags change between releases (for example, non-generational ZGC removal and the default of generational ZGC in later JDKs, UNVERIFIED as understood at generation time), and the `jfr print` layout parsed by `scripts/jfr-hotspots.sh` (check C-05) has only been designed against 21. Re-evaluate when the curriculum is re-baselined. |
| D. A non-LTS feature release | Weak | Rejected: six-month support window shorter than the curriculum; no stability benefit. |
| E. Multiple JDKs selected by script | Yes | Rejected: the scripts deliberately avoid touching `JAVA_HOME`; a strict single version keeps every comparison reproducible. |

## Decision

Use Java 21 (LTS) for source level (`java.version` 21), for the runtime of the application, and for every lab tool in `lab/`. Scripts enforce the major version with `require_java21`. Use a JDK distribution that already exists on the Mac and provides `jcmd` and `jfr`; the choice of vendor is made in `02-SETUP.md` and is not a design decision.

## Consequences

### Benefits

- One runtime for all comparisons: virtual threads (`--vthreads`), generational ZGC (`--gc zgc`), JFR with the `profile` settings and `jcmd Thread.dump_to_file` are all available.
- Records and `switch` expressions keep the model classes short and immutable.
- A hard version check removes a whole class of "works on my machine" differences.

### Costs

- The curriculum does not exercise language or runtime features introduced after Java 21 (marked "not demonstrated" in `04-CONCEPTS.md`).
- `-XX:+ZGenerational` is a Java 21 flag; on a later JDK it may be redundant or rejected (UNVERIFIED), so scripts need an update at migration time.

### Risks

- Java 21 reaches the end of free updates for some vendors earlier than others (vendor policy; verify at the time of use).
- Spring Boot 4.0.0 compatibility with Java 21 is assumed, not verified (C-01).

### Failure modes

- Wrong JDK on `PATH`: `require_java21` aborts with a message naming the detected major version (low cost).
- A JDK without `jfr` or `jcmd` (a JRE-like image): scenarios S01-04, S01-05, S01-06 fail at their `need_cmd` checks (check C-18).
- Different `jfr print` text layout: `jfr-hotspots.sh` reports zero samples or an empty table (check C-05).

### Operational burden

Low. One `java -version` verification before every session; no `JAVA_HOME` management.

## Reversibility and migration trigger

- Reversibility: MEDIUM-HIGH for the code. The only Java 21-specific uses are `Executors.newVirtualThreadPerTaskExecutor()` in `LoadGenerator`, the `spring.threads.virtual.enabled` switch and the ZGC flags in the scripts; records, `switch` expressions and `instanceof` patterns need Java 17 or earlier features. A downgrade to 17 would therefore mean replacing the open-mode executor and dropping the virtual-thread and generational-ZGC comparisons. LOW for the curriculum narrative, which assumes 21.
- Migration trigger to a newer LTS: (1) the curriculum is re-baselined as a whole; (2) Spring Boot or a required tool drops Java 21; (3) a security fix for Java 21 is no longer available for the chosen distribution.
- Migration steps are in [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-A).

## Evidence or pending experiment

- C-04 ZGC flags accepted by the JDK; C-16 the `--vthreads` property; C-18 `jcmd` and `jfr` on `PATH` from the same JDK; C-05 `jfr print` layout. All defined in [17-VERIFICATION.md](../17-VERIFICATION.md) section 4, all NOT EXECUTED.
- Scenario S01-03 (G1 versus generational ZGC) fails at the `g1_log_ok`/`zgc_log_ok` assertions if the flags are not valid.
- Foundation context: [TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).
