# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a static review of the generated files; no control was tested by running it, no scanner was run, no network probe was made. Controls are described from the code, the tests (counted by reading, never run) and the scripts. Everything that depends on macOS, Docker Desktop,
PostgreSQL behaviour or Spring Boot 4 behaviour is marked "verify on the Mac" and tied to a check in [17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects are cited as "17 section 8 item N". All data is fictional; money is simulated; no secret appears in any file of this project (the only token-like literal is the obviously fake test value
`test-token-not-a-secret`, used only by tests).

Related: [adr/ADR-013-loopback-token-admin-lab-endpoints.md](adr/ADR-013-loopback-token-admin-lab-endpoints.md), [adr/ADR-014-per-run-random-database-passwords.md](adr/ADR-014-per-run-random-database-passwords.md), [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md),
[10-TESTING.md](10-TESTING.md) (tests that cover controls), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).
The enterprise security model (OAuth2/OIDC, RBAC, tenant isolation) is Week 19; this week implements the minimum that a local laboratory needs and says exactly where it stops.

## 1. Assets

| Asset | Why it matters | Where it lives |
|---|---|---|
| stock integrity (INV-STOCK: `available + reserved + confirmed = total`, `0 <= available <= total`) | overselling is the business harm; reconciliation depends on it | `inventory`, `reservations`, `stock_events` tables |
| reservations and idempotency keys | a reservation is a promise of a phone; a key is a replay capability | `reservations` table, response bodies |
| admin token | grants expiry sweeps, fixture reset and stats | `.run/admin-token` (mode 600), the JVM environment, curl's stdin config |
| database passwords (admin and application) | superuser and schema-owner access to all three schemas | `.run/db-admin-password`, `.run/db-app-password` (mode 600), container environment |
| availability of checkout | the revenue path must survive read floods | admission lanes, connection pool |
| diagnostic artefacts | JFR files, thread dumps and heap dumps can contain secrets and internal data | `.run/` |
| the developer's machine | the lab runs bounded failure injection on the user's own laptop | loopback ports 20201-20203 |

There is no personal data: shoppers are `S001`..`S010`, the product is fictional, payment is a pure function (`SimulatedPayment`).

## 2. Trust boundaries

```mermaid
flowchart LR
    U["Same-user local processes: curl, load generator (simulated clients)"] -->|"HTTP, 127.0.0.1 only"| A["PhoneRush JVM on 127.0.0.1:20201 (and 20203 baseline)"]
    O["Other machines and other OS users' network access"] -.->|"no route: loopback bind"| A
    A -->|"JDBC, password from environment, 127.0.0.1:20202"| D[("PostgreSQL 16 container (simulated infrastructure), published on 127.0.0.1 only")]
    S["scripts/*.sh and .run/ files (mode 600)"] -->|"environment, curl -K - stdin"| A
    S -->|"docker compose exec, sh -c psql inside the container"| D
    L["lab endpoints (flag-gated), admin endpoints (token-gated)"] --- A
```

| Boundary | Crossing | Control | Gap |
|---|---|---|---|
| network to JVM | HTTP on loopback | `server.address=127.0.0.1`; the load tools refuse non-loopback targets | no TLS; no authentication of shoppers (they are self-asserted path parameters) |
| JVM to database | JDBC with `phonerush_app` | non-superuser role, per-run random password via environment, `currentSchema` per instance | the container environment exposes passwords to the same OS user (item 49) |
| host to container | `docker compose exec ... sh -c` | commands address `-p phonerush-w02` only; no password on any command line | the application role can read every session's SQL (`pg_monitor`, item 48) |
| operator to admin API | `X-Admin-Token` | constant-time compare, 503 while disabled, 401 on mismatch, token never echoed | no rate limit on guesses (item 17) |
| operator to lab | `/lab/*` | exists only with `phonerush.lab.enabled=true`; durations capped at 5000 ms | no token on lab endpoints; they can hold a thread or a connection for 5 s |
| test to database | `phonerush_test` schema | same role, separate schema | shared schema, sequential tests only (item 47) |

## 3. Threat model (STRIDE)

