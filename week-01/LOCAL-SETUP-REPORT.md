# Week 01 local setup report

Executed on 8 December 2026 (IST) on the personal Apple Silicon Mac in the managed command session.

**BookNest packaged successfully. All 47 unit tests and three JVM-only scenarios passed. The 21 HTTP integration tests and seven HTTP scenarios were blocked at server startup by the session's loopback socket restriction.** Day 1's reading, design and unit-test work can begin. The live portion still needs verification in a local terminal that permits loopback sockets.

## Project and learning objectives

The available workspace contains the 24-week curriculum and one implemented project, BookNest. The roadmap progresses from JVM and service fundamentals through architecture design, distributed data, resilience, operations and enterprise leadership. Weeks 02–24 appear in the curriculum and coverage plans. There is no Git worktree metadata in this copy.

The review covered the foundation specifications, roadmap and reference material, Week 01 requirements and lessons, ADRs, generated source listings, Java sources and tests, Maven and runtime settings, IDE metadata, shell tools, scenarios and the CSV fixture. The inventory included 59 existing Markdown files, 41 application Java files, seven Java test classes and 27 shell scripts.

BookNest is a fictional bookstore with one Spring Boot 4.0.0 JVM, Spring MVC/Tomcat, 10,000 deterministic synthetic books and 100 customers. CSV imports build a new immutable catalogue snapshot. Writers serialize publication, and readers take a single volatile reference without locking. Indexed and linear search share ordering and tokenization. Recommendations use a bounded LRU cache by default, with an unbounded baseline available in lab mode. The six lessons cover:

1. JVM memory, class loading, immutable snapshots and secure defaults.
2. Collection access patterns, search complexity and equivalent results.
3. Heap retention, cache bounds and a controlled out-of-memory drill.
4. Allocation pressure and G1 versus generational ZGC.
5. JFR CPU and allocation profiles and thread-dump diagnosis.
6. Load, concurrency, security and defending an architectural decision.

## Toolchain and local setup

- macOS 26.6.1, Darwin arm64. The owner reports 16 GB RAM. The managed session denied the memory query. The workspace volume showed 39 GiB available near the start of the run.
- Temurin 21.0.13 and Maven 3.9.16 were verified. Maven itself ran on that ARM64 JDK. `javac`, `jcmd` and `jfr` resolved to the same JDK. Both diagnostic tools displayed help.
- macOS Bash 3.2.57 and curl 8.7.1 were verified. The scripts use the system shell and require no IDE configuration.
- Docker CLI 29.9.3, Homebrew 7.0.20, Git 2.55.0, Node.js 26.7.0 and npm 11.19.0 reported versions. Week 01 uses none of these at runtime. It needs no Docker daemon, database, external service, paid cloud or office project.
- The ordinary Maven path needs a writable local repository and Maven Central access on a cache miss. The managed session denied home-cache writes. A workspace-local cache removed that obstacle, but Maven and curl could not resolve Maven Central. The pinned default test runner still needs Surefire JUnit Platform 3.5.4 and JUnit Platform launcher 6.0.1 in a usable Maven cache. No required system application was found missing.
- Keep the default `127.0.0.1:20101`, 512 MiB G1 heap, indexed search and 500-entry cache for Day 1. The checked-in properties provide these defaults and the scripts work without a `.env` or Maven Wrapper. The HTTP checks require a session that can bind to loopback, including ephemeral ports for integration tests.

## Build and tests

- The first `/bin/bash scripts/test.sh` run compiled 41 main and seven test sources for Java 21, then exited 1 when Maven tried to write Surefire dependency metadata under `~/.m2/repository`. A second attempt with a workspace-local copy of the cache exposed the Maven Central DNS restriction. [First attempt](.run/results/test-20261208-143922.txt) · [Workspace-cache attempt](.run/results/test-20261208-143942.txt)
- `/bin/bash scripts/_mvn.sh -Dmaven.repo.local="$PWD/.run/maven-repository" -o -DskipTests package` exited 0. Spring Boot repackaged `target/booknest.jar` (21,802,348 bytes). Packaging skipped test execution. [Package log](.run/results/package-offline.txt)
- The full test suite ran offline with command-scoped Surefire **3.5.6** and JUnit **6.0.3** overrides from the existing cache. Spring Boot remained at 4.0.0. Surefire reported 68 tests, zero assertion failures, 21 errors and zero skipped. The 14 `BookNestApiTest` and seven `SecureDefaultsApiTest` cases could not initialize their HTTP contexts. Both reports trace the error to `SocketException: Operation not permitted` during bind. An independent socket probe also failed to bind `127.0.0.1` on an ephemeral port. [Full test log](.run/results/test-20261208-144013.txt) · [Surefire reports](target/surefire-reports)
- A targeted run with the same overrides exited 0 with 47 tests, zero failures, zero errors and zero skipped. Synthetic data (7), CSV import (15), search equivalence (8), cache (8) and recommendation service (9) all passed. [Unit-test log](.run/results/offline-unit-tests.txt)

