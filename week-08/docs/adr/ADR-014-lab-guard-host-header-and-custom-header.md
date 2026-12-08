# ADR-014: The lab is off by default and, when on, guarded by a Host check and a custom header (a secure default, not authentication); in Week 08 the lab can rewrite the ledger

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-17 (the lab guard and loopback rules hold) is open (UNVERIFIED). Behaviour of Tomcat 11, the Servlet 6.1 request methods and Spring Boot 4.0.0 filters and default `OPTIONS` handling is UNVERIFIED (C-01): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 5, 21 and 26 (OPEN).
- Related: [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context and threat

The Week 07 review found that a loopback lab with only an on/off flag can be reached by a browser. Week 08 inherits the guard and has more to lose, because its lab endpoints do things the business API refuses to do:

- `POST /lab/reset` clears the EVENT STORE (the source of truth), the snapshots, the read model and the checkpoint; in jdbc mode it `TRUNCATE`s the real tables and restarts the position sequence.
- `POST /lab/append-legacy` writes events in the OLD schema straight into a member's stream (subject to the version check and the balance invariant, but outside the command rules and with the reason `LEGACY`).
- `POST /lab/projection/corrupt` and `POST /lab/snapshot/corrupt` falsify derived data on purpose; `projection/pause`, `inject`, `step` and `rebuild` change what readers see; `GET /lab/events` shows raw payloads.

There is still no token, so there is no credential to protect them with, and a loopback bind alone is not enough:

1. Simple cross-origin POST. A page the developer happens to open can submit a form or a no-cors `fetch` with an empty body to `http://127.0.0.1:20801/lab/reset`. A POST with a simple content type and no custom header is not preflighted, so the browser sends it and the server executes it; the attacker cannot read the answer, but the ledger is gone.
2. DNS rebinding. A page on `evil.example` whose name is re-pointed to `127.0.0.1` becomes same-origin with the lab, so it can send AND read (for instance the raw event payloads). Its requests carry `Host: evil.example:20801`.

### Functional requirements (brief sections 1 and 3.3)

- Lab endpoints work only with `coinledger.lab.enabled=true` (default false). With the flag off EVERY `/lab/**` request, any method, answers 404 `not_found`.
- With the flag on, every `/lab/**` request needs a `Host` equal to `127.0.0.1:<port>` or `localhost:<port>` (else 403 `forbidden_host`) and every POST needs the header `X-CoinLedger-Lab: 1` (else 400 `lab_header_required`). The order is fixed: flag, then Host, then header; the guard runs before any other lab logic.
- The error body is the contract body `{"status":403,"error":"forbidden_host","message":"..."}`, exactly three fields in that order. Lab POST bodies are empty (parameters are query parameters). No CORS configuration exists anywhere.

### Constraints

- Org-level rule: no secrets, no disabling of security controls to make something work, secure defaults over convenience. A per-run token would add a secret to store, pass and keep out of logs; the only secret of this week is the generated database password and it must not be joined by another.
- The guard logic must be testable without a servlet container (`*PlainTest`).
- Both apps carry the same lab rules because they are independent builds with no shared code.

## Alternatives considered

The safest default among the options that need no extra secret is marked. Trade-off stated: the chosen option costs one extra header per scripted POST (`scripts/lib.sh` adds it) and keeps the lab usable from `curl` without secret handling.

| Option | Viable? | Security posture and cost |
|---|---|---|
| A. Flag off by default and checked first (404), Host allow-list, custom header on POST, no CORS (chosen, SAFEST DEFAULT without a new secret) | Yes | Defeats attack 1 (the custom header forces a preflight that nothing answers) and attack 2 (a rebound name carries another `Host`). A hidden lab does not reveal that a guard exists. Cost: the header on every scripted POST. Not authentication. |
| B. Flag only | Yes | Cheap, and exactly what the review found insufficient: when the flag is on, attacks 1 and 2 work, and here that means a wiped ledger. |
| C. Per-run bearer token in `.run/` | Yes | Real authentication for local scripts; a secret lifecycle (permissions, never on a command line, never in logs) next to the database password; the safest NEXT step if the lab leaves one developer's machine. |
| D. A CORS allow-list | Yes | Adds a configuration surface whose mistakes (a wildcard) re-open attack 1; no CORS at all is stricter. |
| E. Spring Security (CSRF and basic authentication) | Yes | The production answer for real endpoints; a large dependency and a credential for a loopback lab; out of scope. |
| F. A separate management port for `/lab/**` | Yes | Good separation; needs a second connector and still needs the Host check against rebinding. |
| G. Refuse `lab/reset` when storage is `jdbc` | Yes | Would protect a database that holds data someone cares about; but S08-10 uses reset on purpose to prove the position restart. Not built; mitigated by the loopback-only database and the separate lab volume. |
| H. Trust the loopback bind alone | No | Browsers reach loopback; attacks 1 and 2 are about exactly that. |

## Decision

Option A, implemented twice with identical rules (`eventsourced` and `crud`; the two `LabGuard` classes differ only in comments).

### The decision logic (pure, testable)

`LabGuard.check(labEnabled, method, hostHeader, localPort, labHeader)` returns the first refusal or nothing:

1. `!labEnabled` gives 404 `not_found` for every method, before looking at Host or header. A hidden lab and a guarded lab cannot be told apart by a probe.
2. Host: `hostHeader.equals("127.0.0.1:" + localPort)` or `equalsIgnoreCase("localhost:" + localPort)`. The port is `request.getLocalPort()`, the port of the CONNECTION, never a header value. A missing header, an IPv6 literal, a name without a port or a wrong port is 403 `forbidden_host`.
3. `POST` and a header value that is not exactly `1` gives 400 `lab_header_required` (`X-CoinLedger-Lab: 0` is refused). GET needs no header: the lab GETs (`info`, `events`, `projection/status`, `snapshot`, `reconcile`) change nothing.

### Where it runs

- A servlet `OncePerRequestFilter` at order `HIGHEST_PRECEDENCE + 20` (`LabGuardFilter`) in front of every lab request. It writes the refusal itself in the contract body, so it runs before any controller, parameter binding or exception handler, and also covers lab paths no controller maps (with the flag on, `GET /lab/nothing` passes the guard and ends as 404 `not_found`).
- Deciding whether a request is a lab request is part of the defence: `isLabPath` works on the raw request URI and errs on the side of matching (path parameters `;x=y`, percent-encoding, repeated slashes, dot segments and letter case are normalised; an undecodable URI counts as a lab path). All of it is UNVERIFIED against Tomcat 11 (C-17).
- The two apps differ in one respect, by reading: in `eventsourced` the lab controller is created only when the property string is `true` (`@ConditionalOnProperty`) while the filter reads the flag through the Boolean binder, so an unusual value such as `yes` leaves the controller absent and the guard passing, and every lab path answers 404 (item 26); the `crud` lab controller is always created and the filter alone decides.

### Related secure defaults of the same decision

`server.address=127.0.0.1` is enforced by `StartupChecks` in both apps (any other value, or none, refuses to start and names the property, never the value); the database URL is accepted only as a loopback `jdbc:postgresql` URL with no user info; actuator exposes `health` only with details hidden; the database port is published on `127.0.0.1` only; the database password exists only as the environment variable `CL_DB_PASSWORD` and `.run/` files with mode 600.

### Worked examples (S08-02 and S08-12)

1. Hostile page, simple POST. A form posts to `/lab/reset` without the header: 400 `lab_header_required`; with `X-CoinLedger-Lab: 0` the same; nothing changes. A script that adds the right header cannot do so cross-origin without a preflight, and no endpoint answers one.
2. Rebinding. `GET /lab/info` with `Host: evil.example:20801` or `Host: 127.0.0.1:1`: 403 `forbidden_host`; the same Host on a POST WITH the right header is still 403 because Host is judged first.
3. Hidden lab. With the flag off, `GET /lab/info` with a hostile Host is 404 `not_found`, not 403: nothing reveals that a guard exists; `/actuator/health` still answers 200.
4. Legitimate use. `GET /lab/info` through `Host: localhost:20801` answers 200 and names the application; `POST /lab/reset` with the header answers 200 `{"status":"reset"}`; with the flag on `GET /lab/nothing` and `POST /lab/nothing` (with the header) are 404 `not_found`.

## Consequences

### Positive

- Both browser attacks are raised above "visit a web page" without a new secret, a dependency or a CORS surface.
- A pure function with a test per branch; the filter only reads the request.
- The same observable guard on both apps, proven by a parity check in S08-02 and each app's own tests.
- Safe by default: lab off means nothing to attack; address pinned to loopback means nothing to reach from the network.

### Negative

- It is NOT authentication: any local process and any local user can send the right Host and header, and the business endpoints are unauthenticated and not Host-checked (item 5): any local process can write events through the normal API, and a page that rebinds a name to loopback could reach `POST /api/v1/members/M1/earn` (it needs `Content-Type: application/json`, which is not a simple type, so a plain cross-origin POST is preflighted and blocked, but rebinding makes the page same-origin). The guard protects the destructive lab, not the ledger API.
- `reset` pauses the projector and clears the stores inside one projector critical section but does not block concurrent commands: a command racing a reset may land on either side (item 21); the lab is for one operator.
- In jdbc mode a reset empties real tables; the protection is the loopback database and the throw-away lab volume, not the guard.
- Two copies of the same logic can drift; only the tests and S08-02 keep them aligned. An unusual flag value gives a lab that is on for the filter and absent for the controller (item 26).
- Protocol-level errors that never reach a filter or controller are answered by Boot's error handling in Boot's shape (UNVERIFIED, C-01).
- A tool that cannot set `Host` (the JDK `HttpClient` treats it as restricted) cannot send the hostile-Host negative cases; the scenarios send them with `curl -H 'Host: ...'` (`http_call`), while the Java contract suites only send the default `127.0.0.1:<port>` Host, which the guard accepts.

## PREDICTED effects

All PREDICTED; there is no performance claim (the guard is a string comparison per lab request, off the business path). The measurement table is BLANK.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Attack 1 (simple cross-origin POST) | Refused with 400, ledger unchanged | the guard accepts a POST without the header |
| Attack 2 (rebound name) | Refused with 403 | the guard reads the Host from a different place or the filter runs after the controller |
| Lab-off probe | 404 for every method and path under `/lab` | any 403 or 400 appears with the flag off |

| Probe | Expected | Observed | Result |
|---|---|---|---|
| (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Decision logic, event-sourced app (7 tests): `labPathsAreRecognisedAlsoWhenDisguised`, `hostMustBeALoopbackNameWithTheConnectionPort`, `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck`, `postNeedsTheLabHeaderWithTheExactValueOne`, `getNeedsNoHeaderAndPassesOnAGoodHost`, `rejectionBodyIsTheContractErrorBody`; the CRUD app has its own class (7 tests) | [LabGuardPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/web/LabGuardPlainTest.java), [crud LabGuardPlainTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/web/LabGuardPlainTest.java) | C-17, C-18 |
| Flag off on the real stack (5 and 4 tests): `everyLabPostAnswers404EvenWithTheLabHeader`, `labPostWithoutTheHeaderIsAPlain404BecauseTheFlagIsCheckedBeforeTheGuard`, `theBusinessApiAndTheHealthEndpointStillWorkWithTheLabOff` | [EventSourcedLabOffTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedLabOffTest.java), [CrudLabOffTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudLabOffTest.java) | C-17 |
| Guard on the real stack: `labPostNeedsTheLabHeaderAndLabGetDoesNot`; contract `labInfoOfTheEventSourcedAppAndTheShapeOfWrongLabRequests`, `labResetClearsEverythingAndLetsEarlierCommandIdsBeUsedAgain` | [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java) | C-05, C-17 |
| Startup pin of the bind address (event-sourced app: 11 tests, which also cover storage, projection, snapshot values and the database URL; CRUD app: 2 tests) | [StartupChecksPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/config/StartupChecksPlainTest.java), [crud StartupChecksPlainTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/config/StartupChecksPlainTest.java) | C-17 |
| Scenario S08-02: per app 7 refused lab requests (3 assertions each) and the accepted ones, plus 2 parity assertions (284 assertions in all); S08-12: 8 assertions with the lab off, 11 with the guard on, no CORS header, no password in `ps` or in the log | [S08-02](../../scenarios/S08-02.sh), [S08-12](../../scenarios/S08-12.sh) | C-17 |

What would make the prediction wrong: HTTP 200 for the `Host: evil.example` request (the guard is missing or reads the wrong header), 403 instead of 404 with the lab off (the guard runs before the flag), a lab path in an encoded spelling that reaches the controller without the guard (the path test misses a normalisation), or an `OPTIONS` answer that carries CORS headers. The hypotheses are in the headers of S08-02 and S08-12.

## Reversibility

HIGH. The guard is one pure class and one filter per app; tightening it (a token, option C) or replacing it (Spring Security) changes the filter and the scripts' headers, not the lab endpoints or the contract.

## Migration trigger

Reconsider when the lab is reachable by anyone other than one developer on one machine (add per-run authentication with the secret kept out of command lines and logs, and a separate management port), when a non-lab endpoint becomes sensitive (apply a Host allow-list to the whole app and real authentication to the business endpoints: item 5), when the lab is pointed at a database that holds data that matters (refuse reset in jdbc mode, option G), or when the two copies diverge (extract the guard into a tiny shared library with its own contract test, accepting the coupling the two independent builds avoid).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md)
- Source: [LabGuard](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuard.java), [LabGuardFilter](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuardFilter.java), [LabController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java), [crud LabGuard](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuard.java), [crud LabGuardFilter](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LabGuardFilter.java), [crud LabController](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LabController.java), [StartupChecks](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/StartupChecks.java), [env.example](../../env.example)
- Known limitations: 17 section 8 [item 5](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md), [item 26](../17-VERIFICATION.md)