| Threat | Example here | Mitigation present | Residual |
|---|---|---|---|
| Spoofing | calling `POST /checkout/S003/reserve` as another shopper; presenting a guessed admin token | none for shoppers (lab: no authentication, Week 19); admin: token with constant-time compare | any local process can act as any shopper; token guessing is unthrottled (item 17) |
| Tampering | oversell by concurrency; replay a key; change stock | atomic conditional `UPDATE`, UNIQUE on `idempotency_key`, partial unique index per shopper, CHECK constraints, guarded confirm/expiry updates; reset needs the token AND `confirm=RESET-PHONERUSH` | an authenticated admin can still reset stock (by design) |
| Repudiation | who reset the fixture or swept expiry | one `INFO` log line per admin call (`admin expire: released=N`, `admin fixture reset: stock=N`) | no audit trail of caller identity (single shared token); `stock_events` records stock deltas and reasons |
| Information disclosure | stack traces, SQL or class names in errors; metrics; secrets in processes, logs, dumps | `ApiError` bodies carry code and short message only (tested); SQL and stack traces are logged server-side only; actuator exposes `health` and `metrics` only with `show-details=never`; init script disables statement logging around the password | `docker inspect` and `ps eww` reveal secrets to the same OS user (check C-17); JFR/heap dumps can contain the environment (section 8) |
| Denial of service | read flood starves checkout; pool exhaustion; slow clients; large bodies; lab holds | bounded admission lanes with fast 503 + `Retry-After`, a separate checkout lane, Hikari timeout 1 s, Tomcat connection timeout 10 s, header/form size caps, loopback only | JSON bodies are not capped (item 16); lanes are per instance; lab endpoints hold threads (items 17, 35, 44) |
| Elevation of privilege | enabling the unsafe checkout or unbounded admission in a "production-like" start; lab endpoints reachable | `StrategyConfig` and `Admission` throw `IllegalStateException` unless lab mode is on; lab controller absent otherwise; admin disabled by default | whoever controls the environment of the JVM controls all of it (expected) |

## 4. Controls implemented (with evidence)

Evidence column: the file and, where one exists, the test (rows in [10-TESTING.md](10-TESTING.md) section 4). All are STATIC findings: reading, not running.

