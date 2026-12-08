# ADR-012: Bash scripts for operations, Maven wrapper generated on the Mac

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. No script was run. Bash 3.2 compatibility (macOS default shell) and Maven wrapper generation are UNVERIFIED (checks C-09 and C-07).
- Decided: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-spring-boot-4-spring-mvc.md), [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md), [ADR-013](ADR-013-no-containers-in-week-01.md).

## Context

### Business context

The learner runs 10 scenarios and a dozen tools on a personal Mac that was never used during generation. Operations must be copy-and-run, fail clearly, clean up after themselves and never touch anything outside the project folder. Binary build artifacts cannot be fabricated by a text-only generation process.

### Functional requirements

- `start.sh` (heap, collector, lab, leaky, virtual threads, JFR, GC log, port, seed size), `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `load.sh`, `gc-compare.sh`, `lookup-bench.sh`, `oom-drill.sh`, `jfr-hotspots.sh`, `thread-dump.sh`, `run-scenario.sh` (list, one, all), guarded `reset.sh --yes`, shared `lib.sh` and `_mvn.sh`.
- Ten scenario scripts `scenarios/S01-01.sh` .. `S01-10.sh`, each with a header (ID, business impact, prerequisites, working directory, configuration key, predicted symptoms, hypotheses, fix, rollback, cleanup, production adaptation) and automated PASS/FAIL assertions.
- Build through Maven; use `./mvnw` when present, else an installed `mvn`.

### Non-functional requirements

- Work on macOS bash 3.2 (no associative arrays, no `${var,,}`, no `mapfile`).
- No `sudo`; bounded waits (`wait_ready` 90 s in `start.sh`, which returns at once when the launched JVM has died; `stop.sh` waits 25 s before SIGKILL); input validation (heap `^[0-9]{1,5}[mMgG]$` in `start.sh` and `^[0-9]{1,4}[mMgG]$` in `gc-compare.sh`, port, strict `is_int`, `.run/` paths only for output files).
- Never `source` configuration as code: `.env` is parsed line by line and only documented keys are accepted.
- Never use `pkill` or `killall`: `stop.sh` acts only on the pid in `.run/booknest.pid` after checking that the process is a `booknest.jar` process.
- Destructive operations are explicit and opt-in (`reset.sh --yes`), and refuse symbolic links and unexpected paths.

### Constraints

- Generation is text-only: binary files such as `maven-wrapper.jar` must not be fabricated. The generation tool refuses to write paths starting with `.env`, so the template is `env.example` (copy to `.env` on the Mac).
- Java 21 on `PATH`, `JAVA_HOME` never read or changed (ADR-001).
- Maven and the JDK are assumed present on the Mac (reuse installed tools); no container tooling (ADR-013).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Bash scripts plus a `_mvn.sh` that prefers `./mvnw` and otherwise `mvn`; wrapper generated once on the Mac with `mvn -N wrapper:wrapper -Dmaven=3.9.9` (chosen) | Yes | Matches the specification (start, stop, health, seed, test, scenario scripts), needs no new tool, honest about the wrapper. |
| B. Commit the Maven wrapper | Yes | Rejected: binary content cannot be produced by text generation; a fabricated jar or an unverified checksum is worse than a documented generation step (check C-07). |
| C. Makefile or `just`/`task` | Yes | Rejected: an extra tool, and a Makefile on macOS means GNU make 3.81 constraints; no advantage over bash for sequential commands. |
| D. Maven profiles and `exec-maven-plugin` to drive scenarios | Yes | Rejected: scenarios orchestrate processes (start, load, dump, stop), which Maven models poorly; harder to read than shell. |
| E. Gradle | Yes | Rejected: the curriculum standardises on Maven. |
| F. Python or Java launcher scripts | Yes | Rejected: a second runtime or a larger code base for glue; Java launchers would be used only if bash proved unreliable. |
| G. Docker Compose for orchestration | Yes | Rejected for Week 01 (ADR-013). |

## Decision

Write operations as bash scripts under `scripts/` sourcing one `lib.sh`, and scenarios under `scenarios/`. `scripts/_mvn.sh` runs `./mvnw` when it exists and otherwise `mvn`; the wrapper is generated on the Mac (`mvn -N wrapper:wrapper -Dmaven=3.9.9`, see `02-SETUP.md`). Scripts target bash 3.2, use bounded waits, validate every argument that reaches a path or a command, and guard destructive actions.

## Consequences

### Benefits

- One idiom for all operations; every scenario is a script that returns 0 on PASS and non-zero on FAIL, so `run-scenario.sh all` yields a table.
- Safe by construction: pid-file based stop with command check, `.run/`-only outputs, per-run token, no `sudo`, no `pkill`.
- No toolchain beyond the JDK, Maven, `curl`, `awk`, `sed`, `grep`, `ps`.

### Costs

- Portability is limited to macOS and Linux shells; text parsing of JSON with `sed` and `awk` is fragile (it relies on field names and on `jfr print` and actuator formats, checks C-02, C-05, C-06).
- Scripts duplicate small helpers rather than using a framework.

### Risks

- A bash 3.2 incompatibility only appears on the Mac (C-09).
- Output format changes in `java -version`, `jcmd`, `jfr` or actuator break parsing (C-05, C-06).
- Every scenario body is a `{ ... } 2>&1 | tee "$OUT" || status=$?` group, inside which bash ignores `set -e`; only the `start.sh` call is guarded explicitly (`|| { echo "start.sh failed"; exit 1; }`, added in the review round). Other failing commands do not abort a scenario (OPEN, [17-VERIFICATION.md](../17-VERIFICATION.md) section 8 item 38).
- `start.sh --port N` is not persisted: the other scripts and the scenarios use `BOOKNEST_PORT` (default 20101) (OPEN, item 5). `scripts/test.sh` unsets every `BOOKNEST_*` variable before Maven (FIXED, item 6); direct Maven or IDE runs are not protected.
- `.run/logs/booknest.log` is appended to without rotation across runs (low risk in a lab).

### Failure modes

- Missing prerequisites: `need_cmd` and `require_java21` stop with a named cause.
- Stale jar: `warn_if_stale` warns when sources are newer than `target/booknest.jar` or the compiled lab classes; scripts do not rebuild automatically (the learner may measure old code if the warning is ignored).
- Port already in use: `start.sh` refuses when `GET /actuator/health` already answers.

### Operational burden

Low. The learner needs to know seven commands (start, stop, health, test, load, run-scenario, reset). `reset.sh --yes` deletes only `.run/` after a `pwd -P` equality check.

## Reversibility and migration trigger

- Reversibility: HIGH. Scripts hold no state; replacing them with another runner affects nothing in the application.
- Migration triggers: a Windows execution target; pipelines where a build tool must orchestrate (Week 18 introduces a local delivery pipeline); scripts exceed what bash 3.2 can express reliably.
- If the wrapper exists, `_mvn.sh` uses it automatically; no script change is needed.

## Evidence or pending experiment

- Checks: C-07 (wrapper generation), C-09 (bash 3.2 compatibility), C-08 (`env.example` naming and `.env` parsing), C-03 (test discovery through `scripts/test.sh`).
- All checks are defined in [17-VERIFICATION.md](../17-VERIFICATION.md) section 4 and NOT EXECUTED.
- Scenario runner: `bash scripts/run-scenario.sh list` prints one line per scenario (title taken from the `# Title` header of each script).
