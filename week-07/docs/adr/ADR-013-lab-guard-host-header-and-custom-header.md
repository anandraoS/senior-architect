# ADR-013: The lab is off by default and, when on, guarded by a Host check and a custom header (a secure default, not authentication)

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-16 (lab guard and loopback rules) is open (UNVERIFIED). Behaviour of Tomcat 11, the Servlet 6.1 request methods and Spring Boot 4.0.0 filters and default `OPTIONS` handling is UNVERIFIED (C-01): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 5 and 26 (OPEN).
- Related: [ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context and threat

Each OrderTown app has lab endpoints that can destroy the shop state (`POST /lab/reset`), break it on purpose (`POST /lab/fail`) and replay events (`POST /lab/redeliver`, `/lab/redeliver-failed`); the fulfilment service has `POST /lab/mode`. There is no database and no token in this week, so there is no credential to protect them with. A loopback bind alone is not enough: a browser on the same machine can reach `127.0.0.1`, and two web attacks need no credential at all.

1. Simple cross-origin POST. A web page the developer happens to open can submit a form or a no-cors `fetch` POST with an empty body to `http://127.0.0.1:20701/lab/reset`. A POST with no custom header and a simple content type is not preflighted, so the browser sends it and the server executes it; the attacker cannot read the answer, but the damage is done.
2. DNS rebinding. A page on `evil.example` whose name is re-pointed to `127.0.0.1` becomes same-origin with the lab for the browser, so it can both send and READ. Its requests carry `Host: evil.example:20701`.

This is the finding of the Week 06 review (token-less loopback lab): the Week 07 lab ships with the guard built in rather than added later.

### Functional requirements (brief section 3.1 and 3.2)

- Lab endpoints exist only with `ordertown.lab.enabled=true` (modular, baseline) or `fulfilment.lab.enabled=true` (service); default false. With the flag off EVERY `/lab/**` request, any method, answers 404 `not_found`.
- With the flag on, every `/lab/**` request needs a `Host` header equal to `127.0.0.1:<port>` or `localhost:<port>` (else 403 `forbidden_host`), and every POST needs the header `X-OrderTown-Lab: 1` (else 400 `lab_header_required`). The order is fixed: flag, then Host, then header. The guard runs before any other lab logic.
- The error body is the contract body: `{"status":403,"error":"forbidden_host","message":"..."}`, exactly three fields in that order.
- POST bodies of the lab are empty; no CORS configuration exists anywhere.

### Constraints

- Org-level rule for this work: no secrets, no disabling of security controls to make something work, secure defaults over convenience. A generated per-run token would add a secret that must be stored, passed and kept out of logs; this week has none and must not invent one.
- The guard logic must be testable without a servlet container (rule: `*PlainTest`).

## Alternatives considered

The safest default is marked. Trade-off stated per the security-versus-speed rule: the chosen option costs one extra header per scripted POST (`scripts/lib.sh` adds it) and keeps the lab usable from `curl` without any secret handling.

| Option | Viable? | Security posture and cost |
|---|---|---|
| A. Flag off by default, flag checked first (404), Host allow-list, custom header on POST, no CORS (chosen, SAFEST DEFAULT among the options that need no secret) | Yes | Defeats attack 1 (the custom header forces a preflight that nothing answers) and attack 2 (a rebound name carries another `Host`). A hidden lab does not reveal that a guard exists. Cost: the header on every scripted POST. Not authentication. |
| B. Flag only (the Week 06 position) | Yes | Cheap, and exactly what the review found insufficient: when the flag is on, attacks 1 and 2 work. |
| C. Per-run bearer token written to `.run/` | Yes | Real authentication for local scripts. Introduces a secret lifecycle (file permissions, never on a command line, never in logs, rotation per run) in a week that deliberately has none; the safest NEXT step if the lab is ever exposed beyond one developer's machine. |
| D. A CORS allow-list configuration | Yes | Adds a configuration surface whose mistakes (a wildcard) re-open attack 1; no CORS at all is the stricter posture. |
| E. Spring Security (CSRF protection and basic authentication) | Yes | The production answer for real endpoints; a large dependency and a credential for a loopback lab; out of scope this week. |
| F. A separate management port for `/lab/**` | Yes | Good separation and a different attack surface; needs a second connector and does not remove the need for a Host check against rebinding. |
| G. Trust the loopback bind alone | No | Browsers reach loopback; attacks 1 and 2 are exactly about that. |

## Decision

Option A, implemented three times with the same rules (modular, baseline, service), because the three apps are independent builds with no shared code.

### The decision logic (pure, testable)

`LabGuard.check(labEnabled, method, hostHeader, localPort, labHeader)` returns the first refusal or nothing:

1. `!labEnabled` gives 404 `not_found`, for every method, before looking at Host or header. A hidden lab and a guarded lab cannot be told apart by a probe.
2. Host: `hostHeader.equals("127.0.0.1:" + localPort)` or `equalsIgnoreCase("localhost:" + localPort)`. The port is `request.getLocalPort()`, the port of the CONNECTION, never a value taken from a header. A missing header, an IPv6 literal, a name without a port or a wrong port is 403 `forbidden_host`.
3. `POST` and the header value is not exactly `1` gives 400 `lab_header_required` (`X-OrderTown-Lab: 0` is refused). GET needs no header: the lab GETs (`/lab/info`, `/lab/events`, `/lab/consistency`) change nothing.

### Where it runs

- A servlet `OncePerRequestFilter` at order `HIGHEST_PRECEDENCE + 20` (`LabGuardFilter`) in front of every `/lab/**` request. It writes the refusal itself, in the contract body, so it runs before any controller, parameter binding or exception handler, and also covers lab paths that no controller maps (with the flag on, `GET /lab/nothing` passes the guard and ends as 404 `not_found` from the normal fallback).
- With the flag off the lab controller is not even created (`@ConditionalOnProperty` on `LabController`), and the filter still answers 404 for every lab path.
- Deciding whether a request is a lab request is part of the defence, and the three apps do it slightly differently. The modular filter decides on the raw request URI and errs on the side of matching: path parameters (`;x=y`), percent-encoding, repeated slashes, dot segments and letter case are normalised, and an undecodable URI counts as a lab path. The baseline filter treats a request as a lab request when EITHER the raw request URI OR the servlet path says so. The service filter decides on the servlet path (decoded and normalised by the container), so an encoded spelling such as `/%6Cab/reset` cannot slip past the prefix test while still being routed to the lab controller. All three strategies are UNVERIFIED against Tomcat 11 (C-16); the differences are reported with this ADR as a doubt, not as a defect.

### Related secure defaults of the same decision

`server.address=127.0.0.1` is enforced by `StartupChecks` (any other value, or none, refuses to start, in all three apps); the remote fulfilment URL is accepted only as `http://127.0.0.1:<port>` or `http://localhost:<port>`; actuator exposes `health` only with details hidden; no secret exists in any file of the week.

### Worked examples

1. Hostile page, simple POST (S07-02, refused request 3). A form posts to `/lab/reset` without the header: 400 `lab_header_required`; nothing changes. A script that adds the header cannot do so cross-origin without a preflight; no endpoint answers one.
2. Rebinding (S07-02, refused request 1). `GET /lab/info` with `Host: evil.example:20701`: 403 `forbidden_host`; the same with the correct header on a POST is still 403 because Host is judged first (refused request 5).
3. Hidden lab (S07-12, lab off). With the flag off `GET /lab/info` with `Host: evil.example:20701` is still 404 `not_found`, not 403: the flag is judged before the guard, so nothing reveals that a guard exists.
4. Legitimate use. `curl -H 'Host: localhost:20701' http://127.0.0.1:20701/lab/info` answers 200 and names the application; `POST /lab/reset` with `X-OrderTown-Lab: 1` answers 200 `{"status":"reset"}`.

## Consequences

### Positive

- Both browser attacks are raised above "visit a web page" without introducing a secret, a dependency or a CORS surface.
- The decision is a pure function with a one-to-one test per branch; the filter only reads the request.
- The same observable guard on three apps, proven by one parity assertion in S07-02 (the 7 `(status:error)` pairs of the two OrderTown apps are equal) and by each app's own tests.
- Safe by default: lab off means nothing to attack; address pinned to loopback means nothing to reach from the network.

### Negative

- It is NOT authentication: any local process, and any local user, can send the right Host and header. The business endpoints are unauthenticated and are not Host-checked at all (17 section 8 item 5): a page that rebinds a name to loopback could reach `POST /api/v1/orders` (it needs `Content-Type: application/json`, which is not a simple type, so a plain cross-origin POST is preflighted and blocked, but rebinding makes the page same-origin). The guard protects the destructive lab, not the shop.
- Three copies of the same logic can drift (modular `LabGuard`, baseline filter, service `LabGuard`); only the tests and S07-02/S07-12 keep them aligned.
- Protocol-level errors that never reach a filter or controller (for example a malformed percent-encoding rejected by Tomcat) are answered by Boot's error controller in Boot's shape, not in the contract body (17 section 8 item 26).
- A tool that cannot set the `Host` header (the JDK `HttpClient` treats it as restricted) cannot be used against the lab; scripts and tests use `curl` or raw sockets.
- The `OPTIONS` answer of the framework (default handling of mapped paths) is assumed to carry no CORS headers; that assumption is UNVERIFIED (C-01).

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Decision logic, modular: `labPathsAreRecognisedAlsoWhenDisguised`, `hostMustBeALoopbackNameWithTheConnectionPort`, `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck`, `postNeedsTheLabHeaderWithTheExactValueOne`, `getNeedsNoHeaderAndPassesOnAGoodHost`, `rejectionBodyIsTheContractErrorBody` (7 tests) | [LabGuardPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/shared/web/LabGuardPlainTest.java) | C-16, C-17 |
| Decision logic, service (9 tests): `flagOffIsCheckedBeforeTheHostAndTheHeader`, `theHostIsCheckedBeforeTheHeader`, `theErrorBodyHasExactlyStatusErrorMessageInThatOrder` and six more; baseline filter (4 tests) | [service LabGuardPlainTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/api/LabGuardPlainTest.java), [baseline LabGuardFilterPlainTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/config/LabGuardFilterPlainTest.java) | C-16, C-17 |
| Flag off on the real stack: `everyLabEndpointAnswers404WithTheLabHeaderPresent`, `labPostWithoutTheHeaderIsStillAPlain404BecauseTheFlagIsCheckedBeforeTheGuard` (modular, 4 tests); service `LabOffTest` (4 tests) | [ModularLabOffTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularLabOffTest.java), [LabOffTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/LabOffTest.java) | C-16 |
| Guard on the real stack: `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `labRequestWithAForeignHostHeaderIsForbidden`; contract `labPostWithoutTheLabHeaderAnswers400AndChangesNothing`; service `theGuardRunsOnTheRealStackAndTheLabHeaderIsRequiredOnlyForPost` | [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [OrderTownContract](../../contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java), [LabModesTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/LabModesTest.java) | C-05, C-16 |
| Startup pin of the bind address: `refusesAnyServerAddressButExactlyTheIpv4Loopback` (modular), `onlyExactlyOneTwentySevenDotZeroDotZeroDotOneIsAcceptedAsServerAddress` (service) | [StartupChecksPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/config/StartupChecksPlainTest.java), [service StartupChecksPlainTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/config/StartupChecksPlainTest.java) | C-16 |
| Scenario S07-02: per app 7 refused lab requests (3 assertions each) and 2 accepted (2 each) plus a parity assertion; S07-12: lab off 13 assertions, guard on 19 assertions, `--server.address=0.0.0.0` refusal | [S07-02](../../scenarios/S07-02.sh), [S07-12](../../scenarios/S07-12.sh) | C-16 |

What would make the prediction wrong: HTTP 200 for the `Host: evil.example` request (the guard is missing or reads the wrong header), 403 instead of 404 with the lab off (the guard runs before the flag), or an encoded spelling of a lab path that reaches the controller without the guard (the path test misses a normalisation). The hypotheses are in the headers of S07-02 and S07-12.

## Reversibility

HIGH. The guard is one pure class and one filter per app; tightening it (a token, ADR option C) or replacing it (Spring Security) changes the filter and the scripts' headers, not the lab endpoints or the contract.

## Migration trigger

Reconsider when the lab is reachable by anyone other than one developer on one machine (add per-run authentication, with the secret kept out of command lines and logs, and a separate management port), when a non-lab endpoint becomes sensitive (apply a Host allow-list to the whole app and real authentication to the business endpoints, 17 section 8 item 5), or when the three copies diverge (extract the guard into a tiny shared library with its own contract test, accepting the coupling that ADR-010 chose to avoid for the shipment rules).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md)
- Source: [shared.web.LabGuard](../../apps/modular/src/main/java/com/senior/ordertown/shared/web/LabGuard.java), [platform.web.LabGuardFilter](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabGuardFilter.java), [LabController](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java), [baseline LabGuardFilter](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/config/LabGuardFilter.java), [service LabGuard](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuard.java), [service LabGuardFilter](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/LabGuardFilter.java), [modular StartupChecks](../../apps/modular/src/main/java/com/senior/ordertown/platform/config/StartupChecks.java), [env.example](../../env.example)
- Known limitations: 17 section 8 [item 5](../17-VERIFICATION.md), [item 26](../17-VERIFICATION.md)