| # | Control | Evidence | Test |
|---|---|---|---|
| S-01 | loopback binding of the app (`server.address=127.0.0.1`) | `application.properties` | `SecureDefaultsTest` 5 (checks the property only, item 43) |
| S-02 | database port published on `127.0.0.1:20202` only | `compose.yaml` (`ports: "127.0.0.1:20202:5432"`) | check C-08 |
| S-03 | admin disabled while no token is configured: 503 `admin_disabled` even if a token is presented | `AdminAuth` | `AdminDisabledApiTest` 1, 2 |
| S-04 | wrong or missing token: 401; constant-time compare (`MessageDigest.isEqual`) | `AdminAuth` | `AdminApiTest` 1 |
| S-05 | the token is never echoed in a body or header and never logged | `AdminController` (logs counts only) | `AdminApiTest` 8 |
| S-06 | destructive reset needs the token and the exact `confirm=RESET-PHONERUSH`, affects only THIS schema, stock bounded 0..1000 | `AdminController`, `FixtureService`, `reset.sh` header | `AdminApiTest` 3, 5 |
| S-07 | lab endpoints do not exist without lab mode (404, no bean) | `LabController` `@ConditionalOnProperty` | `SecureDefaultsTest` 1 |
| S-08 | unsafe checkout and unbounded admission refused without lab mode (startup fails) | `StrategyConfig`, `Admission` | `SecureDefaultsTest` 6, 7, 8 |
| S-09 | strict identifier validation before SQL or logs: shopper `[A-Za-z0-9_-]{1,32}`, SKU `[A-Za-z0-9-]{1,32}`, key `[A-Za-z0-9_-]{8,64}`, reservation id UUID | `Ids` | `PhoneRushApiTest` 7, 8, 10, 18 |
| S-10 | `X-Request-Id` accepted only as `[A-Za-z0-9_-]{1,64}` (no log forging), else a UUID; `X-Deadline-Ms` only 1..30000 | `RequestContextFilter` | `PhoneRushApiTest` 20, 21 |
| S-11 | named SQL parameters everywhere (`JdbcClient`); the only dynamic SQL is `SET LOCAL statement_timeout = <int>` with an integer validated to 0..5000 in lab mode | repositories, `LabController.runSlow` | `DeadlineCancellationTest` 11 |
| S-12 | error bodies hide exceptions, packages and SQL; details are logged server-side | `ApiExceptionHandler` | `PhoneRushApiTest` 23 |
| S-13 | actuator exposes only `health` and `metrics`; no health details; no `env`, `heapdump`, `beans` | `application.properties` | `SecureDefaultsTest` 2, 3, 4 |
| S-14 | bounded admission and a protected checkout lane | `AdmissionGate`, `Admission` | `AdmissionGateTest`, `ReadLaneSheddingTest` |
| S-15 | Hikari acquisition timeout 1 s; transaction timeouts 5 s (checkout, expiry) and 10 s (read holds) | `application.properties`, strategy classes | `PoolExhaustionTest` |
| S-16 | HTTP limits: header size 16 KB, form post 16 KB, Tomcat connection timeout 10 s, accept count 100 | `application.properties` | none (item 16: JSON bodies uncapped) |
| S-17 | idempotency keys are unique across shoppers; reuse by another shopper is 422, never a replay of someone else's reservation | `AtomicCheckoutStrategy.replayOrConflict` | `AtomicCheckoutTest` 6, 7 |
| S-18 | database roles: `phonerush_app` NOSUPERUSER NOCREATEDB NOCREATEROLE, owns the three schemas; `REVOKE ALL ON DATABASE ... FROM PUBLIC` | `db/init/10-roles-and-schemas.sh` | check C-03 |
| S-19 | per-run random passwords generated into `.run/` (mode 600, `umask 077`); `compose.yaml` refuses to start without them (`:?`); passed by environment only | `db-up.sh`, `start.sh`, `compose.yaml`, `lib.sh` | checks C-03, C-17 |
| S-20 | the application password is read inside the container with psql `\getenv` (never on a command line), and statement logging is switched off for that session | `db/init/10-roles-and-schemas.sh` (item 14) | check C-03 (last command) |
| S-21 | the admin token reaches curl through a stdin config (`curl -K -`), never argv | `lib.sh` `curl_with_token`, `seed.sh` | check C-19 |
| S-22 | psql runs `sh -c` inside the container and takes the password from the container environment; schema names validated before use in `PGOPTIONS` | `lib.sh` `dc_exec_psql`, `db.sh` (item 11) | check C-09 |
| S-23 | load tools accept loopback targets only (`127.0.0.1`, `localhost`, `[::1]`, http only), cap users, duration, rate; the token is passed by environment variable NAME only (`--token-env`) | `LoadGenerator`, `FlashSaleClient` | pending P-09, P-10 |
| S-24 | `thread-dump.sh` refuses unrecorded PIDs unless `--any-pid`; `--json` only for the recorded app PID; `stop.sh` checks the process name before SIGTERM/SIGKILL and never uses `pkill` | `thread-dump.sh`, `stop.sh` (items 15, 23) | check C-20 |
| S-25 | `reset.sh` needs `--yes`, resolves `.run` with `pwd -P`, refuses symlinks and unexpected paths, and keeps `.run` if `docker compose down -v` fails | `reset.sh` (item 13) | manual |
| S-26 | `.gitignore` excludes `.run/`, `.env`, `target/`, `*.jfr`, `*.hprof`, `*.log` | `.gitignore` | `git status` after a run |

## 5. Abuse cases

