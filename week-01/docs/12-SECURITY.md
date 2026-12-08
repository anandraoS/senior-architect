# 12 - Security

Status: GENERATED / NOT EXECUTED. Controls below were verified by reading the source and scripts; none was exercised at runtime.
Statements about Spring Boot 4, macOS and JDK output are UNVERIFIED until the checks in
[17-VERIFICATION.md](17-VERIFICATION.md) section 4 are run. Defects and limitations are cited as "17 section 8 item N".

Related: [07-CONFIGURATION.md](07-CONFIGURATION.md) (every property and environment variable), [10-TESTING.md](10-TESTING.md) (tests that
prove controls), [09-SCENARIOS.md](09-SCENARIOS.md) (S01-10 import, S01-08 heap dump), ADR-011 (`adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md`),
[14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) (production equivalents).

BookNest is a fictional performance lab, not a production service. Its security posture is "secure defaults for a local lab": everything
that is dangerous (lab endpoints, the leaky cache, the engine override, admin) is off by default and loopback-bound when on. This
document states what is protected, from whom, and what is deliberately weak.

## 1. Assets

| Asset | Where | Sensitivity in this lab |
|---|---|---|
| Admin token | `.run/admin-token` (mode 600), the `BOOKNEST_ADMIN_TOKEN` variable of the JVM process | secret for the run; random per run (24 random bytes as 48 hex characters), never stored in source |
| Catalogue data | JVM heap only (no database) | synthetic, public by design |
| Customer records (name, favourite genre) | JVM heap only; synthetic | synthetic; no personal data |
| Availability of the service | the JVM | the lab's purpose is to show how it degrades |
| `.run/` artefacts | logs, thread dumps, JFR recordings, heap dumps, results | JFR and heap dumps can contain the process environment and therefore the token |
| The host | the Mac | must never be harmed by a failure drill (bounded workloads, `--limit-mib`, loopback only) |

## 2. Trust boundaries

```mermaid
flowchart TB
    subgraph Internet["Outside the Mac: untrusted network"]
        EXT["Any external client (cannot reach 127.0.0.1)"]
    end
    subgraph Mac["The personal Mac: one trusted user, other local processes semi-trusted"]
        subgraph Shell["Operator shell (trusted)"]
            SCR["scripts/*.sh and scenarios/*.sh"]
            LG["LoadGenerator (loopback guard)"]
            TOK[".run/admin-token (mode 600)"]
        end
        subgraph JVM["BookNest JVM, bound to 127.0.0.1:20101"]
            API["Public API: /books, /recommendations, /cache/stats"]
            ADM["Admin API: /admin/import, /admin/cache/clear (token)"]
            LAB["Lab API: /lab/* (only with booknest.lab.enabled=true)"]
            ACT["Actuator: health and metrics only"]
            HEAP["In-memory catalogue (immutable snapshot)"]
        end
        OTHER["Other local processes and users (can reach loopback)"]
    end
    EXT -. "blocked by the bind address" .-> API
    SCR --> API
    LG --> API
    SCR -->|"token via curl -K - (stdin), env var for the JVM"| ADM
    OTHER -->|"HTTP on loopback, no token needed for public, lab and metrics"| API
    OTHER -->|"needs the token"| ADM
    ADM --> HEAP
    API --> HEAP
```

Boundaries and what crosses them:

| Boundary | Crossing | Control |
|---|---|---|
| Network to JVM | all HTTP | `server.address=127.0.0.1` (`application.properties` line 7); `SecureDefaultsApiTest` 7 asserts the property |
| Public API to admin API | state-changing requests | token in `X-Admin-Token`, constant-time compare, 503 while no token is configured |
| Public API to lab API | resource-consuming requests | bean exists only with `booknest.lab.enabled=true`; endpoints capped |
| Client input to parsers | query parameters, CSV body | length, range and pattern validation; body cap; row cap; tokenising aborts early |
| Scripts to filesystem | `--jfr`, `--gc-log`, seed `DIR`, result names, reset | path regex plus no `..`; writes only under `.run/`; `reset.sh` resolves with `pwd -P` |
| Scripts to processes | `stop.sh` kill | only the pid in `.run/booknest.pid` after a command-line check for `booknest.jar`; no `pkill` |
| JVM to artefacts | JFR, heap dump, thread dump | not exposed over HTTP (no `heapdump` or `threaddump` actuator endpoint); stored under `.run/` (git-ignored) |
| Load generator to targets | any URL | loopback allow-list: `127.0.0.1`, `localhost`, `[::1]`, `http` only, no credentials in the URL |

