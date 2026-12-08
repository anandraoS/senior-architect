# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a threat model written by reading the code, the scripts, the compose file, the tests and the scenarios of the CoinLedger lab (an event-sourced loyalty wallet and a CRUD baseline behind one HTTP contract). No control was exercised, no scan was run, no request was sent, no database was started and no penetration test was made. Whether a control holds on the Mac depends on behaviour of Spring Boot 4.0.0, Spring 7, Tomcat 11, Jackson 3, HikariCP, the PostgreSQL JDBC driver, Docker and PostgreSQL 16 that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)); commands that rely on macOS tools or on that behaviour are marked "verify on the Mac". CoinLedger is a laboratory: every listener is on 127.0.0.1, every member, command and balance is fictional, and nothing here makes the project production-safe. Section 12 lists what is NOT built and what a real deployment needs. Known defects are cited only as "17 section 8 item N". Week 08 has ONE secret class: the generated PostgreSQL passwords of the jdbc storage mode. They are created per run by `scripts/db-up.sh` into `.run/db-password` and `.run/db-admin-password` (mode 600) and handed over only as the environment variables `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` for the single command that needs them. This document names those variables and files and never contains a value, a password-looking example or a connection string with a password; the same rule applies to every file of the project.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S08-02, S08-03, S08-04, S08-06, S08-07, S08-08, S08-10, S08-12), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [13-QUESTIONS.md](13-QUESTIONS.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [adr/ADR-004-idempotent-commands-by-command-id.md](adr/ADR-004-idempotent-commands-by-command-id.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [adr/ADR-014-lab-guard-host-header-and-custom-header.md](adr/ADR-014-lab-guard-host-header-and-custom-header.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md).

## 1. Scope, assets and rules of this document

| Asset | Where it lives | Why it matters |
|---|---|---|
| The event log (source of truth) | memory mode: `InMemoryEventStore` lists and maps of ONE JVM, lost at restart; jdbc mode: table `coinledger.events` in PostgreSQL 16 (volume `coinledger-w08-pgdata`) | integrity of every balance: the balance is a fold of these rows; whoever can write or edit them decides what every member owns |
| Derived data: the read model (`wallet_view`, `history_view`), the snapshots, the projector checkpoint | the same stores, same two modes | answers `/balance` and `/history` (read model) and, through `WalletQueryService.currentState`, the DECISIONS of commands and the `/wallet` answer (snapshot); disposable by design, but a wrong snapshot makes a wrong decision (section 4.12) |
| Lab controls `/lab/**` | `web.LabController` (event-sourced; present only with the flag on), the baseline's lab controller (always present, gated only by its filter), the guard `LabGuardFilter` | reset (in jdbc mode a `TRUNCATE` of every table), append legacy events, corrupt the read model or a snapshot, inject events, pause the projector, read raw events and every `commandId` |
| The database passwords (jdbc mode) | `.run/db-password` (application role `coinledger_app`), `.run/db-admin-password` (container superuser `coinledger_admin`), the environment of the JVM, the environment of the database container | access to the event store and, with the admin password, to the whole database (section 4.9, 4.10) |
| The database container and its port | container `coinledger-w08-db`, compose project `coinledger-w08`, published on 127.0.0.1:20805 only | reachable from any local process; its environment is readable by anyone who can talk to the Docker daemon (17 section 8 item 17) |
| Availability of one JVM and one database | Tomcat threads (ASSUMED 200), the pool of at most 10 connections, the append lock, the projector lock, heap (256 MB default), memory growth | a hostile or merely busy client can starve others (section 4.13) |
| Logs and local files | `.run/<app>.log`, `.run/<app>.pid`, `.run/results/` (folder mode 700, files mode 600) | must never contain a secret; can contain member ids, event ids and exception stacks |
| Build supply chain | the two `pom.xml` files (Boot parent 4.0.0, build-helper-maven-plugin 3.6.0, the PostgreSQL driver), the image `postgres:16`, the scripts | what executes on your Mac (section 7) |

Rules followed by the code and by this documentation (organisation rules plus the project brief): no secret in code, configuration, logs, tests, scripts, examples or documents; secure defaults (loopback only, lab off, memory storage so that no secret exists unless asked, a refusal instead of a fallback); a security control is never disabled to make something work; external input (headers, query values, path segments, JSON bodies, files read by tools, the output of a download) is untrusted. Where a security choice was unclear, section 8 lists two or three options, labels the safest default and explains the trade-off; this documentation proceeds with the safest default as a RECOMMENDATION and changes no code (the code belongs to other authors; a change would be separate, approved work). Nothing here claims a regulatory outcome: where the design makes something possible (an audit trail of what happened, erasure by crypto-shredding), the text says what is possible and what is not built (17 section 8 items 5 and 6).

## 2. Trust boundaries and data flow

```mermaid
flowchart LR
  U["Local process of the same OS user, or a browser page: 127.0.0.1, cleartext HTTP, NO authentication"] -->|"/api/v1/** (strict JSON, 16 KiB cap)"| E["Event-sourced app, 127.0.0.1:20801, one JVM"]
  U -->|"/api/v1/** (same contract)"| C["CRUD baseline (deliberately flawed), 127.0.0.1:20802, memory only"]
  U -->|"/lab/** only with the flag: Host check and X-CoinLedger-Lab header"| E
  U -->|"/lab/** guarded like the ledger; no database, no events"| C
  E -.->|"memory mode: in-process stores, no network, no secret"| M["In-memory event log, read model, snapshots"]
  E -->|"jdbc mode only: HikariCP pool of at most 10, user coinledger_app, password from CL_DB_PASSWORD, JDBC URL on 127.0.0.1:20805, no TLS (SIMULATED production database)"| D["PostgreSQL 16 in a container, published on 127.0.0.1:20805"]
  S["scripts/*.sh (bash 3.2, macOS)"] -->|"curl to loopback; java -jar with a scrubbed environment"| E
  S -->|"docker compose -p coinledger-w08; password only as environment of that command"| D
  F[".run/ (dir 700, files 600): pid, log, mode, lab, db-password, db-admin-password, results"] -.-> S
  X["Another local user, a page opened in the user's browser, or anyone who can talk to the Docker daemon"] -.->|"can reach loopback; same-user can read .run/ and process environments; the Docker daemon exposes the container environment"| U
```

Boundaries: (1) the machine boundary: `server.address=127.0.0.1` in both `application.properties`, refused at start by `StartupChecks` if it is anything else (a missing value would bind every interface and is refused too); the database port is published as `127.0.0.1:20805:5432` and nowhere else; the scripts add `--server.address=127.0.0.1` again and offer no `--port` flag; (2) the OS-user boundary: every process of the same user can connect to the three ports, read `.run/` (including both password files) and read the environment of the JVM (`ps eww`); that is an accepted local-lab residual risk (17 section 8 item 17); (3) the application boundary: every header, path segment, query value and body is untrusted; (4) the browser boundary: a web page in the user's browser can send requests to loopback (section 4.3); there is no CORS configuration in either app (a search of `src/main` finds none: UNVERIFIED for Boot 4 defaults, verify on the Mac), so a cross-origin browser call that needs a preflight is not answered with permission headers, while a "simple" request still reaches the server; (5) the application-to-database boundary (jdbc mode): a TCP connection with password authentication from the pool to PostgreSQL, loopback, cleartext at the JDBC level (the URL has no `sslmode`), role `coinledger_app` without superuser rights; (6) the container boundary: the database runs in a Linux virtual machine under the Docker daemon; whoever can reach the daemon can read the container environment and exec into it (section 4.10); (7) the layer boundary INSIDE the event-sourced app (domain, application and ports, adapters, web, config) is enforced by `DependencyRulePlainTest` for maintainability and is NOT a trust boundary: all layers share one heap and one classpath.

## 3. Threat model (STRIDE summary)