| ID | Abuse | Expected handling (PREDICTED) | Test or scenario |
|---|---|---|---|
| AC-01 | ten buyers press Reserve at once to oversell | exactly 3 reservations, 7 `out_of_stock`; INV-STOCK holds | `AtomicCheckoutTest` 1; S02-01 |
| AC-02 | a double-click or a retry storm with one key | one reservation, replays 200 `replayed:true`, one decrement | `AtomicCheckoutTest` 4, 5; S02-02 |
| AC-03 | use a victim's key from another shopper to read or steal the reservation | 422 `idempotency_key_reused`; nothing of the victim's reservation is returned | `AtomicCheckoutTest` 6; S02-02 |
| AC-04 | probe for valid keys: 422 reveals that a key EXISTS for another shopper | accepted risk (lab); clients must generate high-entropy keys; production returns the same status for unknown and foreign keys or scopes keys per authenticated principal | none |
| AC-05 | cart hoarding / reservation squatting: reserve all three phones and never pay | bounded by one active reservation per shopper and SKU (partial unique index) and the 120 s TTL; a real system adds authentication, per-account and per-device limits, purchase limits | `SchemaConstraintsTest` 6, 7; `ExpiryTest` |
| AC-06 | confirm or read someone else's reservation by id | possible if the UUID is known (no shopper authentication in the lab); the id is a random UUID, not enumerable; random ids give 404, malformed give 400 | `PhoneRushApiTest` 18, 19 |
| AC-07 | guess the admin token | 401 on each guess, constant-time compare, no lockout (item 17); 24 random bytes (48 hex characters, `openssl rand -hex 24`) per run | `AdminApiTest` 1 |
| AC-08 | call admin while disabled | 503 `admin_disabled` | `AdminDisabledApiTest` 1, 2 |
| AC-09 | reset the fixture in the middle of a sale | requires token plus the confirm value; deletes THIS schema's rows only; concurrent behaviour untested (P-05) | `AdminApiTest` 3, 4 |
| AC-10 | flood reads to starve checkout | read lane sheds with 503 + `Retry-After: 1`; the checkout lane and the connections left by a 4-permit lane keep payment alive | `ReadLaneSheddingTest`; S02-07, S02-08 |
| AC-11 | exhaust the pool with slow requests | 503 `db_busy` within about 1 s and recovery; lab holds only in lab mode | `PoolExhaustionTest`; S02-08 |
| AC-12 | very large or slow request bodies | slow clients: Tomcat connection timeout 10 s; large JSON bodies are NOT capped (item 16) | pending P-04 |
| AC-13 | forged `X-Request-Id` to inject log lines | invalid id replaced by a UUID; id restricted to `[A-Za-z0-9_-]{1,64}` | `PhoneRushApiTest` 20 |
| AC-14 | abusive `X-Deadline-Ms` (0, negative, huge, non-numeric) | 400 outside 1..30000; a tiny valid deadline only hurts the caller (504) | `PhoneRushApiTest` 21 |
| AC-15 | SQL injection through path, header or body | identifiers validated; named parameters; the one dynamic statement uses a validated integer | `PhoneRushApiTest` 8, 10, 12 |
| AC-16 | reach the lab endpoints in a normal start | 404 | `SecureDefaultsTest` 1 |
| AC-17 | start the flawed checkout or unbounded lanes without lab mode | startup refused | `SecureDefaultsTest` 6, 7 |
| AC-18 | read secrets from process list, container metadata, dumps | possible for the SAME OS user (check C-17); not for other machines | check C-17 |
| AC-19 | stale confirm after expiry, or a declined payment against an expired reservation | 409 `reservation_expired`; with `SIMULATED_DECLINE` the payment is evaluated BEFORE the status check, so 402 is returned (item 34): a real provider would be charged for an expired reservation | `ExpiryTest` 4, 5; pending P-14 |
| AC-20 | oversize or hostile query parameters on lab endpoints | 400 outside the ranges (`ms` 1..5000, `deadlineMs` 0..5000) | `LabEndpointsTest` 13; `DeadlineCancellationTest` 11 |

## 6. Lab-only shortcuts (deliberate, bounded, documented)

| Shortcut | Why it exists | Bound | Production answer |
|---|---|---|---|
| no shopper authentication: `shopperId` is a path parameter | the week teaches concurrency, not identity | loopback only, fictional data | OAuth2/OIDC, the principal replaces the path parameter (Week 19) |
| lab endpoints without a token | convenience for scenarios | flag-gated, loopback, `ms` capped at 5000 | never ship them; test environments only |
| flawed checkout and unbounded lanes selectable | needed for S02-03 and S02-07 | refused unless lab mode is on; baseline runs in its own schema `baseline` on 20203 | no such switches |
| `GET /products/{sku}?holdMs=` | slow-query emulation | 400 `lab_only` outside lab mode; range 0..5000 | none |
| passwords and token in `.run/` and container/process environment | no secret manager locally | per-run random, mode 600, never in argv, never committed | secret manager, short-lived credentials, workload identity |
| `GRANT pg_monitor TO phonerush_app` | lets `db.sh` read other sessions' SQL | local only | a separate monitoring role (section 10) |
| the fake test token `test-token-not-a-secret` | tests need a configured token | test configuration only; never printed by scripts | per-environment secrets |
| no rate limiting, no TLS, no security headers | out of scope for the week | loopback | gateway rate limits, TLS at the edge, standard headers |
| `thread-dump.sh --any-pid` | diagnosing a foreign JVM | warns; refuses `--json` for foreign PIDs (item 23) | not applicable |

## 7. Secrets handling