Other local users and processes can reach loopback. The token protects only the admin path. The public, lab and metrics paths have
no authentication (section 6, section 7).

## 3. Threat model (STRIDE)

| Category | Threat | Where | Mitigation | Residual |
|---|---|---|---|---|
| Spoofing | an unauthorised caller imports a catalogue | `/admin/*` | per-run random token, 401 on mismatch, 503 while disabled | token guessable only by brute force (48 hex characters = 192 bits); no lockout or rate limit (17 section 8 item 13) |
| Spoofing | pid reuse makes `stop.sh` kill an unrelated process | `scripts/stop.sh` | checks that the process command contains `booknest.jar` before signalling | a different `booknest.jar` of the same user would match; accepted |
| Tampering | malformed or hostile CSV corrupts the catalogue | `CsvImporter`, `CatalogStore` | strict header, per-row validation, atomic snapshot swap, caps (5 MiB, 50,000 rows, 200,000 books) | no authentication beyond the token; no content scanning; formula-prefix values stored as is (A-07) |
| Tampering | environment file injects code | `scripts/lib.sh` `.env` | the file is parsed line by line, never sourced; whitelist of six keys; value characters limited to letters, digits, dot, underscore, dash; `scripts/test.sh` unsets every `BOOKNEST_*` variable before Maven runs (17 section 8 item 6, FIXED static, not executed) | the values still reach the app JVM started by `start.sh` and can change its defaults; a direct `_mvn.sh test` or IDE run is not protected |
| Repudiation | an import cannot be attributed | `AdminController` | one `java.util.logging` INFO line per import (`admin import: bytes=N report=...`: byte count and the report with counts and at most ten rejection messages) and one per cache clear (`admin cache clear`); no token, no body content is logged | no identity, no audit trail beyond those lines (single shared token); that the JUL lines reach `.run/logs/booknest.log` through Spring Boot is UNVERIFIED |
| Information disclosure | error bodies leak stack traces | all endpoints | single `ApiError` shape, generic 500 body, details only in the server log; `BookNestApiTest` 14 | the server log contains stack traces for unexpected errors (local file) |
| Information disclosure | actuator exposes env, heap dump, thread dump | `/actuator/*` | only `health` and `metrics` exposed; `show-details=never`; `SecureDefaultsApiTest` 5 | `metrics` readable by any local process |
| Information disclosure | token visible to other processes | JVM environment | not on any command line; read from `.run/admin-token` (mode 600, directory umask 077); passed to curl through stdin config | same-user processes can read the environment (`ps eww`); JFR and heap dumps contain it (C-13) |
| Denial of service | cache key space exhausted | recommendation cache | bounded LRU by default; leaky variant only with lab mode | a client can force one recomputation per request by varying `session` (A-15) |
| Denial of service | huge request | admin import | 5 MiB cap read in one bounded `readNBytes(5 MiB + 1)`, row cap, early abort | the body is held in memory and then decoded to a String, so a few concurrent 5 MiB bodies cost tens of MiB (17 section 8 item 13); a much larger body may surface to the client as a connection reset instead of 413 because the rest is not drained (item 45, UNVERIFIED) |
| Denial of service | expensive query | `/books` | `q` max 100 characters, `limit` 1..100, `offset` 0..10,000 | `q=` forces a full sort of the catalogue per request (17 section 8 item 11); no rate limit |
| Denial of service | resource abuse through lab endpoints | `/lab/*` | off by default; capped (`kb x count` at most 64 MiB, `fib` n at most 40, hold at most 200 ms) | unauthenticated when on; many concurrent `/lab/contend` calls can occupy the whole Tomcat pool |
| Elevation of privilege | lab or engine override reachable in a normal run | `LabController`, `BookController` | `@ConditionalOnProperty`; 400 for `engine=` outside lab mode; `SecureDefaultsApiTest` 3, 4 | an operator who passes `--lab` accepts the risk (ADR-011) |
| Elevation of privilege | non-loopback exposure | bind address | default `127.0.0.1`; no script option changes it | anyone can pass `--server.address=0.0.0.0` to the jar by hand; no guard exists |