## Scenario results

- **S01-03 passed, 4/4.** G1 and generational ZGC each ran for 10 seconds with a 512 MiB heap and 128 MiB live-set setting. The logs identified both collectors. G1 completed 12,313,125 operations and ZGC completed 10,186,716. These are observations of this synthetic workload on one run.
- **S01-08 passed, 8/8.** The disposable 64 MiB JVM caught the OOM after retaining 47 MiB, wrote a 53,369,445-byte heap dump and exited normally. The guarded run stopped at 16 MiB without an OOM.
- **S01-09 passed, 3/3.** The harness reported mean times of 49,478 ns for an ArrayList scan, 63 ns for a HashMap lookup and 8 ns for indexed ArrayList access. These values are indicative timings from the hand-written harness.
- **S01-01, S01-02, S01-04, S01-05, S01-06, S01-07 and S01-10 were blocked.** Each attempt exited 1 at Tomcat's loopback bind, before the assertions for cache retention, allocation pressure, JFR CPU profiling, lock contention, JFR allocation profiling, HTTP search equivalence and CSV import respectively. Unit-test evidence for related behavior is listed above. [JVM-only runs](.run/results/standalone-scenarios.txt) · [HTTP attempts](.run/results/http-scenario-attempts.txt)
- The Day 1 `start.sh --leaky` guard rejected the unsafe launch with exit 1. A normal launch reached Tomcat but hit the same bind restriction. Health, live book and recommendation responses, HTTP refusal codes and `jcmd` attachment to BookNest are unverified. The final stop check found no PID file. [Guard log](.run/results/day1-leaky-guard.txt) · [Day 1 startup log](.run/results/day1-start.txt)

## Fixes and retained evidence

- Converted the foundation source-listing generator from CRLF to LF after Bash 3.2 rejected its first `case` statement. The fixed generator produced all three listing volumes in a scratch copy.
- Updated `scripts/start.sh` to distinguish an early JVM exit from an expired readiness check. The HTTP attempts confirmed the early-exit message. All 27 shell scripts passed Bash 3.2 syntax checks after the changes.
- The original learning documents, including their generated source snapshots and predicted results, were preserved. The application sources, Maven pins and runtime defaults were preserved as well. The staged Maven cache occupies about 2.3 GiB, and the ignored `.run/` folder contains the logs, admin token and diagnostic artifacts. Keep it local. The verified token and heap-dump file modes are both 600.

## Day 1 handoff

Open [Day 1 in the daily lessons](docs/16-DAILY-LESSONS.md#day-1). Trace `BookController` to `CatalogStore.snapshot()`, draw the catalogue structures and explain the volatile publication edge using [ADR-004](docs/adr/ADR-004-immutable-snapshot-copy-on-write.md). The targeted unit run already covers fixture determinism and the catalogue update path.

To finish the live gate, use a regular terminal from `week-01` with Maven Central access for any uncached artifacts and permission to bind to loopback. Use the ordinary project commands so the pinned configuration gets tested:

```bash
/bin/bash scripts/test.sh
/bin/bash scripts/_mvn.sh -DskipTests package
/bin/bash scripts/start.sh --heap 512m
/bin/bash scripts/health.sh
```

Continue with the Day 1 book, recommendation, `jcmd` and secure-default probes. Stop the app before running scenarios, since they manage their own JVM on the same port:

```bash
/bin/bash scripts/stop.sh
for scenario in S01-01 S01-02 S01-04 S01-05 S01-06 S01-07 S01-10; do
  /bin/bash scripts/run-scenario.sh "$scenario"
done
```