| ID | Threat | S/T/R/I/D/E | Short answer in this lab | Section |
|---|---|---|---|---|
| T-01 | no authentication or authorisation: anyone who reaches a port can earn and redeem for any member, read any wallet, history and time-travel balance, and list every member | S, T, I, E | NOT mitigated, by design of the lab (loopback only); 17 section 8 item 5 | 4.1 |
| T-02 | the lab endpoints are used to reset the ledger, append events, corrupt the read model or a snapshot, inject events, pause the projector, read raw events and command ids, also from a web page | T, I, D | lab flag (404 when off) plus Host check plus custom header; NOT authentication; a local process can send both | 4.2 |
| T-03 | DNS rebinding: a hostile page rebinds its name to 127.0.0.1 and drives the apps as if same-origin | S, T, I | the Host check on `/lab/**` stops it there; `/api/v1/**` has NO Host check (gap) | 4.2, 4.3 |
| T-04 | cross-site request forgery: a page makes the browser send a request that changes state | T | every state-changing business POST needs `application/json` (forces a preflight no endpoint answers) and a body; lab POSTs need a custom header; there is NO bodiless state-changing POST on `/api/v1` | 4.3 |
| T-05 | hostile or ambiguous JSON: duplicate property names, trailing tokens, unknown properties, fractional or huge numbers, wrong types, invalid UTF-8, huge bodies, wrong media type | T, D | strict reader (Jackson 3 tree, hand-written type checks), a 16 KiB cap (at most 16 KiB plus one byte read), exact media type and charset, parser messages never returned | 4.5 |
| T-06 | error bodies and logs reveal internals or secrets | I | one three-field error body, generic 500, StoreException messages built from operation, exception class and SQLSTATE only; two documented gaps (an echoed unknown property name, the version number in a conflict message) | 4.6 |
| T-07 | the app or the database is reachable from other machines, or the app connects to a stranger's database | S, I, E | loopback binding checked at start; the JDBC URL must be `jdbc:postgresql://127.0.0.1:<port>/<db>` or `localhost`, no user info, no credentials in the query; the port is published on 127.0.0.1 only | 4.4 |
| T-08 | SQL injection through ids, parameters or payloads | T, I, E | every value is a bound named parameter of `JdbcClient`; the only concatenated text is the fixed column list constant; ids are regex-restricted before they reach the store | 4.7 |
| T-09 | the database password leaks through a command line, a URL, a log line, an exception message, a document, a file in git, or a dump | I, E | environment only; generated per run; mode 600 files; scrubbed JVM environment; hidden in `toString`; never echoed by `StartupChecks`; `.run/` and `.env` git-ignored; same-user visibility accepted | 4.9 |
| T-10 | the container environment is read: `docker inspect` shows both passwords to anyone who can use the Docker daemon | I, E | NOT mitigated (17 section 8 item 17): acceptable for a local lab, wrong for production | 4.10 |
| T-11 | tampering with the event store: a row is edited or deleted by someone with database access, or by the lab | T, R | immutability is a convention of the adapter (it only ever inserts), NOT a database permission: the application role owns the tables; no hash chain, no signature; reconciliation compares derived data with the log, not the log with anything | 4.8 |
| T-12 | a right-to-erasure request on an immutable log | I | NOT met (17 section 8 item 6): deleting rows breaks the contiguous versions; crypto-shredding or a redaction event is not built | 4.8 |
| T-13 | integrity of derived data: a corrupted snapshot makes wrong decisions and is copied forward; a corrupted read model answers wrong balances | T | the log is the truth; reconcile (full replay) detects; nothing blocks a corrupted snapshot at load time (17 section 8 items 10 and 19) | 4.12 |
| T-14 | resource exhaustion: unbounded history and member lists, `reconcile` and `asOfVersion` replays, a rebuild holding the projector lock, hot-stream 409 storms, pool exhaustion, unbounded growth, no rate limit | D | bounded body, bounded retry, bounded `/lab/events`, bounded `step`; no rate limit, no pagination, no retention | 4.13 |
| T-15 | command replay and idempotency keys: an attacker who knows a member and a command id can re-read the original answer; client-chosen keys are not secrets | I | replay answers the balance at the ORIGINAL version, same type and points only; a different command with the same key answers 409 `command_conflict`; scoped per member; NOT an authorisation mechanism | 4.14 |
| T-16 | repudiation: nobody can say who earned or redeemed | R | events record WHAT happened (type, points, reason, time) and no actor; the log makes an audit trail of facts possible, an audit of people is not built | 4.8 |
| T-17 | supply chain: a dependency, plugin, image or script that executes on the Mac is malicious or unresolved | T, E | well-known coordinates, no wrapper, no lock file, no scanning, image pinned by tag not digest | 7 |
| T-18 | transport interception | I | cleartext HTTP on loopback; cleartext JDBC on loopback; acceptable on a single-user machine, wrong beyond it | 4.15 |
| T-19 | misconfiguration: a typo in the storage mode, an out-of-range interval, a wide bind address, a non-loopback database URL or a missing password makes the app fail later and confusingly, or unsafely | T, D | refused at start with a message that names the property and never a value | 4.4 |
| T-20 | the two apps differ in a security-relevant behaviour that the shared contract does not test (the baseline's flaws read as vulnerabilities: a client retry credits twice, history can be edited, a stale writer is accepted) | T, R | listed so that nobody assumes parity beyond status and error code | 4.16 |

## 4. Controls, their residual risk and the defect items

Each subsection names the code that implements the control (as read), what it does, what it does not do, and a residual risk. Nothing was run; "the test proves" always means "the test, once run, is written to prove". Class names are under `com.senior.coinledger` (event-sourced) and `com.senior.coinledger.crud` (baseline).

### 4.1 No authentication, no authorisation, no identity (T-01, T-16; 17 section 8 item 5)

What exists: nothing. There is no Spring Security (it is in neither `pom.xml`: the event-sourced app has the webmvc, jdbc, actuator and test starters plus the PostgreSQL driver at runtime scope), no API key, no token, no session, no user. Any process that can open 127.0.0.1:20801 or :20802 can `POST /api/v1/members/{id}/earn` and `/redeem` for ANY member id (the first `earn` creates the stream, so the 999999 possible ids `M1`..`M999999` are all creatable), read `GET /api/v1/members` (every member that has an event), `/wallet`, `/balance` and `/history` of any member, and, on the event-sourced app, read the whole balance history with `?asOfVersion=N`. Member ids are guessable (`M1`, `M2`, ...), event ids are sequential (`EV-000001`, ...) and command ids are chosen by the caller, so everything is enumerable and addressable by anybody. Events carry no caller, so no action can be attributed (T-16; section 4.8). `GET /actuator/health` exposes `health` only (`management.endpoints.web.exposure.include=health`, `show-details=never`, and the event-sourced app sets `management.health.db.enabled=false`), so it answers `{"status":"UP"}` and tells nothing else, and it does not depend on the database.

Why this is acceptable here: the only reachable audience is the single OS user of the Mac (loopback), the data is fictional, and the lesson of the week is event sourcing, not access control. It is NOT acceptable anywhere else, and the documentation says so rather than hiding it. The lab guard raises the bar against browser attacks on `/lab/**` but is not authentication (section 4.2). The contract suites prove the HTTP contract, not any access control, because there is none. The domain rules (points range, no negative balance, contiguous versions, one event per command id) hold regardless of who calls: they are enforced in the handler and the store, not by the caller, so the damage an anonymous caller can do is availability and business state (spend any member's points), not corruption of the model.

What it would take: section 8, decision D-01, and section 12.

Residual risk: any local process, and any web page that can make the browser send requests to loopback after a DNS rebinding (section 4.3), can earn and redeem for any member and read everything.

### 4.2 The lab guard: flag, Host check, custom header (T-02, T-03, T-04; ADR-014; check C-17)

Code: `web.LabGuard` (the decision as plain static methods: `isLabPath`, `isAllowedHost`, `hasLabHeader`, `check`), `web.LabGuardFilter` (a servlet filter at `Ordered.HIGHEST_PRECEDENCE + 20` that applies the decision to every request whose URI is under `/lab`), `web.LabController` (`@ConditionalOnProperty(name = "coinledger.lab.enabled", havingValue = "true")`). The baseline has its own copies, `crud.web.LabGuard` and `crud.web.LabGuardFilter`, with the same rule; its `LabController` has NO condition: the controller bean always exists and only the filter keeps it unreachable when the flag is off (the event-sourced app has two layers there, the baseline one; 4.16).

The order of the checks is part of the contract and is the same in both apps:

| Step | Check | Refusal | What it defends |
|---|---|---|---|
| 1 | the lab flag `coinledger.lab.enabled` (default false) | 404 `not_found` for EVERY method and path under `/lab`, before the guard looks at anything else | a probe cannot tell whether a lab exists |
| 2 | `Host` header equals `127.0.0.1:<port>` or, ignoring case, `localhost:<port>`, where `<port>` is the port of the connection (`getLocalPort`), never a value from a header | 403 `forbidden_host` | DNS rebinding: a page whose name was rebound to 127.0.0.1 still sends `Host: attacker.example:<port>` |
| 3 | for POST only: the header `X-CoinLedger-Lab` equals `1` | 400 `lab_header_required` | simple cross-site POSTs: a custom header makes the browser send a CORS preflight first, and no endpoint answers a preflight with permission (there is no CORS configuration anywhere) |

Rejections are written by the filter in the contract error body (three fields), before any controller, parameter binding or exception handler runs. The path test errs on the side of matching: `isLabPath` strips path parameters (`;x=y`), percent-decodes (a `+` is protected first), collapses repeated slashes, resolves `.` and `..` segments and ignores letter case, and treats an undecodable URI as a lab path. Tests: `LabGuardPlainTest` (7 tests: `labPathsAreRecognisedAlsoWhenDisguised`, `hostMustBeALoopbackNameWithTheConnectionPort`, `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck`, `postNeedsTheLabHeaderWithTheExactValueOne`, `getNeedsNoHeaderAndPassesOnAGoodHost`, `rejectionBodyIsTheContractErrorBody`), `EventSourcedLabOffTest` (5 tests, among them `labPostWithoutTheHeaderIsAPlain404BecauseTheFlagIsCheckedBeforeTheGuard` and `everyLabPostAnswers404EvenWithTheLabHeader`), `EventSourcedBehaviourTest.labPostNeedsTheLabHeaderAndLabGetDoesNot`, the baseline's `LabGuardPlainTest` (7) and `CrudLabOffTest` (4), scenario S08-02 (the lab guard on both apps) and S08-12 (8 lab-off and 11 lab-on assertions with the real scripts, including that an `OPTIONS` preflight carries no `Access-Control-Allow-*` header).

What it does NOT do (the honest part):

- it is not authentication: any local process can send the header and a correct Host with one `curl` command, and the header carries no secret;
- it guards `/lab/**` ONLY: `/api/v1/**` has no Host check and no custom header (section 4.3);
- GET requests need no header: a page that rebinds the name is stopped by the Host check, but only on `/lab`; a cross-origin GET to `/lab/reconcile` (flag on) still reaches the server and costs a full replay even though the page cannot read the answer;
- the Host comparison is exact: an IPv6 literal such as `[::1]:20801` is refused (the bind address is IPv4 loopback only, so that is consistent);
- a refused request is not logged by the guard (no audit trail of probes);
- the flag is read in two places in the event-sourced app: the controller by the string `true`, the filter through the Boolean binder; an unusual value such as `yes` leaves the controller absent and the guard passing, so every lab path answers 404 (17 section 8 item 26); the failure is closed (nothing is exposed), only confusing.

What a successful lab call can do (the reason the guard exists), event-sourced app: `POST /lab/reset` clears the event store (in jdbc mode `TRUNCATE` of `events`, `snapshots`, `history_view`, `wallet_view` and `projector_checkpoint` and a restart of the position sequence: the source of truth is gone in one request), the snapshots, the read model, the checkpoint and the held events, and it does not block concurrent commands (17 section 8 item 21); `POST /lab/append-legacy` writes a schema v1 event for ANY member through the normal append path (so the version check, the unique constraints and the no-overdraw rule still apply, but the history of any member can be extended); `POST /lab/projection/corrupt` and `/lab/snapshot/corrupt` write wrong balances into derived data (section 4.12); `POST /lab/projection/inject` delivers a STORED event to the projector (it cannot forge content: it takes an existing event id); `/lab/projection/pause` makes every `/balance` stale until resume; `/lab/projection/rebuild` holds the projector lock for the whole replay; `GET /lab/events` discloses raw payloads and every `commandId` (the idempotency keys), `GET /lab/reconcile` and `/lab/info` disclose every balance, version and the mode. Baseline: `POST /lab/reset`, `POST /lab/edit-transaction` (rewrite a history row without touching the balance: the "fix it in the database" tamper that the baseline cannot detect by itself) and `GET /lab/consistency`.

Residual risk: MEDIUM while the lab flag is on (any local process), LOW against a web page (both browser attacks, rebinding and cross-site POST, are addressed on `/lab/**`), accepted because the flag is a deliberate, opt-in laboratory state and defaults to off (`start.sh` passes `--lab` only when asked, and scenarios always start with it because they need the reset).

### 4.3 Browser attacks on the business API: CSRF and DNS rebinding (T-03, T-04; 17 section 8 item 5)

The guard of section 4.2 protects `/lab/**`. The business API has only what the HTTP contract needs. Reading the controllers, the position is:

| Request a hostile page can make | Reaches the server? | Side effect? | Defence in the code | Reading (PREDICTED, UNVERIFIED browser behaviour) |
|---|---|---|---|---|
| `GET /api/v1/members`, `/members/{id}/wallet`, `/balance`, `/history` cross-origin | yes (a simple request) | none | the browser hides the answer from the page: no CORS headers are sent | safe against a cross-origin page, NOT against DNS rebinding: after the rebinding the page is same-origin to the attacker's name and can read everything, because no Host check exists outside `/lab` |
| `POST /members/{id}/earn` or `/redeem` with `Content-Type: text/plain` or a form type | yes (a simple request) | none | the media type is checked FIRST: `CommandController.parse` calls `ApiJson.requireJsonUtf8` before it reads the body, so the answer is 415 | no state change |
| `POST /members/{id}/earn` or `/redeem` with `Content-Type: application/json` | no: the type is not CORS-safelisted, so the browser sends a preflight that no endpoint answers with permission | none (cross-origin) | no CORS configuration | blocked by the browser; after DNS rebinding the page is same-origin and the call is allowed, so a rebinding page can earn and redeem for any member |
| lab POSTs (flag on) | no: the custom header forces a preflight | none (cross-origin) | `X-CoinLedger-Lab: 1` required, Host checked | blocked; after rebinding the Host check answers 403 |
| lab GETs (flag on) | yes (a simple request) | none, except CPU for `reconcile` and `events` | Host check (403 for a rebound name) | the page cannot read the answer cross-origin; after rebinding the Host check stops it |

There is NO bodiless state-changing POST on `/api/v1`: both commands carry a JSON body and need the JSON media type, so the weakness a bodiless "cancel" endpoint would have (a simple request that changes state) does not exist in this week's business API. Every lab POST is bodiless, but all of them need the custom header. This is a property of the current endpoint set, not a control: an added bodiless POST on `/api/v1` would need its own header or token.

Options to close the DNS-rebinding gap on `/api/v1` are in section 8 (D-02). Safest default for the lab itself: do not browse untrusted pages while a lab app runs, and run the lab flag only while a scenario runs. Whether a given browser blocks requests from a public page to a loopback address (private network access rules) is UNVERIFIED, verify on the Mac; do not rely on it.

### 4.4 Loopback binding and StartupChecks (T-07, T-19; ADR-014; check C-17)

Code: `server.address=127.0.0.1` in both `application.properties`; `config.StartupChecks` (event-sourced: a `BeanFactoryPostProcessor` that reads the `Environment` BEFORE any other bean exists), `crud.config.StartupChecks` (an `InitializingBean`: enough there because the baseline has one adapter); `compose.yaml` publishes `127.0.0.1:20805:5432`; `scripts/start.sh` passes `--server.address=127.0.0.1` again, offers no `--port` flag, accepts `--storage jdbc` only for the event-sourced app, validates every option VALUE before anything is built or started, and starts the JVM with a scrubbed environment (only `PATH`, `HOME`, `LANG` and `TMPDIR` survive; the password is added inside the subshell right before `exec`).

What the event-sourced `StartupChecks.check` refuses, in this order, with messages that name the PROPERTY (or the environment variable) and never a value:

1. `coinledger.storage` missing or other than `memory` or `jdbc`;
2. `coinledger.projection.mode` missing or other than `auto` or `manual`;
3. `coinledger.projection.poll-ms` outside 10..5000, `coinledger.projection.batch` outside 1..1000, `coinledger.snapshot.every` outside 0..1000, or any of them not a plain decimal number;
4. `server.address` other than exactly `127.0.0.1` (a missing value would bind every interface and is refused);
5. only when the storage is `jdbc`: an empty or blank `coinledger.db.password` (the message names the environment variable `CL_DB_PASSWORD`), and a `coinledger.db.url` that is not a loopback PostgreSQL URL: prefix `jdbc:postgresql:`, host exactly `127.0.0.1` or `localhost`, an explicit port 1..65535, a single simple database name as the path, no user info, no fragment, and no `user` or `password` parameter in the query (a comma-separated multi-host URL has no single host and is refused).

Why a `BeanFactoryPostProcessor`: it runs after the bean definitions are loaded and before the first singleton is created. A plain bean would be created in registration order, after the adapters and services, and with a bogus storage mode no adapter set exists, so the wiring would fail first with an anonymous "no qualifying bean" error and the refusal naming the property would never be reached. In memory mode the URL and the password are not examined at all (no DataSource exists, no pool is built, no secret is read). Tests: `StartupChecksPlainTest` (11 tests: `refusesAnyServerAddressButExactlyTheIpv4Loopback`, `jdbcModeNeedsAPasswordAndTheMessageNamesTheEnvironmentVariable`, `jdbcModeRefusesEveryNonLoopbackOrMalformedUrl`, `jdbcModeAcceptsLoopbackUrlsWithHarmlessParameters`, `theUrlAndPasswordAreNotExaminedInMemoryMode`, `refusalMessagesNameThePropertyAndNeverEchoTheValue`, `theRulesRunInTheDocumentedOrder`, and the others), the baseline's `StartupChecksPlainTest` (2), scenario S08-12 (ten JVM refusals with four assertions each: non-zero exit within a bound, the output names the property, the output does not echo the value, no dummy or generated database password appears in the output).

What it does not do: authenticate anyone (loopback is a boundary, not an identity); check that the password is strong or correct (only its presence; a wrong one fails at the pool); prove that the server behind the URL is the real database (no TLS, no certificate check: the URL accepts harmless extra parameters such as `currentSchema`, and an `sslmode` parameter would not be refused); stop a user who edits the code or the properties (the check refuses the start, which is the intended effect).

### 4.5 Strict JSON, media type, size and the query parameters (T-05)

Code: `web.ApiJson` (the one strict helper: `readBody`, `parseObject(byte[])`, `parseObject(String)`, `requiredText`, `optionalText`, `requiredLong`, `optionalNonNegativeInt`, `requireOnlyFields`, `requireJsonUtf8`, `write`, `error`), `web.CommandController.parse`, `web.QueryController`, `web.LabController`; the baseline's own copy in `crud.web.ApiJson`. Bodies are read by hand and parsed into a TREE by a strict Jackson 3 mapper (`tools.jackson`), never through Spring's message converter.

What it does, identically in both apps as far as the contract goes (the shared suites prove status and `error` code only):

- media type first: `application/json` with no charset or `utf-8`; anything else is 415 `unsupported_media_type`, before the body is read;
- size: `readBody` reads at most `MAX_BODY_BYTES` (16 KiB) plus one byte; an empty body or one longer than 16 KiB is 400 `invalid_request` without being parsed; a hostile client cannot make the server buffer more than 16 KiB + 1 per request;
- strict decoding: the bytes are decoded with a UTF-8 decoder that REPORTS malformed or unmappable input;
- strict parsing: `FAIL_ON_TRAILING_TOKENS` and `STRICT_DUPLICATE_DETECTION` are enabled; the root must be an object; `requireOnlyFields` refuses unknown properties; `commandId` must match `^[A-Za-z0-9_-]{1,64}$`, `reason` must match `^[A-Za-z0-9 _.-]{1,40}$`, the member id `^M[0-9]{1,6}$`; `points` must be an integral JSON number that fits a `long` (a string `"100"` is invalid) and is then range-checked 1..1000000 by the handler (422); `expectedVersion` must be a non-negative integral number that fits an `int`;
- query parameters: `asOfVersion` must match `^[0-9]{1,18}$` (17 section 8 item 25 for the cap); lab parameters are regex-checked before use (`member`, `eventId` `^EV-[0-9]{6}$`, `balance` `^-?[0-9]{1,18}$`, `max` `^[0-9]{1,9}$` and 1..1000); a member id that does not match answers like an unknown member (404 on queries);
- parser messages are never returned to the client: the three-field error body carries a fixed message, so Jackson internals are not disclosed;
- no polymorphic or class-directed deserialisation exists anywhere: the mapper builds trees and the code reads fields by name, so there is no gadget-chain surface of the kind that type-driven binding creates (UNVERIFIED for Boot 4 defaults; Spring MVC's converters are not used for these bodies because the controllers return pre-built `String` bodies and read the request bytes themselves);
- the stored payload is read back as a tree by `EventSerde`, with the same strictness (unknown field, duplicate property, trailing tokens, wrong shape, unknown type or a schema version above 2 are refused: `EventSerdePlainTest` has tests for each); a refused stored event fails the load loudly instead of producing a wrong balance (`WalletQueryServicePlainTest.anUnreadableEventFailsTheRebuildLoudly`).

Residual risk: LOW. Two documented gaps: the message of an unknown-property refusal names the property the CLIENT sent (`unknown property '<name>'`, JSON-escaped by the writer, bounded by the 16 KiB cap); and the version number appears in the message of a `version_conflict` (it is also what the client needs). `reason` is free text within a restrictive pattern and is stored in events and in the read model for ever: do not put personal data into it (section 4.8).

### 4.6 Error bodies, logs and log forging (T-06)

Code: `web.ApiExceptionHandler` (a `ResponseEntityExceptionHandler` that maps every domain, store and framework failure to the contract body), `adapter.jdbc.JdbcSupport`, `config.CoinLedgerProperties.Db`. Every failure answers `{"status","error","message"}`: business failures by type (`InvalidPointsException` 422, `InsufficientPointsException` 422, `MemberNotFoundException` 404, `CommandConflictException` 409, `VersionConflictException` 409), framework problems by status (400, 404, 405, 415), and everything else, a `StoreException` included, as 500 `internal_error` with a generic message; the detail goes to the server log only (`LOG.error("unexpected error", e)`), never an exception class or a stack to the client. The message of a `StoreException` raised by the jdbc adapters is built ONLY from the operation name, the exception CLASS name and the five-character SQLSTATE (`JdbcSupport.failure`): it never copies the original message, which could carry SQL text, connection details or a server detail line, and it does not chain the original exception as a cause, so neither a password nor a URL can reach a log line through it; the unit test `JdbcEventStoreAdapterTest.aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage` (database-gated) is written to prove that. `CoinLedgerProperties.Db.toString()` prints `password=<hidden>`, so a log line or exception message that prints the properties cannot leak it. `StartupChecks` messages name the property and never a value (tested by `refusalMessagesNameThePropertyAndNeverEchoTheValue`). Request bodies are not logged, there is no access-log configuration, and the lab shows stored payloads only as parsed JSON under `/lab/events`.

Gaps, stated plainly: (1) a database that is down or refuses the login at STARTUP fails inside the Hikari pool creation, before `JdbcSupport` can scrub anything; Spring's own start-up failure output (a stack trace in `.run/eventsourced.log`) can name the host, the port, the URL and the user name of the pool; it is not expected to contain the password, but that is UNVERIFIED and no scenario asserts it (S08-12 asserts the absence of a password for the ten `StartupChecks` refusals only), so read `.run/eventsourced.log` before sharing it (the S08-10 header says the same); (2) protocol-level errors that Tomcat answers before Spring (malformed request line, an oversize header block) may not use the contract body: UNVERIFIED and untested; (3) a log line is not an audit record: nothing logs who did what, only unexpected failures. Log forging: the only client-controlled text that reaches a log line is inside an exception message built by the framework (for example a rejected request path); the application's own messages are fixed, and `reason`, `commandId` and member ids are regex-restricted before they are stored.

### 4.7 SQL parameter binding (T-08; jdbc mode)

Every statement of the four jdbc adapters is built with Spring's `JdbcClient` and NAMED parameters (`:memberId`, `:commandId`, `:position`, `:limit`, `:payload`, ...) bound with `.param(name, value)`; values are never concatenated into the statement text. The only concatenation in `src/main` is the fixed column-list constant `COLUMNS` of `JdbcEventStore` in front of a constant `FROM` clause. Table and column names are literals; there is no dynamic `ORDER BY`, no `LIKE`, no identifier taken from input; the `LIMIT` is a bound parameter; `pg_advisory_xact_lock(8008)`, `nextval('event_position_seq')`, `setval(...)` and the `TRUNCATE` list are fixed text; `JdbcSchema` executes statements cut from the classpath script `coinledger-schema.sql` (not user-controlled), and its splitter refuses nothing but is documented to require a script without a semicolon inside a literal. In addition the inputs are narrowed BEFORE the store sees them: member ids by `^M[0-9]{1,6}$`, command ids by `^[A-Za-z0-9_-]{1,64}$`, reasons by `^[A-Za-z0-9 _.-]{1,40}$`, event ids by `^EV-[0-9]{6}$`, numbers by integral parsing. The `payload` is stored as text and read back as a JSON tree: a SQL-looking string inside a payload is just a string. The `dbsql` helper of [11-PERFORMANCE.md](11-PERFORMANCE.md) and the verification commands below run fixed SQL text only.

What binding does not protect: an authorised-looking caller with any valid member id can still do anything the API allows (section 4.1); the lab guard is separate from SQL safety. Residual risk: LOW (UNVERIFIED until C-14 and C-15 have run: the translation of a unique violation to `Conflict` or `Duplicate` and the transaction behaviour were only read, 17 section 8 items 9 and 22).

### 4.8 Immutable events, tampering and the audit trail (T-11, T-12, T-16; 17 section 8 item 6)

What the design makes possible: a complete, ordered history of facts per member (type, points, reason, time, command id, a per-member version without gaps and a global position), a balance that can be recomputed from the log at any time (`/lab/reconcile` does it), time travel to any version, and a rebuild of every derived structure from the log. That is the raw material of an audit trail of WHAT happened. It is not an audit: events carry no actor (no user id, no client id, no source address), `recordedAt` comes from the application's wall clock at append time and is informational (17 section 8 item 15), and no regulatory outcome is claimed.

What "immutable" means here, exactly: the `EventStore` port has no update and no delete method; the two adapters only INSERT (the memory store appends to lists, the jdbc store inserts); the only operation that removes events is `reset()`, reachable only through the lab. In the database, immutability is a convention of the adapter, NOT a permission: the application role `coinledger_app` owns the schema and, because the application creates the tables at startup, owns the tables, so it (and anybody holding its password, and the superuser) can `UPDATE`, `DELETE` or `TRUNCATE` `events` with plain SQL; there is no trigger, rule, row-level security or `REVOKE`. The unique constraints `(member_id, version)` and `(member_id, command_id)` and the `CHECK` constraints on `version` and `schema_version` are integrity rules against concurrent writers, not against a privileged editor.

What is NOT built: a hash chain (each event storing a hash of its predecessor, so an edit is detectable), signatures, anchoring of a stream head outside the database, an INSERT-only database role for the writer (with a separate migration role), `pgaudit` or any audit of database sessions, a second copy of the log. The baseline shows the contrast in memory: `/lab/edit-transaction` rewrites a history row and `/lab/consistency` flags the drift but cannot say which side is right; in the event-sourced app no endpoint edits an event, and a database-level edit would be invisible to `/lab/reconcile` unless it changes a balance that the read model or a snapshot already disagrees with (reconcile compares derived data with the log, never the log with anything independent).

Erasure (T-12, 17 section 8 item 6): a request to erase one member's data cannot be met by deleting rows. A deleted event leaves a gap in the versions: `WalletQueryService` refuses a non-contiguous stream with a `StoreException` (`aStreamWithAGapIsAStoreFailureNotASilentWrongBalance`), the balance of every later version changes, the projector's `lastVersion` logic would hold or ignore later events, and a snapshot above the gap stays wrong. What the design makes possible: crypto-shredding (encrypt each member's payloads with a per-member key kept outside the log and destroy the key; the rows stay, the personal content becomes unreadable), a redaction event (a new event type that supersedes content in the read model), or a tombstone stream with a salted pseudonym; each also needs the derived stores (read model, snapshots, backups, logs, the lab output) covered. None of these is built, no payload is encrypted, and member ids appear in clear in every row, snapshot, read-model row and log line. Treat the member id as a pseudonymous key in the lab and never put personal data into `reason` or `commandId`: they are immutable the moment they are stored (a reason to read ADR-016, on when not to choose event sourcing, before choosing it for personal data).

### 4.9 Secrets handling: the generated database password (T-09; jdbc mode; check C-17)

There is exactly one secret class: the PostgreSQL passwords, and they exist only when you ask for the database. In memory mode (the default) no secret exists, no DataSource is created and `StartupChecks` does not even look at the URL or the password.

How the secret is handled, step by step, as read from the scripts and the code:

| Step | What happens | File or class |
|---|---|---|
| generation | `ensure_secret_file` creates `.run/db-password` (application role `coinledger_app`) and `.run/db-admin-password` (container superuser `coinledger_admin`) ONLY when missing or empty: 48 hex characters from `openssl rand -hex 24`, else `od` over `/dev/urandom`; `umask 077`, folder `.run` mode 700, files mode 600; the value is never printed (the log says "generated ... mode 600; never printed") | `scripts/lib.sh`, `scripts/db-up.sh` |
| to the database container | `dc` exports `CL_DB_ADMIN_PASSWORD` and `CL_DB_PASSWORD` inside a subshell for that one `docker compose` command (environment only); `compose.yaml` refuses to start without them (the `:?` form), so a committed file cannot default a secret to a literal; the container receives them as `POSTGRES_PASSWORD` (image) and `CL_DB_PASSWORD` (init script and login check) | `compose.yaml`, `lib.sh` `dc` |
| creating the role | the init script reads the variable with psql's `\getenv` and binds it with `:'name'`, so it is on no command line, not even inside the container; before the `CREATE ROLE` it sets `log_statement = 'none'`, `log_min_duration_statement = -1` and `log_min_error_statement = 'panic'` for that session, so the statement text that carries the cleartext password is not written to the server log | `db/init/10-roles-and-schemas.sh` |
| the login check | `db-up.sh` pipes a fixed SQL text to `psql` INSIDE the container; `PGPASSWORD` is set there from the container's own environment, for that one process | `scripts/db-up.sh` |
| to the JVM | `start.sh` reads `.run/db-password` ONLY for `--storage jdbc`, checks its format (`^[A-Za-z0-9._-]{16,128}$`; a mismatch dies naming the FILE, not the value), scrubs the script's environment, and exports `CL_DB_PASSWORD` inside the subshell right before `exec java`; it clears its own copy right after the launch; the JVM arguments carry only non-secret settings | `scripts/start.sh` |
| to the tests | `test.sh --with-db` hands the password to the Maven process as an environment variable only; without the flag every ambient `CL_*` variable is removed, so a default run needs no database and the gated tests skip | `scripts/test.sh` |
| in the application | `application.properties` has `coinledger.db.password=${CL_DB_PASSWORD:}` (a placeholder, no value); `CoinLedgerProperties.Db.toString()` hides it; `StartupChecks` examines only its presence and names the VARIABLE in the refusal; `JdbcWiring` hands it to `HikariConfig` and nowhere else; a `user` or `password` parameter or user info inside the JDBC URL is refused at start | `config.*` |
| in logs and exceptions | `JdbcSupport` builds `StoreException` messages from operation, class and SQLSTATE only (section 4.6); request bodies and properties are not logged | `adapter.jdbc.JdbcSupport` |
| in documents and files | no document contains a value; `env.example` holds only the heap setting and says so; `.gitignore` lists `.run/` and `.env`; the scenarios use a dummy password generated at run time (never a literal) for the two refusal cases that need one | all |

What is asserted: S08-12 checks, once run, that the JVM process list line contains no password, that the application log contains no password assignment and none of the generated password, and that none of the ten refusal outputs contains a dummy or generated password (4 assertions per refusal case); S08-10 never reads, prints or passes the password itself; `StartupChecksPlainTest.refusalMessagesNameThePropertyAndNeverEchoTheValue` and `jdbcModeNeedsAPasswordAndTheMessageNamesTheEnvironmentVariable`; `JdbcEventStoreAdapterTest.aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage`. All PREDICTED, none executed.

Residual risks (accepted for a local lab, wrong for production): the password files are readable by the same OS user (and by anything that user runs, or any backup of the home folder); the environment of the JVM is readable by the same user (`ps eww` on macOS: verify) and is captured by a JFR recording or a heap dump (section 4.13 of [11-PERFORMANCE.md](11-PERFORMANCE.md) says not to share them: see its laptop-limits section); the container environment shows both passwords to anyone who can use the Docker daemon (section 4.10); the password is long-lived until the files are deleted and there is no scripted rotation: the init script runs only on the first start with an empty volume, so deleting `.run/` while keeping the volume makes the new passwords not match (the login check then fails with a message that says so) and the supported remedy is `bash scripts/db-down.sh --volumes`, which destroys all event data of the lab; changing a role password in place with the admin password is possible by hand and is not scripted. Never type a password into a command line, a note or a document, and never copy a log or a dump without searching it first (section 11 shows a check that prints no secret).

### 4.10 Container environment limits (T-10; 17 section 8 item 17)

The database password reaches the container through its ENVIRONMENT (`POSTGRES_PASSWORD` for the image, `CL_DB_PASSWORD` for the init script and the login check). A container environment is not secret storage: anyone who can use the Docker daemon on this machine (a member of the `docker` group, any process with access to the daemon socket, an administrator) can read both values with `docker inspect coinledger-w08-db`, and can `docker exec` into the container as the database superuser. The application role's password also stays in the container environment after initialisation, because `db-up.sh` uses it for its login check. The Docker daemon socket is root-equivalent on a Linux host and, on Docker Desktop, gives control of the virtual machine; nothing in this lab narrows it.

What `compose.yaml` does and does not do: it publishes the database port on `127.0.0.1` only, sets `restart: "no"` and a `mem_limit` of 512m and `shm_size` of 128m, mounts the init script read-only, names the project and the volume explicitly (so the scripts address only this stack: nothing prunes, removes or stops any other container, image, network or volume), and uses a health check that does not need a password. It does NOT drop Linux capabilities, set `read_only`, set `security_opt: no-new-privileges`, run as a non-default user, pin the image by digest (`postgres:16` is a tag; the file's comment says to pin by digest on the Mac after verifying), enable TLS in PostgreSQL, restrict `pg_hba.conf` beyond the image defaults, or encrypt the volume.

Residual risk: acceptable for a local laboratory with a single user and fictional data; wrong for production, where the secret would come from a secret manager or a short-lived credential (cloud IAM database authentication, a vault-issued role), the connection would use TLS with certificate verification, and the container (or managed service) would run with hardening and network policy ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

### 4.11 Database roles and privileges (T-11, T-13; jdbc mode)

The init script creates `coinledger_app` with `LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE` and a schema `coinledger` owned by it, then `REVOKE ALL ON DATABASE coinledger FROM PUBLIC` and `GRANT CONNECT ... TO coinledger_app`: nobody but the application role and the superuser can even connect, and the application can only work inside what it owns (the JDBC URL selects the schema with `currentSchema=coinledger`; whether any other schema is creatable depends on PostgreSQL 16 defaults, which no longer give `PUBLIC` the `CREATE` right on `public`: UNVERIFIED, verify on the Mac). The application creates its tables at start (`CREATE ... IF NOT EXISTS` from `coinledger-schema.sql`), so one role is at once migrator, event writer, projector writer, snapshot writer and reader, and it owns every table: it can `TRUNCATE` them (the lab reset does exactly that in one transaction while holding the append lock) and `UPDATE` or `DELETE` any event. A production design splits these roles (a migration role that owns the objects; a writer with `INSERT` and `SELECT` on `events` only; a projector role with write access to the view tables and the checkpoint only; a reader role with `SELECT` on the views) so that the process that serves HTTP cannot edit history even if it is compromised. That split is not built; the unique constraints and the adapter's insert-only code are the only protection of the log against the application's own bugs.

### 4.12 Integrity of derived data: snapshots and the read model (T-13; 17 section 8 items 10 and 19)

The log is the truth; everything else is derived and disposable. The two derived stores differ in what a wrong value costs:

- A wrong READ MODEL row answers a wrong `/balance` or `/history` but never decides anything: commands do not read it. `/lab/projection/corrupt` writes one on purpose; `/lab/reconcile` flags it (`projection balance ... differs from the replay balance`) and a rebuild heals it (`corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`, S08-07).
- A wrong SNAPSHOT is more dangerous: `WalletQueryService.currentState` starts from the snapshot's balance when its version is between 1 and the head, and the command handler DECIDES on that state. The load trusts the balance (`aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`): only a snapshot whose version is above the head or below 1 is ignored. So anybody who can write the snapshot store (the lab's `/lab/snapshot/corrupt`, or SQL on `snapshots`) can inflate a member's balance in the decision path: a `redeem` that a full replay would refuse (`insufficient_points`) is accepted, an event is appended whose points exceed the true balance, and the replay balance of the log then goes negative, which the invariant of the domain was supposed to forbid. The automatic snapshot writer builds the next snapshot from the state it just computed, which trusts an existing snapshot, so a corrupted one can be copied forward at the next interval (17 section 8 item 19); an explicit `POST /lab/snapshot/take` replays in full and heals it (`takeIgnoresAndReplacesACorruptedSnapshot`), and deleting the snapshot heals it too (S08-08).

Detection: `/lab/reconcile` replays every stream in full and compares the replay balance with the snapshot's balance at the snapshot's version (and with the projection); it is O(total events) per call and exists only with the lab flag on (17 section 8 item 13). Nothing validates a snapshot on load, nothing signs it, and nothing runs reconcile on a schedule. The consequence for a design review: the integrity of the "balance never negative" rule depends on the integrity of the snapshot store, so write access to snapshots deserves the same protection as write access to events (a separate role, a checksum or HMAC over `(member, version, balance)`, validation against a periodic full replay). Not built.

### 4.13 Availability: what a hostile or merely busy client can do (T-14)

| Weakness | Where | Effect | Bound |
|---|---|---|---|
| no rate limit, no quota, no authentication | whole API | anybody can append events without limit; storage only grows (memory: heap exhausted at hundreds of thousands of events, ESTIMATE in [11-PERFORMANCE.md](11-PERFORMANCE.md); jdbc: disk) and the 999999 member ids can all be created | none |
| unbounded reads | `GET /history` returns every entry of a member; `GET /members` lists every member | response size and time grow with the data | none (no pagination) |
| replays on request | `GET /wallet?asOfVersion=k` replays up to k events; with snapshots off a plain `/wallet` and every command replay the whole stream | CPU proportional to the stream length | `asOfVersion` at most 18 digits; snapshots on by default (every 5) |
| `GET /lab/reconcile` | O(total events) per call (flag on) | CPU and, in jdbc mode, 4 reads per member | lab only |
| `POST /lab/projection/rebuild` | holds the projector lock for the whole replay; `step`, `status`, `reset` wait | the read model stops advancing | lab only |
| hot stream | many writers on one member | after three lost rounds a command answers 409 `version_conflict`; wasted work is bounded by the retry (3 attempts) | bounded retry, no back-off |
| jdbc pool and append lock | a pool of at most 10 connections, `connectionTimeout` 3000 ms; appenders queue on one advisory lock while holding connections | with a slow commit and a few hundred concurrent requests a request can wait for a connection longer than 3 s and fail with 500 `internal_error` | see section 5.7 of [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| lab reset and pause | `POST /lab/reset` wipes the data; `POST /lab/projection/pause` freezes the read model | availability and integrity of everything | lab flag, Host check, header |
| a worker pass that throws | counted and swallowed, the loop keeps polling; the failure count is not exposed in the lab status (17 section 8 item 20) | a persistently failing projector looks like "stale" with no alarm | none |

Mitigations that exist: the 16 KiB body cap (at most 16 KiB plus one byte read), the bounded retry, `/lab/events` capped at the last 1000, `step` capped at 1000 events, the 3-second pool timeout, a bounded stop of the worker thread (2 s), the loopback binding, and the lab flag's default of off. Not built: rate limiting, per-caller quotas, pagination, request timeouts beyond the pool's, retention, an alarm on `lagEvents`.

### 4.14 Idempotency keys, replay and what they reveal (T-15; ADR-004)

A command id is the idempotency key: the same (member, command id) with the same type and points is a REPLAY (200 with `Idempotent-Replay: true`, the original body, nothing appended), and with a different type or points it is 409 `command_conflict`. Security-relevant properties, all read from `WalletCommandHandler` and the stores: the key is scoped per member (the same id on two members is two commands: `sameCommandIdOnTwoMembersIsTwoCommands`); a replay is judged BEFORE the version check and the domain rule, and answers the balance at the ORIGINAL version, not today's (`aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays`); a duplicate can never double-credit points (S08-03; the baseline credits twice, section 4.16). Disclosure: anybody who knows a member id and a command id can send the same command again and read the original answer (the version, the event id and the balance at that version), and a different payload under a known key answers 409, which confirms the key exists; command ids are chosen by clients and are not secrets, and `GET /lab/events` lists all of them. The key is NOT an authorisation token and must not be used as one. The dedupe key lives for ever in the event table (17 section 8 item 14): there is no retention window, so storage grows and an old key can never be reused. Residual risk: LOW in the lab (everything is readable anyway, section 4.1); in production the key would be scoped to an authenticated principal.

### 4.15 Transport: cleartext on loopback (T-18)

HTTP is cleartext on 127.0.0.1 (no TLS, no HSTS, no security headers: there is no Spring Security to add them, and the controllers return `application/json` only); the JDBC connection from the pool to PostgreSQL is cleartext on the loopback address (the URL has no `sslmode`; the password is still protected on the wire by the server's password authentication method, but the data is not encrypted, and which authentication method the `postgres:16` image uses for the pool's TCP connection is UNVERIFIED, verify on the Mac). On a single-user machine the loopback interface is not observable by other users, which is why this is acceptable here; on any other network it would not be. The Docker virtual machine boundary between the Mac and the container is a software boundary, not a network one. A real deployment would use TLS for HTTP and for the database connection with certificate verification (`sslmode=verify-full`).

### 4.16 Differences between the two apps that matter to security (T-20)

| Aspect | Event-sourced app | CRUD baseline | Security reading |
|---|---|---|---|
| lab flag enforcement | the controller exists only with the flag (`@ConditionalOnProperty`) AND the filter answers 404 first | the controller always exists; only the filter keeps `/lab` unreachable when the flag is off | one layer instead of two; the filter's normalising `isLabPath` is the whole defence there (UNVERIFIED against every routing form: verify on the Mac with encoded and dotted paths) |
| `StartupChecks` mechanism | `BeanFactoryPostProcessor`: before any bean exists | `InitializingBean`: enough with one adapter | both refuse unsafe configuration; only the first guarantees the refusal message precedes wiring errors |
| secrets | the database password in jdbc mode | none: memory only, no driver on the class path | the baseline's attack surface has no credentials to protect |
| duplicate command | replay, one event | credits twice (`flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`) | a client retry after a timeout changes the balance twice: an integrity weakness, not only a missing feature |
| stale writer | `409 version_conflict` | accepted (`flaw2AStaleOrFutureExpectedVersionIsAccepted`) | a lost-update style business error is possible between clients, though the memory baseline's `synchronized` avoids a data race (`flaw5ParallelEarnsLoseNoUpdate...`) |
| history | append-only by code; derived views rebuildable | mutable: `/lab/edit-transaction` rewrites a row without touching the balance (`flaw3...`) | "fix it in the database" is an integrity and repudiation risk; the baseline can detect the drift (`/lab/consistency`) but not which side is right |
| time travel | any past balance | none (501 `not_supported`) | no way to answer "what was the balance when the dispute started" |
| lab surface | many mutating endpoints (corrupt, inject, append legacy, reset) | three (`reset`, `edit-transaction`, `consistency`) | a larger lab surface when the flag is on |

The shared contract suites compare status codes and `error` strings, so none of the differences above is covered by the contract; they are pinned by `CrudFlawTest` (10 tests), the event-sourced behaviour tests and the scenarios S08-03, S08-04 and S08-07.

## 5. Controls table: where each control lives and which test covers it

| Control | Where | Tests that cover it (PREDICTED to pass, none executed) |
|---|---|---|
| lab flag, Host check, lab header, in that order | `web.LabGuard`, `web.LabGuardFilter`, `web.LabController` condition; baseline copies | `LabGuardPlainTest` (7 in each app), `EventSourcedLabOffTest` (5), `CrudLabOffTest` (4), `EventSourcedBehaviourTest.labPostNeedsTheLabHeaderAndLabGetDoesNot`, S08-02, S08-12 |
| loopback binding and refusal of unsafe configuration | `config.StartupChecks`, `application.properties`, `start.sh`, `compose.yaml` | `StartupChecksPlainTest` (11 event-sourced, 2 baseline), S08-12 |
| strict JSON, media type, size cap, id and reason patterns | `web.ApiJson`, `CommandController.parse`, `QueryController`, `LabController` | `ApiJsonPlainTest` (13), the validation tests of `LedgerContract` (both apps), S08-02 |
| contract error body, generic 500 | `web.ApiExceptionHandler`, `ApiJson.error` | `ApiExceptionHandlerPlainTest` (6), the 404, 405 and error-shape tests of `LedgerContract`, S08-02 |
| SQL parameter binding, narrowing of ids | the four jdbc adapters, `WalletRules` | `JdbcEventStoreAdapterTest` (11, gated), `WalletRulesPlainTest` (16); the binding itself is a code-reading finding, not a test |
| password: environment only, hidden, never echoed | `start.sh`, `db-up.sh`, init script, `CoinLedgerProperties.Db`, `StartupChecks`, `JdbcSupport` | S08-12 (process list and log assertions), `StartupChecksPlainTest`, `JdbcEventStoreAdapterTest.aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage` |
| unique constraints as the last line of defence | `coinledger-schema.sql`, `JdbcEventStore` | `theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence`, `concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict`, `concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates` (all gated), `EventSourcedJdbcBehaviourTest` (5, gated), S08-10 |
| idempotent commands and version checks | `WalletCommandHandler`, `EventStore.append` | `WalletCommandHandlerPlainTest` (31), `EventSourcingContract` duplicate and version tests, S08-03, S08-04 |
| snapshots never a source of truth (reconcile detects, delete heals) | `WalletQueryService`, `SnapshotService`, `ReconciliationService` | `WalletQueryServicePlainTest`, `SnapshotServicePlainTest`, `ReconciliationServicePlainTest`, S08-08; NO test proves that a corrupted snapshot is refused at load: it is trusted (section 4.12) |
| layer rule (domain pure, adapters isolated) | source layout | `DependencyRulePlainTest` (15): a maintainability control, not a security one |

## 6. Abuse cases: what an attacker (or a careless user) tries and what happens

Each case is written so that you can replay it on the Mac. Every outcome is PREDICTED from the code and the tests; none was executed.

| ID | Abuse | Steps (shape only, no secrets involved) | Expected result | Residual |
|---|---|---|---|---|
| AB-01 | Call a lab endpoint with the flag off | `POST /lab/reset` on a default start | 404 with the contract body, before any other check; the controller bean does not even exist in the event-sourced app | none |
| AB-02 | Call a lab endpoint with the flag on, from a foreign Host | send `Host: evil.example` to `/lab/reset` | 403 `forbidden_host` | none for this check |
| AB-03 | Call a lab POST without the header | flag on, correct Host, no `X-CoinLedger-Lab: 1` | 400 | the header is a speed bump against a cross-site form, not an authentication |
| AB-04 | Cross-site page posts to `/api/v1` | a browser page on another origin sends a simple form POST | the media type must be `application/json` and the body a JSON object: a simple form post is 415; a JSON post needs a CORS preflight that the app never answers (no CORS configuration) | an attacker with a non-browser client is not stopped (no authentication, section 4.1) |
| AB-05 | DNS rebinding | a hostile site rebinds its name to 127.0.0.1 and calls `/api/v1` | NOT stopped on `/api`: the Host check exists only for `/lab`; the read endpoints would answer | accepted for a lab; decision D-02 |
| AB-06 | Oversized or malformed body | 16 KiB plus one byte, duplicate keys, unknown property, wrong type, `1.0` for an integer, a string for a number, trailing garbage | 400 `invalid_request` with a fixed message; no stack trace | the message names a client-chosen property for the unknown case |
| AB-07 | Huge or hostile path and query | `members/%00`, 18-digit `asOfVersion`, 19-digit, negative, `0`, repeated parameter | 400 or 404 with the contract body; a malformed `asOfVersion` is 400 and one above the head is 404 `version_not_found` | Tomcat-level protocol errors might not use the contract body (UNVERIFIED) |
| AB-08 | SQL injection through ids, reasons or command ids | `'; DROP TABLE events; --` as a reason | the reason pattern refuses it with 400 before any store call; ids are narrowed to integers; every statement binds parameters | none expected; code-reading finding |
| AB-09 | Replay an old command | resend a captured `POST` with the same command id | 200 with `Idempotent-Replay: true`, no new event; a changed amount is 409 `command_conflict` | the original answer is disclosed (section 4.14) |
| AB-10 | Race two clients on one member | two redeems with the same `expectedVersion` | exactly one succeeds, the other is 409 `version_conflict` (after at most three attempts) | the loser must re-read and decide again |
| AB-11 | Inflate a balance through the snapshot | `POST /lab/snapshot/corrupt` (flag on) then redeem more than the real balance | the redeem is accepted, which a full replay would refuse | the load trusts the snapshot (section 4.12); heal with `snapshot/take` or reconcile plus delete |
| AB-12 | Edit history in the baseline | `POST /lab/edit-transaction` in the CRUD app (flag on) | history changes, the balance does not; `/lab/consistency` shows drift | designed flaw |
| AB-13 | Expose the app on the network | `--bind 0.0.0.0` or `server.address=0.0.0.0` | refused at start by `StartupChecks`, and the message names the property | a reverse proxy or a port forward outside the app defeats this; not detectable |
| AB-14 | Pass a password in the JDBC URL | URL with user info or a `password=` parameter | refused at start; the message does not echo the URL value | none |
| AB-15 | Read the password from the process list | `ps` on the JVM | no password in the argument list (S08-12); the environment is another matter (section 4.9) | same-user `ps eww`, heap dump, JFR |
| AB-16 | Flood the API | thousands of appends | accepted: no rate limit; storage grows | section 4.13 |
| AB-17 | Erase a person's data | request deletion of a member | impossible by design: events are immutable; the lab reset wipes everything | decision D-03 |
| AB-18 | Log forging | a reason containing a newline and a fake log line | the reason pattern refuses control characters; ids are integers; the access log is off by default, so no request value is logged | other loggers are not audited here |

## 7. Supply chain and build

| Item | Fact | Risk and status |
|---|---|---|
| Parent POM | `spring-boot-starter-parent` 4.0.0 | UNVERIFIED: this generation environment has no network and never resolved it. The version, its Jackson 3 packaging and the starter names must be confirmed on the Mac before trusting any claim about behaviour (the brief says so) |
| Direct dependencies | starters `webmvc`, `jdbc`, `actuator` (in the event-sourced app; baseline lists fewer), `test`; the PostgreSQL driver at runtime; HikariCP arrives through the JDBC starter | no unused framework: no security starter, no data-JPA, no Kafka. Fewer dependencies means a smaller attack surface and no authentication framework either |
| Test-only sharing | `build-helper-maven-plugin` 3.6.0 adds `../../contract/src/test/java` as a test source folder to both apps | a plugin runs at build time with the developer's rights; its version is pinned, its integrity is not verified |
| Build tool | no Maven wrapper is generated; `scripts/*.sh` use the `mvn` on the PATH | the user's Maven installation and settings are trusted; nothing pins a Maven version |
| Dependency integrity | no lock file, no checksum verification beyond Maven Central's defaults, no SBOM, no vulnerability scan, no signed artefacts | residual; a real pipeline would add a dependency check, an SBOM, a pinned and verified Maven distribution and a private mirror |
| Container image | `postgres:16` by tag | a tag moves; pin by digest after verifying on the Mac (the compose file says so) |
| Scripts | pure `bash` (3.2-compatible, no associative arrays), no `curl | sh`, no download, no `sudo` | nothing fetches code at run time except Maven and Docker as the user already uses them |
| Secrets in the repository | none: `env.example` has no secret; `.gitignore` lists `.run/` and `.env` | a `git add -f` could still commit a generated file; a pre-commit secret scan would catch it (not built) |
| Generated documents | static text; the performance document's helpers and this document's checks run only on the user's request | read each command before running it; none of them deletes anything outside the project, and none prints a secret |

## 8. Decisions and options (safest default first)

The organisation rule for uncertain security decisions is: present two or three options, label the safest default, explain the trade-off, and proceed with the safest path unless the user approves a riskier one. The generated lab proceeds with the option marked DEFAULT in each row; changing it needs your explicit approval.

### D-01 Authentication and authorisation

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | none, loopback only, flag-gated lab, fictional data (as built) | simplest, nothing to configure or leak; unusable on any shared network; every caller is every member |
| B | a static API token read from an environment variable, checked by a filter on `/api` and `/lab` | cheap; a shared secret with the same handling problems as the database password (section 4.9); no per-member identity |
| C | Spring Security with a resource server (JWT from an identity provider) and per-member authorisation (`sub` must equal the member) | the realistic design; needs an identity provider, key rotation and tests; closes T-01, T-15 and T-16 properly |

Choose A for this lab. Choose C for anything real. B is only a stop-gap and is the riskiest of the three to treat as "done".

### D-02 Host check on `/api`

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | check Host only on `/lab` (as built) | no change to the contract suites; DNS rebinding can read or write `/api` through a browser |
| B | apply the same Host allow-list to `/api` | closes rebinding for browsers; `LedgerContract` and the scenarios use `localhost`/`127.0.0.1`, so they keep working, but any proxy or a custom Host header breaks |
| C | B plus a required custom header on every state-changing request | strongest browser defence without authentication; changes the contract for every client |

The default stays A because B and C change the shared contract that both apps must satisfy; they are one-line changes in a filter plus contract tests if you choose them.

### D-03 Erasure of personal data (item 6)

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | no personal data: members are numbers, reasons are a restricted pattern, the lab is fictional | nothing to erase; the design stays honest about immutability |
| B | crypto-shredding: store personal fields encrypted with a per-member key held outside the log and delete the key on request | keeps the log immutable and makes the data unreadable; needs key management, and the read model and snapshots must not hold clear copies |
| C | a rewrite that deletes events | breaks the version chain, the unique constraints, the replay equality and every snapshot and projection built on it |

Never put personal data into the event payload of this lab unless option B is built first.

### D-04 Database secret handling

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | generated 48-hex passwords in `.run/` (mode 600), environment-only transport (as built) | no secret in any committed file or command line; same-user readable; no rotation |
| B | passwords from the macOS Keychain or a password manager, read by the script at run time | the value is not on disk in clear; needs the user's tool and a prompt; not portable to Linux CI |
| C | a secrets manager or short-lived credentials (cloud IAM, vault) with TLS to the database | the production answer; needs infrastructure ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)) |

### D-05 Database roles

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | one application role that owns the schema (as built) | one role to manage; the HTTP process can edit or truncate the log (section 4.11) |
| B | a migrator role plus a runtime role with only the privileges the code uses | the app cannot alter structure; still can update or delete events if granted write on `events` |
| C | B plus an INSERT and SELECT only writer for `events`, a projector role and a read-only reader role | enforces immutability in the database; needs separate pools, a more elaborate init script and a `reset` that runs under the migrator role |

### D-06 Enforcing immutability in the database

| Option | What it is | Trade-off |
|---|---|---|
| A (DEFAULT) | by code only: the adapter never issues `UPDATE` or `DELETE` on events (as built) | nothing to maintain; a bug, a script or a DBA can still rewrite history |
| B | revoke `UPDATE` and `DELETE` on `events` from the runtime role (needs D-05 B or C) | blocks accidental edits; the owner can still do anything |
| C | B plus a trigger that raises on `UPDATE` or `DELETE`, plus a hash chain (each event stores the hash of the previous one) | tamper-evident; needs a hash design, a verification job and a plan for the legacy v1 events |

## 9. Mapping to the open items of brief section 8 (items 1 to 27)

Only items with a security reading are listed with the control that addresses them; the remaining items are design or performance matters covered in [11-PERFORMANCE.md](11-PERFORMANCE.md) and in the ADRs.

| Item | Subject (short) | Security reading | Section |
|---|---|---|---|
| 5 | no authentication | accepted for a lab; D-01 | 4.1 |
| 6 | erasure versus immutability | design conflict; D-03 | 4.8 |
| 10 | snapshot trusted on load | integrity risk | 4.12 |
| 12 | cleartext, no TLS | accepted on loopback | 4.15 |
| 13 | reconcile is O(E) | availability, lab only | 4.13 |
| 14 | idempotency key lives for ever | disclosure and storage growth | 4.14 |
| 15 | member creation unbounded | availability | 4.13 |
| 17 | container environment shows the password | residual risk | 4.10 |
| 19 | snapshot copied forward | integrity risk | 4.12 |
| 20 | projector failures not exposed | no alarm | 4.13 |
| 26 | crud lab surface protected by the filter only | one layer | 4.2, 4.16 |

The numbering above follows the brief as the author of this document read it. If another document uses a different subject for one of these item numbers, the number in the brief wins and this table must be corrected.

## 10. What the tests prove and what they do not

Counts below are the counts the generation brief and the test sources give (243 plain tests and 30 gated tests in the event-sourced app, 48 tests in the baseline of which 34 are plain; `LedgerContract` 43 and `EventSourcingContract` 32 run inside the apps). NOTHING was compiled or executed, so every "proves" below means "is designed to prove, once it runs and passes on the Mac".

| Property | Proven (once run) by | NOT proven |
|---|---|---|
| Lab flag order: 404 then 403 then 400 | `LabGuardPlainTest`, `EventSourcedLabOffTest`, `CrudLabOffTest`, S08-02 | every routing form of a lab path in the baseline (encoded slashes, dot segments, trailing slash variants) beyond the cases written |
| Refusal of unsafe configuration | `StartupChecksPlainTest`, S08-12 (ten refusals, four assertions each) | the configuration forms that Spring can express in ways nobody listed (for example a relaxed-binding name for the address property in an environment variable) beyond the ones tested |
| Strict JSON and size cap | `ApiJsonPlainTest`, contract validation tests | chunked bodies with a lying length, slow clients, protocol-level malformed requests |
| No secret echoed | S08-12 assertions, `StartupChecksPlainTest`, the adapter's connection-failure test | the output of Spring or Hikari when the connection or the authentication fails at runtime; heap dumps, JFR files and thread dumps; container logs after an operator error |
| Idempotent replay and version check | handler tests, contract tests, S08-03, S08-04, the gated concurrency tests | behaviour under a real multi-process deployment with several instances (the advisory lock and unique constraints are designed for it, never tested with two JVMs) |
| Event-store constraints | gated adapter tests, S08-10 | a database whose privileges were changed by hand; a different PostgreSQL version than 16 |
| Derived-data integrity | reconcile and snapshot tests, S08-07, S08-08 | that a corrupted snapshot is refused (it is trusted: the test documents that) |
| CRUD flaws exist | `CrudFlawTest` (10) | that no other flaw exists |
| Layering | `DependencyRulePlainTest` | any runtime property |
| Authentication, authorisation, rate limiting, TLS | nothing: not built | everything |

Penetration testing, fuzzing, dependency scanning, static analysis and a threat-model review by a second person were not done.

## 11. Verification commands (verify on the Mac; none were executed here)

Run these from the week folder, one at a time, after a normal start in jdbc mode. Each prints either nothing secret or only a count. Replace nothing with a password; the files are read by the commands themselves.

1. The password must not appear in the application log or the process list line. `grep -qF -f .run/db-password .run/eventsourced.log` exits 0 when a match exists (a leak) and 1 when none exists; it prints nothing. The same check on the process list: `ps -o args= -p "$(cat .run/eventsourced.pid)" | grep -qF -f .run/db-password` (`start.sh` records `.run/NAME.pid` and `.run/NAME.log`, where NAME is the app name used by the scripts; a leak exits 0). Expected exit code in both cases: 1.
2. File modes. `stat -f '%Lp' .run/db-password .run/db-admin-password` on macOS prints `600` twice; `stat -f '%Lp' .run` prints `700`. (On Linux the flag is `stat -c '%a'`.)
3. Container environment exposure (count only, no value printed). `docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' coinledger-w08-db | grep -c '^CL_DB'` prints a count of the variables that start with `CL_DB` in the container environment; it documents the residual risk of section 4.10 (a non-zero count is the expected, accepted result). Do not remove `grep -c`.
4. Published port. `docker port coinledger-w08-db` must show `127.0.0.1:20805` and nothing on `0.0.0.0`.
5. Listening socket of the application. `lsof -nP -iTCP:20801 -sTCP:LISTEN` (and 20802 for the baseline) must show `127.0.0.1:20801`, not `*:20801`.
6. Role privileges. Through the `dbsql` pattern of [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 (the password stays inside the container), run `SELECT rolname, rolsuper, rolcreatedb, rolcreaterole FROM pg_roles WHERE rolname = 'coinledger_app'` and expect `f`, `f`, `f` for the three flags; then `SELECT has_database_privilege('public', 'coinledger', 'CONNECT')` is expected `f` for a role other than the application role and the superuser (check with a role that exists: the test is about the `PUBLIC` pseudo-role, so use `SELECT datacl FROM pg_database WHERE datname = 'coinledger'` and read that `PUBLIC` has no entry).
7. Lab guard from outside. With the flag off: `curl -s -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20801/lab/reset` must print `404`. With the flag on and a foreign Host: `curl -s -o /dev/null -w '%{http_code}\n' -H 'Host: evil.example' -X POST http://127.0.0.1:20801/lab/reset` must print `403`. Without the header on the allowed Host it must print `400`. (Run the last two only on a start with the lab flag on and a disposable dataset: a request with the header would reset it.)
8. Encoded and dotted lab paths in the baseline with the flag off: for each of `//lab/reset`, `/lab/../lab/reset`, `/%6cab/reset` and `/lab/reset/` send a POST to port 20802 and expect 404 or 405 with no data change; record the actual codes. This is the UNVERIFIED point of section 4.16.
9. Error bodies. `curl -s -X POST -H 'Content-Type: application/json' --data '{' http://127.0.0.1:20801/api/v1/members/1/earn` must return a short contract body with no stack trace and no class name. Record the actual text.
10. Dependency freshness. `mvn -q dependency:tree` in each app, then check the Spring Boot 4.0.0 line, the PostgreSQL driver and the HikariCP version against the vendors' advisories. This needs the network and is the only step that does.

If any of items 1 to 9 differs from the expected result, record it in the errata, not in the document text.

## 12. What is NOT built, and what a real deployment would add

| Area | Not built here | A real deployment would add |
|---|---|---|
| identity | no authentication, no authorisation, no per-member isolation | OIDC with short-lived tokens, per-member authorisation, an audit identity on every event |
| transport | no TLS, no HSTS, no security headers | TLS everywhere with verified certificates, mTLS or private networking between services, response security headers at the edge |
| secrets | files in `.run/`, container environment | a secrets manager or workload identity, rotation, no secret in the environment |
| database | one owning role, `postgres:16` by tag, no TLS, no backups, no encryption at rest | role split (D-05), revoked update and delete (D-06), TLS with `verify-full`, backups with tested restore, encrypted volumes, a pinned image digest |
| log integrity | immutability by convention | a hash chain or an append-only store, anchored outside the database, with a verification job |
| personal data | none stored | classification, crypto-shredding (D-03), retention rules, a documented lawful basis |
| abuse control | none | rate limits and quotas at the edge and per principal, pagination, request timeouts, body limits at the proxy, a web application firewall |
| monitoring | counters in the lab status only | metrics and alerts for lag, projector failures, 409 and 5xx rates, pool saturation and snapshot mismatches (see section 7 of [11-PERFORMANCE.md](11-PERFORMANCE.md)); audit logs shipped to a store the application cannot write to |
| build and supply chain | pinned parent and plugin versions only | dependency scanning, SBOM, signed and reproducible builds, a verified Maven distribution, image scanning |
| process | single author, nothing executed | threat-model review by a second person, penetration test, a security regression suite in CI, an incident and key-compromise runbook |
| derived data | snapshot trusted on load | checksum or HMAC on snapshots, a scheduled reconcile, alerting on the first mismatch |

Read this table as the honest list of what stands between this laboratory and a service you would put real members on. Closing the gaps in the top rows first (identity, transport, secrets) changes the risk the most.