## 4. Controls implemented (with evidence)

| Control | Implementation | Evidence |
|---|---|---|
| Secure defaults | `application.properties`: loopback, admin token empty, lab off, cache bounded, actuator minimal | `SecureDefaultsApiTest` (7 tests) |
| Admin disabled until configured | `AdminAuth.require` throws 503 when the token is empty, even if a token is presented | `SecureDefaultsApiTest` 1, 2 |
| Constant-time token comparison | `MessageDigest.isEqual` over UTF-8 bytes | code reading; no timing test (P-14 in [10-TESTING.md](10-TESTING.md)) |
| Token never on a command line | `scripts/start.sh` passes `BOOKNEST_ADMIN_TOKEN` through the environment; `curl_with_token` uses `curl -K -` with the header on standard input; docs use `printf` (a builtin) | code reading; check C-13 |
| Token file protection | `umask 077`, `chmod 600 .run/admin-token`, never printed | code reading |
| Relaxed binding of the token | `BOOKNEST_ADMIN_TOKEN` maps to `booknest.admin.token` | check C-19 |
| Body size cap | `readNBytes(5 MiB + 1)`, 413 above 5 MiB | `BookNestApiTest` 11 |
| Media type exactness | the media type must be exactly `text/csv` (parameters such as `charset` allowed), 415 otherwise, including `text/csvx` and a missing header | `BookNestApiTest` 10 (rejects), 9 (accepts `; charset=utf-8`) |
| Strict UTF-8 body | the body is decoded with a `CharsetDecoder` set to REPORT malformed and unmappable input; invalid bytes give 400 `invalid_csv` "body is not valid UTF-8" instead of importing replacement characters | none yet (P-19); code reading |
| Admin action log lines | `AdminController` logs one INFO line per import and per cache clear (counts and sizes, never the token or the body) | code reading; log reaching the file UNVERIFIED |
| Thread-dump JSON confined to BookNest | `scripts/thread-dump.sh --json` is allowed only for the pid in `.run/booknest.pid`, because the target JVM writes the file relative to its own working directory | code reading; pending P-23 |
| Failing admin calls are visible to scripts | `seed.sh` reads the token on its own line, refuses an empty token and runs `curl --fail-with-body` | code reading; check C-19 |
| Row and catalogue caps | 50,000 rows with early tokenising abort; 200,000 books | `CsvImporterTest` 12, 13, 15 |
| Input validation | `q` length, `genre` enum, `limit` and `offset` ranges, `session` pattern `[A-Za-z0-9_-]{1,64}`, SKU pattern `[A-Za-z0-9-]{1,32}`, title and author 1..120 characters | `BookNestApiTest` 3, 4, 6; `CsvImporterTest` 8 |
| No internals in errors | `ApiExceptionHandler` | `BookNestApiTest` 14 |
| Lab endpoints conditional | `@ConditionalOnProperty(booknest.lab.enabled=true)` | `SecureDefaultsApiTest` 3 |
| Leaky cache guarded | `CacheConfig` refuses `leaky` without lab mode; `start.sh` refuses `--leaky` without `--lab` | `RecommendationCacheTest` 8 |
| Immutability and safe publication | `CatalogSnapshot` is immutable; one volatile reference; writers synchronized | code reading; P-01 |
| Script path safety | `--jfr` and `--gc-log` must match `^\.run/[A-Za-z0-9._/-]+$` and not contain `..`; seed `DIR` relative, no `..`; `result_file` names `[A-Za-z0-9_-]`; `reset.sh` refuses symlinks and any path other than `<project>/.run` | code reading; P-12 |
| Bounded fault injection | `--limit-mib` (default 4096) in `OomDrill`, whose `--guard` budget is `min(limit, quarter of the max heap)` with 256 KiB blocks; 64 MiB drill heap; `GcWorkload` refuses a live set above 80 percent of the heap; load generator hard caps | code reading; S01-08 |
| Loopback-only load | `LoadGenerator.requireLoopback` | code reading; P-03 |
| No sudo, no global changes | scripts touch only `.run/`, `target/` and the project; `ulimit` advice is per shell | code reading |