Rules followed by every file in this project: no password, token or key in source, config, `env.example`, tests, logs, documents or examples; secrets are generated per run, kept in `.run/` with mode 600 (`umask 077`, item 15) and passed only through environment variables or stdin.

| Secret | Created by | Stored | Passed to | Never |
|---|---|---|---|---|
| database admin password (`phonerush_admin`, image superuser) | `db-up.sh` (32 random letters and digits from `/dev/urandom`) | `.run/db-admin-password` | the container as `POSTGRES_PASSWORD` through `compose.yaml` (`:?` refuses a blank) | argv, git, `env.example`, logs |
| database application password (`phonerush_app`) | `db-up.sh` (random) | `.run/db-app-password` | the container as `PHONERUSH_DB_PASSWORD` (init script reads it with `\getenv`), the JVM as `PHONERUSH_DB_PASSWORD`, tests via `scripts/test.sh` (environment only) | argv, git, logs, URL query strings |
| admin token | `start.sh` (`openssl rand -hex 24`, or `od` on `/dev/urandom` as the fallback; first instance; reused by the baseline instance while it runs) | `.run/admin-token` | the JVM as `PHONERUSH_ADMIN_TOKEN`; curl through `curl -K -` | argv, git, logs, responses |

Known exposure (state it plainly): `docker inspect phonerush-w02-db` shows the container environment, including both passwords, to any process of the same OS user; `ps eww` on macOS shows the environment of the JVM including the token and the application password; a heap dump or a JFR file can contain them (item 49, check C-17).
This is acceptable for a laptop laboratory and wrong for production.

Safer alternatives considered (options, with the safest default marked; see section 11 for the decisions):

1. Keep environment variables (current; simplest; exposure above).
2. Use `POSTGRES_PASSWORD_FILE` and a mounted file for the database admin password, and read the application password from a file in the application (SAFEST of the three for the container side; extra moving parts; UNVERIFIED with this compose setup).
3. Use trust or peer authentication (rejected: removes authentication).

The test password never appears in Maven output: `DbTestSupport` prints the URL without its query part and never the password. `test.sh` and the scenarios store output under `.run/results/`; it contains no secret.

## 8. Sensitive artefacts

| Artefact | Where | Sensitive because | Handling |
|---|---|---|---|
| `.run/` folder | `week-02/.run/` | passwords, token, pid files, logs, results | git-ignored; delete with `bash scripts/reset.sh --yes` |
| JFR recordings (`*.jfr`) | `.run/` | can contain the process environment (`jdk.InitialEnvironmentVariable`), class and thread names, stacks | `start.sh --jfr` switches the environment event off (option syntax UNVERIFIED, C-17, C-20); `jfr.sh start` on a RUNNING JVM uses plain `profile` settings and does NOT; never share or commit a `.jfr` |
| thread dumps | `.run/dumps/` | thread names and stacks | internal data; `--any-pid` can dump an unrelated JVM (item 23) |
| heap dumps (`*.hprof`) | not produced by this week's scripts | would contain every in-memory secret | git-ignored; delete immediately if you create one |
| application log | `.run/logs/phonerush.log`, `baseline.log` | request ids, shopper ids, counts; no passwords or tokens by design | local only |
| database log | `docker compose -p phonerush-w02 logs db` | slow statements (250 ms threshold) may include literals | the init script's statement logging is disabled around the password (item 14); verify with check C-03 |
| result files | `.run/results/` | load output, scenario output | contain no secret |
| the Docker volume `phonerush-w02-pgdata` | Docker | all fixture data and the role passwords' hashes | removed by `reset.sh --yes` |

## 9. Dependency and supply-chain posture

| Item | State | Risk | Mitigation or next step |
|---|---|---|---|
| Spring Boot 4.0.0 parent (managed versions) | pinned in `pom.xml`; UNVERIFIED (C-01) | an unreleased or changed artifact breaks the build; a vulnerable transitive version | `bash scripts/_mvn.sh dependency:tree` and update the Boot version; Boot's dependency management pins the transitive set |
| PostgreSQL JDBC driver, HikariCP | transitive or managed by Boot | driver CVEs | review release notes; rebuild |
| `postgres:16` image | multi-arch tag, not pinned by digest | tag moves silently; supply-chain substitution | after C-02, pin `postgres:16@sha256:<digest>` as the compose file comment says |
| Maven Central | HTTPS, no checksum policy beyond Maven defaults | compromised artifact | Maven verifies checksums; consider a repository manager |
| Maven Wrapper | not committed (binary files are never fabricated) | none from a wrapper; the installed `mvn` is trusted | generate on the Mac (see [02-SETUP.md](02-SETUP.md)) |
| scripts | bash only, no network except `docker`, `mvn`, `curl` to loopback | a poisoned download would run Maven plugins | review `pom.xml` plugin list (Boot parent defaults) |
| SBOM and vulnerability scan | none generated | unknown known-CVEs | optional: `mvn org.cyclonedx:cyclonedx-maven-plugin:makeAggregateBom` and a scanner (not installed here; never install software on the generation machine) |
| container as root user inside the image | the official image drops to `postgres` after init | standard | no change |