## 5. Abuse cases

"Expected defence" is what the code is designed to do. "Automated evidence" names the test or scenario assertion that checks it; "none"
means only code reading supports it.

| ID | Abuse case | Expected defence | Automated evidence |
|---|---|---|---|
| A-01 | call `/admin/import` or `/admin/cache/clear` while no token is configured | 503 `admin_disabled`, no state change | `SecureDefaultsApiTest` 1 |
| A-02 | present a token while admin is disabled (hoping the default is accepted) | still 503 | `SecureDefaultsApiTest` 2 |
| A-03 | call admin with no token or a wrong token | 401 `unauthorized` | `BookNestApiTest` 8, S01-10 assertions 8, 9 |
| A-04 | learn the token by timing responses | constant-time compare | none (P-14) |
| A-05 | import a body above 5 MiB | 413 `payload_too_large` | `BookNestApiTest` 11 |
| A-06 | import with another media type (`application/json`, `text/csvx`, none); only exactly `text/csv` (parameters allowed) passes | 415 | `BookNestApiTest` 10, S01-10 assertion 7 |
| A-07 | CSV formula injection: a title beginning with an equals sign (a spreadsheet formula) is stored, later exported to a spreadsheet | the app stores text and returns JSON; export (`seed.sh --export`, `SeedCsv`) does not neutralise leading `=`, `+`, `-`, `@` | none (P-17); RESIDUAL, fix on export |
| A-08 | CSV with more than 50,000 rows to exhaust memory | tokenising aborts as soon as the limit is passed; 400 | `CsvImporterTest` 12 |
| A-09 | CSV with an unterminated quote to swallow the rest of the body | 400 `invalid_csv` | `CsvImporterTest` 10 |
| A-10 | import until the catalogue exceeds 200,000 books | 400, state unchanged | `CsvImporterTest` 15 |
| A-11 | duplicate SKUs to inflate or overwrite entries | rejected per row; first occurrence wins; idempotent re-send | `CsvImporterTest` 9, S01-10 |
| A-12 | probe for lab endpoints in a normal run | 404 | `SecureDefaultsApiTest` 3 |
| A-13 | use `?engine=linear` to force the expensive engine in a normal run | 400 | `SecureDefaultsApiTest` 4 |
| A-14 | probe actuator `env`, `heapdump`, `threaddump`, `beans` | 404 | `SecureDefaultsApiTest` 5 |
| A-15 | cache busting: a fresh `session` per request to force a miss, a recomputation and a 64 KiB allocation each time | memory stays bounded (LRU, 500 entries); CPU and GC cost are not bounded (no rate limit) | S01-01 (memory); RESIDUAL for CPU (17 section 8 item 12) |
| A-16 | flood the empty query with `limit=100` | validated and allowed; costs a full sort | none; RESIDUAL (17 section 8 item 11) |
| A-17 | parameter abuse: `q` of 101 characters, `limit` 0 or 101, `offset` -1 or 10,001, bad `session`, unknown `genre`, non-numeric numbers | 400 `invalid_parameter` with a stable code | `BookNestApiTest` 3, 4, 6 |
| A-18 | error-message harvesting (stack traces, class names) | single generic error shape | `BookNestApiTest` 14 |
| A-19 | method confusion: `POST /books` | 405 without internals | `BookNestApiTest` 14 |
| A-20 | lab abuse when lab mode is on: `kb=1024&count=1000`, `n=41`, `holdMs=201` | 400 caps | `BookNestApiTest` 13 |
| A-21 | occupy the thread pool with concurrent `/lab/contend` calls (lab mode on) | none beyond the 200 ms cap per call; loopback-only is the control | S01-05 demonstrates the effect; RESIDUAL |
| A-22 | expose the service on another interface by overriding the address by hand | none in code; documented; default is loopback | `SecureDefaultsApiTest` 7 (asserts the property, not the socket: 17 section 8 item 42; pending P-21) |
| A-23 | point the load generator at an external host or with credentials in the URL | refused: non-loopback host, non-http scheme, user info | none (P-03) |
| A-24 | path traversal through script options (`--jfr ../x`, `--gc-log /etc/x`, `seed.sh --export ../..`) | rejected by the regex and the `..` check | none (P-12) |
| A-25 | hostile `.env` (command substitution, unknown keys, odd characters) | never sourced; whitelist; value charset filter | none (P-12) |
| A-26 | pid-file tampering to make `stop.sh` kill another process | pid must be numeric, alive and its command line must contain `booknest.jar` | none (P-12) |
| A-27 | read secrets from artefacts: JFR event `jdk.InitialEnvironmentVariable`, heap dump strings, `ps eww` | files created with umask 077 under git-ignored `.run/`; documented as sensitive; `reset.sh --yes` deletes them | none; check C-13 measures the exposure |
| A-28 | slow-client or many-connection exhaustion | Tomcat limits (200 threads, accept queue 100, 8,192 connections) and loopback binding | none; RESIDUAL |
| A-29 | log injection through user-controlled text | the application logs only fixed text, counts and the validated report (one INFO line per import and per cache clear); SKU text in error messages passed the SKU pattern first; titles and authors are never echoed into error messages | none; code reading |
| A-30 | send an import body with invalid UTF-8 (for example the bytes `C3 28`) hoping for replacement characters or a parser quirk | strict decode: 400 `invalid_csv` "body is not valid UTF-8", nothing imported, catalogue version unchanged | none yet (P-19); code reading |

## 6. Lab-only shortcuts (deliberate, bounded, documented)

| Shortcut | Why it exists | Bound | Production alternative |
|---|---|---|---|
| `LeakyRecommendationCache` | S01-01 needs a flawed baseline | lab mode only; refuses to start otherwise; padding bounds each entry | none: never ship it |
| `LinearBookSearch` and `?engine=` | S01-04 and S01-07 compare engines | lab mode only; 400 otherwise | one engine, behind a feature flag if comparing in shadow |
| `/lab/allocate`, `/lab/cpu`, `/lab/contend` | S01-02, S01-05, S01-06 need controllable load | lab mode only; capped parameters; loopback bind | synthetic load from a test client, never from an endpoint |
| Unauthenticated metrics and public API on loopback | simplicity; only the operator is on the machine | loopback only | authenticated, TLS-terminated gateway |
| Plain HTTP, token in a header over cleartext loopback | no TLS in Week 01 | loopback only; sniffing loopback needs elevated privilege | TLS, short-lived credentials, an identity provider |
| One shared admin token | single operator | random per run, file mode 600 | per-user identities, roles, audit log |
| In-memory catalogue and customers | no database (ADR-003) | synthetic data only | managed database with least-privilege accounts |
| Heap dump and JFR to local files | the point of S01-06 and S01-08 | `.run/` only; delete after use | protected volume, restricted access, short retention |
| `HeapDumpOnOutOfMemoryError` in the drill | to show the artefact | drill JVM only (64 MiB heap); deleted by `reset.sh` | dump to a protected volume with a size cap |

## 7. Secrets handling

- No secret exists in the repository: `env.example` contains no token; the test token `test-token-not-a-secret` is a fake literal used
  only by `BookNestApiTest`.
- The run token: generated by `openssl rand -hex 24` (fallback: 24 bytes from `/dev/urandom` through `od`), written to
  `.run/admin-token` (mode 600), handed to the JVM only as `BOOKNEST_ADMIN_TOKEN`, never printed, never logged. A new token is created
  on every `scripts/start.sh`.
- Commands that need the token read the file and pass it through standard input: `curl_with_token` in `lib.sh`, or the documented
  `printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST URL`. Do not paste the token into a command line,
  a ticket or a chat.