## 10. Least privilege

| Principal | Rights | Reason |
|---|---|---|
| `phonerush_admin` | superuser, created by the image; used only by the image and the init script | needed to create roles and the extension |
| `phonerush_app` | LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE; owns schemas `phonerush`, `baseline`, `phonerush_test`; CONNECT on the database; `pg_monitor` | runs the app, the tests and `db.sh`; `pg_monitor` is the lab's compromise so `db.sh activity` can read other sessions' queries and `pg_stat_statements` |
| PUBLIC | `REVOKE ALL ON DATABASE phonerush FROM PUBLIC` | nobody else may connect |
| application process | the developer's OS user; no `sudo`; scripts never use `sudo` | local lab |
| containers | only the project's own (`-p phonerush-w02`); nothing prunes or stops anything else | scripts address the project explicitly |

An application role that owns its schema can drop and recreate tables: acceptable here because `schema.sql` is applied at start (ADR-016); production separates the migration role from the runtime role (Weeks 18, 21).

## 11. Residual risks and decisions with options

| # | Residual risk | Impact | Item |
|---|---|---|---|
| R-01 | no shopper authentication: any local process can reserve or confirm for any shopper id | integrity of fictional data | lab shortcut |
| R-02 | no admin guess throttling | token guess (192-bit random token: negligible) | 17 |
| R-03 | unbounded JSON bodies | memory pressure on the JVM | 16 |
| R-04 | secrets visible to the same OS user | local compromise only | 49 |
| R-05 | `pg_monitor` grant | the app role can read all SQL text | 48 |
| R-06 | idempotency-key existence oracle (422) | key probing | AC-04 |
| R-07 | payment authorised for an expired reservation (decline wins over 409) | a real provider would be charged | 34 |
| R-08 | the caller deadline does not reach the running checkout statement | long statements keep connections | 33 |
| R-09 | lab and admin work bypasses the lanes | thread or connection use outside protection | 35, 44 |
| R-10 | DB-down looks like `db_busy` | misleading diagnosis | 40 |
| R-11 | loopback test checks a property, not a socket | a bind regression could pass the test | 43 |
| R-12 | image tag not pinned by digest | supply chain | section 9 |
| R-13 | no TLS, no security headers | irrelevant on loopback, mandatory later | production list |

Decisions where the right answer is uncertain, with options and the safest default (the documentation records the current state; code changes are for the owner):

| Decision | Options | Safest default | Trade-off |
|---|---|---|---|
| D-1 admin token guess throttling | (a) none, loopback lab (current); (b) in-process failure counter with a short lockout and a constant-time compare; (c) a gateway rate limit and a lockout in front of the service | (c) in production, (b) as the lab improvement | (b) adds state and a self-DoS lever (an attacker can lock the operator out); (a) is acceptable only on loopback |
| D-2 diagnostics role | (a) keep `pg_monitor` on `phonerush_app` (current); (b) a separate `phonerush_monitor` role used only by `db.sh`; (c) run `db.sh` as the superuser | (b) | (c) widens exposure most; (b) needs a second generated password and an init-script change |
| D-3 JSON body size | (a) none (current); (b) a servlet filter that rejects bodies above a small limit by `Content-Length` and by bounded reading; (c) a reverse-proxy limit | (b) plus (c) in production | (b) must also bound chunked bodies |
| D-4 where secrets live locally | (a) environment (current); (b) mounted files and `POSTGRES_PASSWORD_FILE` for the database; (c) trust authentication | (b) for the database side | (b) still leaves the app password in the app environment or a file the app reads |
| D-5 payment before status check | (a) current order; (b) check status and `expires_at` first, then authorise; (c) authorise, then void or refund if the guarded confirm fails | (b) now, (c) as the production compensation | (b) leaves a small race window (the guarded update remains the arbiter) |