- Do not set `BOOKNEST_ADMIN_TOKEN` in a shell profile or in `.env` (the key is not in the `.env` whitelist). A fixed token in the
  environment also makes `SecureDefaultsApiTest` fail when Maven is run directly (`scripts/test.sh` unsets every `BOOKNEST_*` variable, 17 section 8 item 6, FIXED
  static, not executed). `env.example` still suggests a fixed token for manual tests, but `start.sh` always generates a random one and overrides any exported value (17 section 8 item 44).
- Rotation: restart the app (`scripts/stop.sh`, `scripts/start.sh`); the old token is gone with the old process. Removal:
  `bash scripts/reset.sh --yes`.

## 8. Sensitive artefacts

| Artefact | Created by | May contain | Handling |
|---|---|---|---|
| JFR recording (`.run/logs/*.jfr`) | `--jfr`, S01-04, S01-06 | process environment including `BOOKNEST_ADMIN_TOKEN` (event `jdk.InitialEnvironmentVariable`, C-13), command line, system properties, class names, stack traces | treat as a secret; never attach to tickets; delete after analysis |
| Heap dump (`.run/oom-drill/*.hprof`) | `scripts/oom-drill.sh`, `-XX:+HeapDumpOnOutOfMemoryError` | every object on the heap; for a real service that includes request data, tokens and strings | the drill heap holds only empty byte arrays, but delete anyway: `rm -f .run/oom-drill/*.hprof` |
| Thread dumps (`.run/dumps/`) | `scripts/thread-dump.sh` | thread names and stack traces, no heap contents | internal data |
| Application log (`.run/logs/booknest.log`) | `scripts/start.sh` | stack traces for unexpected errors, one line per admin import and cache clear, no token | internal data |
| GC logs | `--gc-log`, `gc-compare.sh`, S01-02 | heap sizes and timings | low sensitivity |
| Result files (`.run/results/`) | scenario scripts | command output, counts, no token | low sensitivity |
| `.run/booknest.pid`, `.run/admin-token` | `start.sh` | pid; the token | token file mode 600 |

`.gitignore` excludes `.run/`, `target/`, `.env`, `*.hprof`, `*.jfr`, `*.log`. Never commit these. State plainly when sharing results:
share the summary tables, not the artefacts.

## 9. Dependency and supply-chain posture

- Dependencies: `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and `spring-boot-starter-test` (test scope) under
  `spring-boot-starter-parent` 4.0.0 (pinned, UNVERIFIED that the release and artifacts resolve, check C-01). No other direct dependency.
- No dependency scanner is installed or run here (the rule for this environment is to generate artefacts and steps, not to install
  software). Optional steps on the Mac, UNVERIFIED: `bash scripts/_mvn.sh dependency:tree` to list the resolved tree; if you choose to
  install a scanner (for example OWASP Dependency-Check or an SCA service), run it against `pom.xml` and record findings in the results
  template of [17-VERIFICATION.md](17-VERIFICATION.md).
- Maven Wrapper: not committed (ADR-012); generate it on the Mac and verify the distribution checksum recorded in
  `.mvn/wrapper/maven-wrapper.properties` (check C-07).
- Pinning: the parent version pins transitive versions; do not add `LATEST` or version ranges.
- First build needs internet access to Maven Central; afterwards the local `~/.m2` cache is used. Verify download integrity with the
  default Maven checksum policy (do not set `-Dmaven.wagon.http.ssl.insecure`).

## 10. Least privilege

| Aspect | State |
|---|---|
| OS privileges | no `sudo`; everything runs as the operator; files created with umask 077 where secrets could be present |
| Network | bound to loopback; no outbound calls from the application; the load generator is loopback-only |
| Filesystem | writes only under `.run/` and `target/`; the application itself writes nothing (no uploads, no persistence) |
| Process control | `stop.sh` signals only the recorded, verified pid; no `pkill`, no `killall` |
| Actuator | two endpoints; no details in health |
| Application roles | one admin capability (token), no roles; real systems need role separation (importer, auditor) |

## 11. Residual risks

| # | Risk | Likelihood in the lab | Impact | Plan |
|---|---|---|---|---|
| R-1 | token readable by same-user processes and stored in JFR and heap dumps | certain if those artefacts exist | the token (valid for one run only) | delete artefacts; production uses a secret manager and not environment variables (17 section 8 item 18) |
| R-2 | no rate limiting on any endpoint (brute force, cache busting, expensive queries) | low (loopback, one user) | CPU and GC amplification | gateway rate limits; drop `session` from the cache key in production (17 section 8 items 11, 12, 13) |
| R-3 | unauthenticated metrics and lab endpoints for other local users | low on a personal laptop | information disclosure, resource use | keep the Mac single-user; never run on a shared host |
| R-4 | bind address can be overridden by hand | low | exposes lab endpoints and metrics to the network | review the command line; consider a startup guard that refuses non-loopback with lab mode (not implemented) |
| R-5 | cleartext HTTP on loopback | very low | local sniffing needs elevated privilege | TLS in production |
| R-6 | formula injection on export (A-07) | low | spreadsheet execution on the importer's machine | prefix a single quote on export; validate on import |
| R-7 | `stop.sh` pid check accepts any process whose command contains `booknest.jar` | very low | wrong process stopped | acceptable in a lab |
| R-8 | memory use of concurrent large imports (each up to 5 MiB read into memory plus parse structures) | low | heap pressure | stream with a hard limit at the gateway |
| R-9 | script and Boot 4 behaviours unverified | medium | tests or checks fail on first run, not a security failure | checks C-01 .. C-20 |
| R-10 | no TLS, no CSRF concern (no cookies, no browser session) | n/a | none | add if a browser UI appears |
| R-11 | `booknest.cache.padding-bytes` (up to 1 MiB) times `booknest.cache.max-entries` (no upper bound) is unchecked: a legal configuration can retain hundreds of MiB (17 section 8 item 39) | low (operator-set) | `OutOfMemoryError` from configuration alone | refuse the combination above a heap budget at start-up |

## 12. Production adaptation checklist

1. Authenticate with an identity provider; authorise per operation; audit every admin action (who, when, counts).
2. Terminate TLS at a gateway; enforce request size, row count and rate limits there as well.
3. Remove the lab endpoints, the leaky cache and the engine override from the artefact (separate build profile), not only from configuration.
4. Keep secrets in a secret manager and inject them without exposing them in the process environment of a debuggable process; disable core
   dumps and restrict heap-dump locations; encrypt dump volumes.
5. Bound every cache by count and bytes, and keep client-controlled values out of keys.
6. Add dependency scanning (SCA), image or artefact scanning and a software bill of materials to the pipeline.
7. Export CSV safely (neutralise formula prefixes) and scan imports for oversize or malformed content before parsing.
8. Add structured logging with request ids and without sensitive values; centralise logs.
9. Run with the least privileges the platform offers (non-root, read-only filesystem, network policy).

## 13. How to verify the security claims on the Mac

```bash
# working directory: week-01
bash scripts/test.sh                                          # SecureDefaultsApiTest and BookNestApiTest carry most controls
bash scripts/start.sh --heap 512m
lsof -nP -iTCP:20101 -sTCP:LISTEN                             # PREDICTED local address 127.0.0.1:20101
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:20101/actuator/env          # PREDICTED 404
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20101/admin/cache/clear   # PREDICTED 401 (token configured by start.sh)
ps eww -p "$(sed -n '1p' .run/booknest.pid)" | grep -c BOOKNEST_ADMIN_TOKEN               # prints a count, not the token (C-13)
ls -l .run/admin-token                                        # PREDICTED -rw------- (mode 600)
bash scripts/stop.sh
bash scripts/reset.sh --yes                                   # deletes .run/ including the token
```

Results table (blank):

| Check | Command | Predicted | Observed |
|---|---|---|---|
| bind address | `lsof` above | `127.0.0.1:20101` | |
| actuator env | `curl` above | 404 | |
| admin without token | `curl` above | 401 | |
| token in `ps eww` | `grep -c` above | 1 (the token is in the environment) | |
| token file mode | `ls -l` above | `-rw-------` | |
| JFR environment event | `jfr print --events jdk.InitialEnvironmentVariable FILE.jfr` then count lines containing `BOOKNEST_ADMIN_TOKEN` (do not print them) | at least 1 | |