## 12. Production adaptation checklist

- Authentication and authorisation (OIDC, short-lived tokens), the principal replaces `shopperId`; per-account purchase limits; bot defence and rate limits at the gateway (Weeks 12, 19).
- TLS at the edge, security headers, request size limits, timeouts and a WAF as appropriate; CORS configured explicitly if a browser client exists.
- Secrets from a secret manager; no secrets in environment variables of shared hosts; rotate credentials; separate migration, runtime and monitoring database roles.
- Per-role `statement_timeout`, `lock_timeout` and `idle_in_transaction_session_timeout` as a backstop to application timeouts.
- Keys scoped per authenticated principal; identical answers for unknown and foreign keys; expiry of stored keys.
- Authorise payments only for live reservations and compensate (void or refund) when the confirm loses the race; reconciliation job for INV-STOCK.
- Admin work on a separate network path, an audit log with the caller identity, and its own lane and pool.
- Never expose lab or diagnostic endpoints; continuous JFR with the environment event disabled; dumps encrypted at rest and access-controlled.
- Dependency scanning, an SBOM, image digests, signed images.
- Connection budget enforced across replicas with a pooler ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 2.1).

## 13. How to verify the security claims on the Mac

```bash
# working directory: week-02; start the lab instance first: bash scripts/start.sh --lab
# 1. loopback binding: listeners must show 127.0.0.1, never * or 0.0.0.0 (check C-08)
lsof -nP -iTCP:20201 -iTCP:20202 -iTCP:20203 -sTCP:LISTEN
# 2. the app must not answer on a non-loopback interface address (replace en0 if needed; expected: connection refused)
curl -sS --max-time 3 "http://$(ipconfig getifaddr en0):20201/actuator/health" || echo "refused or unreachable (expected)"
# 3. admin disabled/401 behaviour without a token (expected 401 while the instance runs with a token)
curl -sS -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20201/admin/expire
# 4. lab endpoints exist only in lab mode: stop, start WITHOUT --lab, expect 404
bash scripts/stop.sh && bash scripts/start.sh
curl -sS -o /dev/null -w '%{http_code}\n' 'http://127.0.0.1:20201/lab/hold?ms=10'
# 5. unsafe checkout refused without lab mode: expect a startup failure message naming phonerush.lab.enabled=true
bash scripts/stop.sh
PHONERUSH_RESERVATION_MODE=unsafe bash scripts/start.sh || echo "start refused (expected)"
# 6. error bodies leak nothing
curl -sS 'http://127.0.0.1:20201/products/NOPE'; echo
curl -sS -X POST -H 'Content-Type: application/json' -d '{bad json' http://127.0.0.1:20201/carts/S001/items/PHONE-001; echo
# 7. file modes of the secrets (expected -rw-------)
ls -l .run/admin-token .run/db-app-password .run/db-admin-password
# 8. no secret in the database log (expected 0; the pattern file keeps the password off the command line)
docker compose -p phonerush-w02 -f compose.yaml logs db 2>&1 | grep -c -F -f .run/db-app-password
# 9. repository scan for secrets and literals (expected benign matches only: the fake test token, property names)
grep -rnEi '(password|secret|token)[[:space:]]*[:=][[:space:]]*[^$[:space:]]' --exclude-dir=.run --exclude-dir=target --exclude-dir=docs . | head -40
# 10. exposure of environment (local, check C-17): counts and names only
ps eww -p "$(cat .run/phonerush.pid)" | grep -c 'PHONERUSH_ADMIN_TOKEN'
docker inspect phonerush-w02-db --format '{{range .Config.Env}}{{println .}}{{end}}' | sed 's/=.*/=<hidden>/'
```

Expected (PREDICTED): step 1 shows only `127.0.0.1`; step 2 fails; step 3 prints `401` (or `503` if the token did not bind: check C-19); step 4 prints `404`; step 5 prints an `IllegalStateException` message and the start fails; step 6 returns bodies with only `status`, `error`, `message`;
step 7 mode `-rw-------`; step 8 prints `0`; step 9 lists property names and the test token only; step 10 prints `1` and the variable names. Any other result is a finding: record it in section 7 of [17-VERIFICATION.md](17-VERIFICATION.md).
