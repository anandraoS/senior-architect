# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a threat model written by reading the code, the scripts, the tests and the scenarios of the OrderTown modular shop lab. No control was exercised, no scan was run, no request was sent and no penetration test was made. Whether a control holds on the Mac depends on behaviour of Spring Boot 4.0.0, Spring 7, Tomcat 11, Jackson 3, the JDK HTTP client and ArchUnit 1.4.1 that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)); commands that rely on macOS tools or on that behaviour are marked "verify on the Mac". OrderTown is a laboratory: every listener is on 127.0.0.1, every product, customer, invoice and shipment is fictional, and nothing here makes the project production-safe. Section 12 lists what a real deployment needs beyond this one. Known defects are cited only as "17 section 8 item N". Week 07 has NO database, NO token, NO password and NO API key, so there is no secret to generate, store, hide or leak, and no document or file of this project contains one; if you ever add one, it must never be written into a source file, a property file, a log, a test, a script argument or a document.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S07-02, S07-03, S07-06, S07-07, S07-08, S07-10, S07-12), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [adr/ADR-004-shared-kernel-and-the-published-language-of-events.md](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-007-idempotent-consumers-and-duplicate-events.md](adr/ADR-007-idempotent-consumers-and-duplicate-events.md), [adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-013-lab-guard-host-header-and-custom-header.md](adr/ADR-013-lab-guard-host-header-and-custom-header.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md).

## 1. Scope, assets and rules of this document

| Asset | Where it lives | Why it matters |
|---|---|---|
| Shop state: stock, orders, invoices, shipments | module-private in-memory stores of ONE JVM (modular: `InMemoryInventory`, `InMemoryOrderStore`, `InMemoryInvoiceStore`, `InMemoryShipmentStore`; baseline: five repositories; service: `InMemoryShipmentStore`); volatile, lost at restart (17 section 8 item 2) | integrity of the stock invariant (`0 <= reserved <= onHand`) and of the order lifecycle; the lab invariant is checked by `GET /lab/consistency` |
| Lab controls `/lab/**` | `platform.web.LabController` (modular), the baseline lab controller, the service's `LabController`; present only with the lab flag on | reset all state, arm a listener failure that makes a subscriber fail on every delivery, switch the service to FAIL or SLOW, replay events, read internal state |
| The event log and the redelivery capability | `platform.bus.EventLog` (at most 1000 envelopes), `InProcessEventBus.redeliver` and `redeliverFailed` | the log names every order id and its timing; redelivery can reproduce the hazard of 17 section 8 item 18 |
| Availability of one JVM | Tomcat thread pool (ASSUMED 200), heap (256 MB default), the bus-wide lock, the inventory lock, the service's request threads | a slow or abusive client can starve others (section 4.10) |
| The shipment record of the extracted service | `fulfilment.store.InMemoryShipmentStore` behind `POST /api/v1/shipments` | the monolith believes what this process answers (section 4.8) |
| Logs and local files | `.run/<app>.log`, `.run/<app>.pid`, `.run/results/` (folder mode 700, files mode 600) | must never contain a secret (none exists); can contain order ids and exception stacks |
| Build supply chain | the three `pom.xml` files (Spring Boot 4.0.0 parent, ArchUnit 1.4.1 test scope, build-helper-maven-plugin 3.6.0) and `tools/Coupling.java` | what executes on your Mac (section 7) |

Rules followed by the code and by this documentation (organisation rules plus the project brief): no secret in code, configuration, logs, tests, scripts, examples or documents; secure defaults (loopback only, lab off, a refusal instead of a fallback); a security control is never disabled to make something work; external input (headers, query values, path segments, JSON bodies, the output of a download, the files read by the tools) is untrusted, including the answer of the fulfilment service. Where a security choice was unclear, section 8 lists two or three options, labels the safest default and explains the trade-off; this documentation proceeds with the safest default as a RECOMMENDATION and changes no code (the code belongs to other authors; a change would be separate, approved work).

## 2. Trust boundaries and data flow

```mermaid
flowchart LR
  U["Local process of the same OS user, or a browser page: 127.0.0.1, cleartext HTTP, NO authentication"] -->|"/api/v1/** (strict JSON, 16 KiB cap)"| M["Modular app, 127.0.0.1:20701, one JVM"]
  U -->|"/api/v1/** (same contract)"| B["Baseline app (deliberately flawed), 127.0.0.1:20702"]
  U -->|"/lab/** only with the flag: Host check and X-OrderTown-Lab header"| M
  M -->|"remote mode only: JDK HttpClient to a loopback URL, timeouts 500 ms and 2000 ms, no auth, no TLS"| S["Fulfilment service (SIMULATED extracted module), 127.0.0.1:20703"]
  U -->|"/api/v1/shipments, no auth; /lab/** guarded like the monolith"| S
  M -.->|"in-process mode: LocalFulfilmentPort, no network"| L["In-process ledger"]
  T["scripts/*.sh and tools/Coupling.java (bash, JDK)"] -->|"curl to loopback, java -jar with a scrubbed environment"| M
  F[".run/ files (mode 600): pid, log, mode, lab, results"] -.-> T
  X["Another local user, or a page opened in the user's browser"] -.->|"can reach loopback; the same user can read .run/ and the JVM environment"| U
```

Boundaries: (1) the machine boundary: `server.address=127.0.0.1` in every `application.properties`, refused at start by `StartupChecks` if it is anything else (a missing value would bind every interface and is refused too); the scripts add `--server.address=127.0.0.1` again and offer no `--port` flag; (2) the OS-user boundary: every process of the same user can connect to the ports, read `.run/` and read the environment of the JVMs; no secret lives there this week, but the data is the whole shop; (3) the application boundary: every header, path segment, query value and body is untrusted; (4) the browser boundary: a web page in the user's browser can send requests to loopback (section 4.3); there is no CORS configuration in any app (a search of `src/main` finds none: UNVERIFIED for Boot 4 defaults, verify on the Mac), so a cross-origin browser call that needs a preflight is not answered with permission headers, while a "simple" request still reaches the server; (5) the monolith-to-service boundary: a call from the monolith to a second process, with no identity on either side (section 4.8); in-process mode has no such boundary; (6) the module boundary INSIDE the monolith: enforced by ArchUnit for maintainability, and NOT a trust boundary at all: every module shares one heap, one classpath and one set of threads (section 4.12).

## 3. Threat model (STRIDE summary)

| ID | Threat | S/T/R/I/D/E | Short answer in this lab | Section |
|---|---|---|---|---|
| T-01 | no authentication or authorisation: anyone who reaches a port can place orders, cancel a `CONFIRMED` order, read everything and create shipments on the service | S, T, I, E | NOT mitigated, by design of the lab (loopback only); 17 section 8 item 5 | 4.1 |
| T-02 | the lab endpoints are used to reset the shop, make a subscriber fail on every delivery, replay events or read internals, also from a web page | T, I, D | lab flag (404 when off) plus Host check plus custom header; NOT authentication; a local process can send both | 4.2 |
| T-03 | DNS rebinding: a hostile page rebinds its name to 127.0.0.1 and reads or drives the apps as if same-origin | S, T, I | the Host check on `/lab/**` stops it there; `/api/v1/**` has NO Host check (gap) | 4.2, 4.3 |
| T-04 | cross-site request forgery: a page makes the browser send a request that changes state | T | custom header on lab POSTs (forces a preflight no endpoint answers); JSON media type needed for `POST /orders` and `POST /shipments`; `POST /orders/{id}/cancel` needs neither (gap) | 4.3 |
| T-05 | hostile or ambiguous JSON: duplicate property names, trailing tokens, unknown properties, fractional or huge numbers, wrong types, invalid UTF-8, huge bodies, wrong media type | T, D | strict readers in all three apps (Jackson 3), a 16 KiB cap, exact media type, parser messages never returned | 4.5 |
| T-06 | error bodies and logs reveal internals | I | one three-field error body, generic 500, details only in the server log; two documented gaps (an echoed property name, Boot's own error shape for protocol errors: 17 section 8 item 26) | 4.6 |
| T-07 | the service is reachable from other machines, or the monolith calls a stranger | S, I, E | loopback binding checked at start; the remote URL must be `http://127.0.0.1:<port>` or `http://localhost:<port>`; no user info, no path, no proxy, no redirects | 4.4, 4.8 |
| T-08 | a process squats on port 20703 and answers the monolith as the fulfilment service (spoofing), or tampers with the answer | S, T | structural checks only (required fields, the receipt must name the same order); NO authentication, NO TLS between the two | 4.8 |
| T-09 | forged or replayed events: an outsider injects an event, or a redelivery repeats effects | T | no endpoint publishes an arbitrary event; redelivery replays only logged events and every consumer is idempotent; the hazard of 17 section 8 item 18 remains | 4.9 |
| T-10 | resource exhaustion: unbounded lists, stock hoarding, the bus-wide lock held by a slow downstream, parked service threads, no rate limit | D | bounded body, bounded timeouts, bounded event log; no rate limit, no pagination, no expiry | 4.10 |
| T-11 | log forging or sensitive data in logs | T, R, I | fixed error messages, request bodies are not logged, unexpected exceptions are logged with their stack | 4.11 |
| T-12 | the module boundaries are mistaken for a security boundary, or bypassed by what ArchUnit cannot see | E | NOT a security control; 17 section 8 items 6 and 7 | 4.12 |
| T-13 | supply chain: a dependency, plugin or helper tool that executes on the Mac is malicious or unresolved | T, E | well-known coordinates, ArchUnit core only in test scope, no wrapper, a JDK-only tool that writes no file; no scanning, no lock file | 7 |
| T-14 | transport interception on the loopback interface | I | cleartext HTTP; acceptable on a single-user loopback, wrong beyond it | 4.14 |
| T-15 | the three apps differ in a security-relevant behaviour that the shared contract does not test | T, I | listed so that nobody assumes parity beyond status and error code | 4.13 |
| T-16 | repudiation: nobody can say who placed or cancelled an order | R | no identity exists; the event log names orders, not callers | 4.1 |
| T-17 | misconfiguration: a typo in the fulfilment mode, a non-loopback URL, a tiny timeout or a wide bind address makes the app fail later and confusingly, or unsafely | T, D | refused at start with a message that names the property and never a value | 4.4 |

## 4. Controls, their residual risk and the defect items

Each subsection names the code that implements the control (as read), what it does, what it does not do, and a residual risk. Nothing was run; "the test proves" always means "the test, once run, is written to prove". Class names are under `com.senior.ordertown` (modular), `com.senior.ordertown.baseline` (baseline) and `com.senior.fulfilment` (service).

### 4.1 No authentication, no authorisation, no identity (T-01, T-16; 17 section 8 item 5)

What exists: nothing. There is no Spring Security (it is in no `pom.xml`), no API key, no token, no session, no user. Any process that can open 127.0.0.1:20701, :20702 or :20703 can `POST /api/v1/orders` (the fixture stock is small, so a few calls sell out the shop), `POST /api/v1/orders/{id}/cancel` for any `CONFIRMED` order, read `GET /api/v1/orders`, `/invoices`, `/shipments`, `/stock`, and, on the service, create shipments with `POST /api/v1/shipments` and read them with `GET /api/v1/shipments/{orderId}`. With the lab flag on it can also call `/lab/**` (section 4.2). Order ids are sequential (`ORD-000001`, `ORD-000002`, ...), invoice and shipment ids too, and the customer id is free text, so everything is enumerable and any order is addressable by anybody. The event log and the order objects name customers and orders but never a caller, so no action can be attributed to anybody (repudiation, T-16). `GET /actuator/health` exposes `health` only, with `show-details=never`, so it answers `{"status":"UP"}` and tells nothing else.

Why this is acceptable here: the only reachable audience is the single OS user of the Mac (loopback), the data is fictional, and the lesson of the week is structure, not security. It is NOT acceptable anywhere else, and the documentation says so rather than hiding it. The lab guard raises the bar against browser attacks on `/lab/**` but is not authentication (section 4.2). The contract suites prove the HTTP contract, not any access control, because there is none.

What it would take: section 8, decision D-01, and section 12.

Residual risk: any local process, and any web page that can make the browser send requests to loopback (section 4.3), can place orders, deplete the stock and, for `CONFIRMED` orders, cancel them. The stock invariant and the lifecycle rules hold regardless of who calls (they are enforced in the module, not by the caller), so the damage is availability and business state, not corruption of the model.

### 4.2 The lab guard: flag, Host check, custom header (T-02, T-03, T-04; ADR-013; check C-16)

Code: `shared.web.LabGuard` (the decision as plain static methods: `isLabPath`, `isAllowedHost`, `hasLabHeader`, `check`), `platform.web.LabGuardFilter` (a servlet filter at `Ordered.HIGHEST_PRECEDENCE + 20` that applies the decision to every request whose path is `/lab/**`), `platform.web.LabController` (`@ConditionalOnProperty(name = "ordertown.lab.enabled", havingValue = "true")`); the baseline has its own `config.LabGuardFilter` with a `decide` method and the service has `api.LabGuard` and `api.LabGuardFilter`, each its own copy of the same rule.

The order of the checks is part of the contract and is the same in all three apps:

| Step | Check | Refusal | What it defends |
|---|---|---|---|
| 1 | the lab flag (`ordertown.lab.enabled` or `fulfilment.lab.enabled`, default false) | 404 `not_found` for EVERY method and path under `/lab`, before the guard looks at anything else | a probe cannot tell whether a lab exists; with the flag off the controller class does not even exist |
| 2 | `Host` header equals `127.0.0.1:<port>` or `localhost:<port>`, where `<port>` is the port of the connection (`getLocalPort`), never a value from a header | 403 `forbidden_host` | DNS rebinding: a page whose name was rebound to 127.0.0.1 still sends `Host: attacker.example:<port>` |
| 3 | for POST only: the header `X-OrderTown-Lab` equals `1` | 400 `lab_header_required` | simple cross-site POSTs: a custom header makes the browser send a CORS preflight first, and no endpoint answers a preflight with permission (there is no CORS configuration anywhere) |

Rejections are written by the filter in the contract error body (three fields), before any controller, parameter binding or exception handler runs. The path test errs on the side of matching: the modular `isLabPath` strips path parameters (`;x=y`), percent-decodes, collapses repeated slashes and dot segments and ignores letter case, and treats an undecodable URI as a lab path; the baseline strips path parameters and tests both the raw URI and the servlet path; the service tests the servlet path, which the container has already decoded and normalised. Tests: modular `LabGuardPlainTest` (7 tests: `labPathsAreRecognisedAlsoWhenDisguised`, `hostMustBeALoopbackNameWithTheConnectionPort`, `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck`, `postNeedsTheLabHeaderWithTheExactValueOne`, `getNeedsNoHeaderAndPassesOnAGoodHost`, `rejectionBodyIsTheContractErrorBody`), `ModularLabOffTest` (4 tests, among them `labPostWithoutTheLabHeaderIsStillAPlain404BecauseTheFlagIsCheckedBeforeTheGuard`), the contract tests `labPostWithoutTheLabHeaderAnswers400AndChangesNothing` and `ModularBehaviourTest.labPostNeedsTheLabHeaderAndLabGetDoesNot`, the service's `LabGuardPlainTest` (9 tests) and `LabOffTest` (4 tests), scenarios S07-02 (seven refused and two accepted lab requests per app) and S07-12 (the lab-off and guard-on assertions with the real scripts).

What it does NOT do (the honest part):

- it is not authentication: any local process can send the header and a correct Host with one `curl` command, and the header carries no secret;
- it guards `/lab/**` ONLY: `/api/v1/**` has no Host check and no custom header (section 4.3);
- GET requests need no header: a page that rebinds the name is stopped by the Host check, but only on `/lab`;
- the Host comparison is exact: `127.0.0.1:20701` and, ignoring case, `localhost:20701`; an IPv6 literal such as `[::1]:20701` is refused (the bind address is IPv4 loopback only, so that is consistent); the baseline additionally strips white space and lower-cases the Host header, the modular app does not (a tiny difference listed in section 4.13);
- a refused request is not logged by the guard (no audit trail of probes).

What a successful lab call can do (the reason the guard exists): `POST /lab/reset` deletes every order, invoice, shipment, the event log, the processed-event and cancelled-order sets and restarts every id sequence; `POST /lab/fail?listener=billing|fulfilment|inventory|ordering` makes every delivery to that subscriber throw until `none` or a reset (a one-request availability attack on the shop: orders stay `CONFIRMED` or `INVOICED` and stock stays reserved, 17 section 8 item 4); `POST /lab/redeliver` and `/lab/redeliver-failed` replay logged events (safe for idempotent consumers, hazardous for the order of 17 section 8 item 18); `GET /lab/events`, `/lab/info` and `/lab/consistency` disclose order ids, timing, mode and stock; on the service `POST /lab/mode?name=FAIL|SLOW` makes every `/api/v1/shipments` request answer 503 or sleep, and `EVOLVED` changes the response shape.

Residual risk: MEDIUM while the lab flag is on (any local process), LOW against a web page (both browser attacks of the Week 06 review are addressed on `/lab/**`), accepted because the lab flag is a deliberate, opt-in laboratory state and defaults to off.

### 4.3 Browser attacks on the business API: CSRF and DNS rebinding (T-03, T-04; 17 section 8 item 5)

The guard of section 4.2 protects `/lab/**`. The business API has only what the HTTP contract needs. Reading the controllers, the position is:

| Request a hostile page can make | Reaches the server? | Side effect? | Defence in the code | Reading (PREDICTED, UNVERIFIED browser behaviour) |
|---|---|---|---|---|
| `GET /api/v1/orders`, `/stock`, `/invoices`, `/shipments` cross-origin | yes (a simple request) | none | the browser hides the answer from the page: no CORS headers are sent | safe against a cross-origin page, NOT against DNS rebinding: after the rebinding the page is same-origin to the attacker's name and can read everything, because no Host check exists outside `/lab` |
| `POST /api/v1/orders` with `Content-Type: text/plain` or a form type | yes (a simple request) | none | the media type is checked FIRST: `ApiJson.requireJsonUtf8` in the controller answers 415 before the body is read | no state change |
| `POST /api/v1/orders` with `Content-Type: application/json` | no: the type is not CORS-safelisted, so the browser sends a preflight that no endpoint answers with permission | none (cross-origin) | no CORS configuration | blocked by the browser; after DNS rebinding the page is same-origin and the call is allowed, so a rebinding page can place orders until the stock is gone |
| `POST /api/v1/orders/{id}/cancel` (no body, no custom header) | YES: it is a simple request | YES for a `CONFIRMED` order: stock is released and `OrderCancelled` is published | none: `OrderController.cancel` reads no body and requires no header or media type | GAP. A hostile page can cancel any order that is still `CONFIRMED` (the ids are guessable). In the normal flow an order is `CONFIRMED` only for an instant inside its own request and is `SHIPPED` when the reply returns, so the exposure is small; with a failing listener armed (lab only) or a failed downstream, orders stay `CONFIRMED` and are cancellable by anyone |
| `POST /api/v1/shipments` on the service | yes if simple; the service demands `application/json`, so a simple request gets 415 | none cross-origin | `StrictBodyReader.requireJsonContentType` | same reading as `POST /orders`: no CORS, no Host check, so rebinding bypasses it |

Why the difference between `/orders` and `/cancel`: the body-carrying POSTs are protected incidentally by the media type rule that the contract needs anyway (415), the bodiless POST is not. This is a finding of this review, not a defect copied from the brief: the lab guard text of the brief (Week 06 review finding) addresses `/lab/**`, and 17 section 8 item 5 says "no authentication or authorisation on any endpoint"; the specific consequence for `cancel` and the missing Host check outside `/lab` are stated here so nobody assumes more protection than exists. Whether a given browser blocks requests from a public page to a loopback address (private network access rules) is UNVERIFIED, verify on the Mac; do not rely on it.

Options to close it are in section 8 (D-02). Safest default for the lab itself: do not browse untrusted pages while a lab app runs, and run the lab flag only while a scenario runs.

### 4.4 Loopback binding and StartupChecks (T-07, T-17; ADR-013; check C-16)

Code: `server.address=127.0.0.1` in the three `application.properties`; `platform.config.StartupChecks` (modular, a `BeanFactoryPostProcessor` that reads the `Environment` BEFORE any other bean exists), `config.StartupChecks` (baseline and service, `InitializingBean`); `scripts/start.sh` passes `--server.address=127.0.0.1` again, offers no `--port` flag, refuses any `--fulfilment-mode` other than `in-process` and `remote`, accepts a `--fulfilment-url` only with `remote`, and starts the JVM with a scrubbed environment (only PATH, HOME, LANG and TMPDIR survive).

What the modular `StartupChecks.check` refuses, in this order, with messages that name the PROPERTY and never a value:

1. `ordertown.fulfilment.mode` missing or other than `in-process` or `remote`;
2. in `remote` mode, `ordertown.fulfilment.url` missing or blank, or not exactly `http://127.0.0.1:<port>` or `http://localhost:<port>`: scheme `http`, host `127.0.0.1` or `localhost`, an explicit port 1..65535, no user info, path empty or `/`, no query, no fragment (so `http://127.0.0.1:20703/evil`, `http://user@127.0.0.1:20703`, `https://...` and `http://192.0.2.10:20703` are refused: the monolith never calls out to a non-loopback address);
3. `ordertown.fulfilment.connect-timeout-ms` or `read-timeout-ms` missing, non-numeric or outside 100..10000;
4. `server.address` other than exactly `127.0.0.1`.

Why a `BeanFactoryPostProcessor`: it runs after the bean definitions are loaded and before the first singleton is created. A plain bean would be created in registration order, after the billing and fulfilment beans, and with a bogus mode no `FulfilmentPort` bean exists, so the wiring would fail first with an anonymous "no qualifying bean" error and the refusal naming the property would never be reached. `PortSelection` has a fourth bean that refuses an unknown mode with the same message (a second line of defence). The service refuses `server.address` other than `127.0.0.1` and `fulfilment.lab.slow-ms` outside 100..30000 (a smaller value is not a measurable delay, a larger one would park request threads for minutes). Tests: modular `StartupChecksPlainTest` (9 tests: `remoteModeRefusesEveryNonLoopbackOrMalformedUrl`, `refusalMessagesNameThePropertyAndNeverEchoTheValue`, `refusesAnyServerAddressButExactlyTheIpv4Loopback`, `theRulesRunInTheDocumentedOrderModeUrlTimeoutsAddress`, and the others), `PortSelectionPlainTest.anUnsupportedModeIsRefusedWithAMessageThatNamesTheProperty`, the service's `StartupChecksPlainTest` (5 tests), scenario S07-12 (twelve refusal assertions: the real JVMs exit non-zero and the output names the property).

What it does not do: authenticate anyone (loopback is a boundary, not an identity); stop a user who edits the code or the properties file (the check refuses the start, which is the intended effect); protect against another local user (the OS boundary); validate that the service behind the URL is the real fulfilment service (section 4.8).

### 4.5 Strict JSON, media type and size (T-05)

Code: `shared.web.ApiJson` (modular: `parseObject`, `requiredText`, `requiredInt`, `requiredArray`, `requireOnlyFields`, `isJsonUtf8`, `requireJsonUtf8`), `ordering.internal.web.OrderRequestParser`, `config.JsonSupport` (baseline), `api.StrictBodyReader` (service, its own copy). All three read the body by hand and parse it into a tree with a strict Jackson 3 mapper (`tools.jackson`), never through Spring's message converter.

What it does, identically in the apps as far as the contract goes (the shared suites prove status and `error` code only):

- media type: only `application/json`; a `charset` parameter must be UTF-8 (quotes tolerated); anything else is 415 `unsupported_media_type`, judged BEFORE the body is read (contract `nonJsonMediaTypeAnswers415`, `jsonContentTypeWithUtf8CharsetIsAccepted`; unit `contentTypeMustBeJsonAndCharsetMustBeUtf8` and the service's `otherMediaTypesAndCharsetsAreUnsupported`);
- size: at most 16 KiB (`MAX_BODY_BYTES = 16 * 1024` in all three apps) is read, one extra byte to detect an excess; a larger body is 400 `invalid_request` and is never parsed (`parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies`, the service's `bodiesUpToTheLimitAreReadAndLargerOnesAreInvalidRequest`); the cap is enforced by reading, not by the `Content-Length` header, so a chunked body is limited too;
- encoding: the bytes must be valid UTF-8 (the decoder reports malformed input);
- syntax and shape: malformed JSON, trailing tokens (`FAIL_ON_TRAILING_TOKENS`), duplicate property names (`STRICT_DUPLICATE_DETECTION`), an unknown property (`requireOnlyFields`), a missing field, a wrongly typed value, an empty body and a non-object root are all 400 `invalid_request` (contract: `malformedJsonAnswers400InvalidRequest`, `trailingTokenAnswers400InvalidRequest`, `duplicatePropertyAnswers400InvalidRequest`, `unknownFieldAnswers400InvalidRequest`, `stringQuantityAnswers400InvalidRequest`, `quantityBeyondIntRangeAnswers400InvalidRequest`, `emptyAndNonObjectBodiesAnswer400InvalidRequest`);
- numbers: `quantity` must be an INTEGRAL JSON number that fits an `int` (`isIntegralNumber` and `canConvertToInt`): `2.5`, `1e2`, `"2"` and a value beyond the int range are 400, never silently truncated (a lenient mapper turning `2.5` into `2` would change what is sold and billed); the value then goes through the business range 1..100 (422 `invalid_quantity`);
- ids: customer and product ids must match `^[A-Za-z0-9-]{1,32}$` (400 `invalid_request`); an order id in a path is `^ORD-[0-9]{6}$` (an ill-formed id is simply 404 `order_not_found`); the lab `eventId` must match `^EVT-[0-9]{6}$`; there is no SQL anywhere, so injection has no sink; ids are echoed into messages only after the pattern accepted them;
- order of checks: media type, JSON shape and id patterns, `invalid_lines`, `invalid_quantity`, product existence, stock (identical in modular and baseline: S07-02 compares 39 cases per app).

Why strictness is a security property: two components that parse the same text differently are an attack surface (duplicate keys: one sees the first, another the last), unknown properties are a mass-assignment door, and a lenient number conversion changes the quantity.

What it does not do: set an explicit nesting-depth or string-length limit beyond the body cap (Jackson 3 ships default stream constraints; the 16 KiB cap bounds depth anyway: UNVERIFIED for Jackson 3, verify on the Mac); look at a second `Content-Type` header (how Tomcat 11 and Spring 7 treat repeated headers is UNVERIFIED); rate-limit anything (section 4.10).

### 4.6 Error bodies and the 500 (T-06; 17 section 8 item 26)

Code: `platform.web.ApiExceptionHandler` (modular, extends `ResponseEntityExceptionHandler`), `config.ApiExceptionHandler` and `Errors` (baseline), `api.ApiExceptionHandler` and `ApiErrors` (service), `shared.web.ApiJson.error`.

What it does: EVERY failure that reaches the handler is `{"status":N,"error":"code","message":"text"}` with exactly those three fields in that order (contract `everyErrorBodyHasExactlyStatusErrorMessageInOrder`, `ShipmentContract.errorBodiesHaveExactlyStatusErrorMessageAnd404And405ShapesAndHealthIsUp`, `ApiJsonPlainTest.errorBodyHasExactlyThreeFieldsInContractOrderAndDefaultsTheMessage`; S07-02 checks the raw body of 117 table cases and 21 guard cases per app). A `DomainException` maps by kind (INVALID 400, NOT_FOUND 404, CONFLICT 409, UNPROCESSABLE 422); framework problems map to 400 `invalid_request`, 404 `not_found` (Spring 7 raises `NoResourceFoundException` for unmapped paths, handled by the same advice), 405 `method_not_allowed`, 415 `unsupported_media_type`, and any 5xx to 500 `internal_error`; anything else is 500 `internal_error` with a generic message ("the server could not process the request"); the exception goes to the server log only, never a class name or a stack to the client (`ApiExceptionHandlerPlainTest.anUnexpectedExceptionIs500InternalErrorWithoutAnyDetail`). Boot's problem details and static resources are switched off (`spring.mvc.problemdetails.enabled=false`, `spring.web.resources.add-mappings=false`). The remote client's exception messages name the general cause only ("the fulfilment service answered status 500") and never carry a response body (`status500BecomesUnavailableWithoutLeakingTheBody`). An injected listener failure never reaches the HTTP client: the bus records `FAILED` with the exception CLASS NAME only and the order request still answers 201.

What it does not do, and two gaps found while writing this document:

- the modular app's messages are not all constants: `ApiJson.requireOnlyFields` builds `unknown property '<name>'` from the NAME in the request body, and the handler returns `e.getMessage()` for a `DomainException`, so an attacker-chosen property name (up to the 16 KiB body cap) is reflected into the 400 body. It is written by the JSON mapper (escaped), the content type is `application/json`, and the contract compares status and `error` only, so this is not an injection route; it is a reflection of input that the service avoids (its `StrictBodyReader` answers a fixed message and never returns parser text). It is reported as a doubt, not a numbered known defect. Other echoed values (product ids, order ids, quantities) are echoed only after the id pattern or the numeric parse accepted them;
- protocol-level errors that never reach a controller (for example a malformed percent-encoding rejected by Tomcat) and a direct `GET /error` are answered by Boot's error controller in Boot's JSON shape, not in the three-field body; a 406 is mapped to status 406 with code `invalid_request` by the modular handler, which the contract does not define, and to `request_error` by the service (17 section 8 item 26). Boot's default error attributes can include a timestamp and the request path; whether Boot 4 includes an exception message or a stack by default is UNVERIFIED (the documented default is not to), verify on the Mac.

Residual risk: LOW. Tests: the contract suites, `ApiExceptionHandlerPlainTest` (4 tests), scenario S07-02.

### 4.7 The consequence of a failed delivery is not an error body (T-10; 17 section 8 items 3 and 4)

A subscriber failure is isolated by design (`InProcessEventBus.deliver` catches `RuntimeException`), so the customer sees a 201 with a state that may be `CONFIRMED` or `INVOICED` instead of an error. Security-wise that matters in two ways. First, an attacker (or a bug) that makes a downstream fail cannot make the request fail loudly, but it can leave stock reserved and orders stuck; `stuckOrders` in `GET /lab/consistency` is the detector, and only a lab redelivery heals it (no automatic retry exists). Second, the failure detail is recorded as a class name in the event log, readable with `GET /lab/events` through the guard. There is no outbox, so a crash between a state change and the publish loses the event (item 3): integrity of the shop after a crash is not guaranteed, because the state is volatile anyway (item 2).

### 4.8 The remote fulfilment client and the extracted service (T-07, T-08; ADR-010, ADR-011, ADR-012; checks C-12 to C-14)

Code: `fulfilment.internal.remote.HttpFulfilmentPort` (the only class that uses `java.net.http`, rule MR6), `fulfilment.internal.PortSelection`, the service's `ShipmentController`, `StrictBodyReader`, `ShipmentRules`, `InMemoryShipmentStore`.

What the client does: builds a `java.net.http.HttpClient` with connect timeout 500 ms (configurable 100..10000), HTTP/1.1, `followRedirects(NEVER)` and `proxy(NO_PROXY)`; sends one `POST {url}/api/v1/shipments` per shipment with a request timeout of 2000 ms (configurable 100..10000); accepts only status 200 or 201; rejects a response body above 64 KiB (`MAX_BODY_CHARS`); parses it with a strict mapper (trailing tokens refused); requires `shipmentId`, `orderId`, `carrier`, `trackingCode` and `status` as non-blank strings and IGNORES unknown fields (tolerant reader: the service may add `estimatedDeliveryDays`, and that field never leaks into the monolith's own shipment view: `anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak`, S07-11); rejects a receipt that names a different order than the one asked for (`aReceiptForAnotherOrderIsRejected`). Every other outcome becomes a `FulfilmentUnavailableException` whose message names the general cause and never a response body. The URL comes only from configuration (never from a request), so there is no request-driven SSRF: a client cannot make the monolith call an address of its choice; the loopback rule makes a configuration mistake equally harmless.

What it does not do:

- no authentication, no signature, no TLS between the monolith and the service: any process that binds 127.0.0.1:20703 before the real service (port squatting) can answer `201` with a well-formed receipt for any order, and the monolith will record a shipment that never happened (T-08). The structural checks (fields present, same order id) catch a sloppy imitation, not a deliberate one. The same process could also read every shipment request (order ids and product lines);
- the 64 KiB cap and the request timeout have limits: the cap is checked after the body is buffered (it bounds what is kept and parsed, not what is read) and the timeout bounds the wait for the response headers, not a slow body (17 section 8 item 22);
- no retry and no circuit breaker (item 10): a retry happens only through lab redelivery;
- the service's `/api/v1/shipments` endpoints are open to any local caller and to a rebinding page (no Host check outside `/lab`): anyone can create a shipment for an order id the monolith never issued, and a later monolith order with the same id and the same lines would be answered as a replay (200). Different lines would answer 409 `shipment_conflict`, which the client turns into "unavailable" (`status409BecomesUnavailable`);
- the service's SLOW mode parks a request thread for up to 30 s (`fulfilment.lab.slow-ms`, lab only) and FAIL mode answers 503 inside the controller methods, so a wrong HTTP method answers 405 and not 503 (17 section 8 item 21).

Data ownership as a security property: in the monolith each module owns private in-memory state and no other module can touch it through a class (the rules MR1 and MR3), so a bug in billing cannot corrupt the stock in code that compiles. That is a design-level integrity argument, not isolation (section 4.12). After extraction the shipment state lives in another process that owns it entirely; the price is a network trust boundary with no identity on it, which is exactly the boundary a real deployment must secure first (section 12).

Residual risk: MEDIUM against a local attacker (spoofing the service), accepted in the lab because the service is part of the lab and the data is fictional. Tests: `HttpFulfilmentPortAdapterTest` (20 tests: every required field, a blank or non-textual field, status 409, 500 and 503, malformed JSON, trailing garbage, an oversized body, a receipt for another order, a slow server, a refused connection, an interrupted call), `ModularRemoteModeTest` (8 tests), the service's `ServiceContractTest` with `ShipmentContract` (20 tests), scenarios S07-09 to S07-12.

### 4.9 Events, redelivery and idempotent consumers (T-09; ADR-006, ADR-007)

No HTTP endpoint publishes an event: the four event types are published only by module code (`OrderService`, `BillingSubscriber`, `FulfilmentSubscriber`), so an outsider cannot inject an `OrderShipped`. The lab can only REPLAY an event that is already in the log (`/lab/redeliver`, `/lab/redeliver-failed`), and every consumer is idempotent with two keys (the event id and the state of the order, the reservation or the invoice), so a replay changes nothing and increments a counter (`orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters`, `redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`, S07-06). Remaining integrity gaps, all lab-reachable and documented: redelivery is not causally ordered, so after a cancel while billing was down `redeliver-failed` can issue an invoice for a `CANCELLED` order (17 section 8 item 18; pinned by `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`, shown in S07-08 Part B, detected by `/lab/consistency`); `BillingSubscriber` marks an event processed before it publishes the follow-up, so a failure between the two leaves an invoice with no `InvoiceIssued` (item 23); an event that has left the 1000-entry log can no longer be replayed (404 `event_not_found`). The envelope carries an id and a time but no signature: inside one JVM there is nobody to forge it, and across processes (Week 08, Week 09) it would have to be signed or transported over an authenticated channel.

### 4.10 Availability: what a hostile or merely busy client can do (T-10)

| Exposure | Cause (read from the code) | Effect | Existing limit | Not limited |
|---|---|---|---|---|
| sell out the shop | the stock is P1 5 and P2 1 and a shipped order commits its reservation for good | `422 insufficient_stock` for every later order until a lab reset | the invariant holds; nothing is oversold | no per-customer limit, no payment step, no expiry of a reservation |
| hold stock | a `CONFIRMED` or `INVOICED` order keeps its reservation (a failed downstream, or the remote service down) | stock stays reserved; an `INVOICED` order cannot be cancelled (409 `invalid_transition`) | `stuckOrders` is reported | no timeout or sweeper that releases an abandoned reservation |
| the bus-wide lock | one lock for every delivery chain; in remote mode the HTTP call is inside it | a slow service queues every order and every `/lab/consistency`, `/lab/reset` call behind it (section 5.7 of [11-PERFORMANCE.md](11-PERFORMANCE.md)); each waiting request holds a Tomcat thread | the client timeouts bound ONE call (about 2.5 s at most) | no bulkhead, no queue limit, no load shedding |
| unbounded lists | `GET /api/v1/orders`, `/invoices`, `/shipments` return everything, copying under a store monitor | cost grows with the number of stored objects | the stock limits the lab in the normal flow | no pagination; in the lab a place-then-cancel loop under an armed listener grows orders without limit |
| unbounded sets | processed-event sets, cancelled-order sets, the order store | heap grows slowly | the event log is capped at 1000 | nothing else is capped or evicted |
| request size and speed | body capped at 16 KiB; Tomcat defaults for headers and connections | a huge body is refused; a slow-loris style trickle depends on Tomcat 11 defaults | the body cap | no request-rate limit, no per-client limit (UNVERIFIED Tomcat defaults) |
| parked service threads | SLOW mode sleeps on the request thread; an abandoned client request still occupies it | the service's pool can fill | lab-only, `slow-ms` capped at 30000 | none |

Residual risk: HIGH for a real shop, accepted in the lab. A real system adds rate limits, pagination, reservation expiry, bounded queues and bulkheads (section 12).

### 4.11 Logs and log forging (T-11)

The apps log only what Spring and the two handlers log: `LOG.error("unexpected error", e)` and `LOG.error("framework error {}", status, ex)` in the modular handler (with the stack, so the SERVER log is detailed while the client body is generic), plus Boot's start-up lines. Request bodies, headers and ids are not logged by the application code, so there is no application-level log forging through a request. Exception messages of the application are written by the code (no request text), except the unknown-property message of section 4.6, which is returned but not logged. `.run/<app>.log` and `.run/results/` are created with umask 077 (folder 700, files 600) and are git-ignored with `.run/`, `*.log`, `*.hprof` and `*.jfr`. The logs contain no secret because none exists; they do contain order ids and may contain stack traces with class names, so do not paste a full log into a public issue without reading it.

### 4.12 ArchUnit and module boundaries are not a security control (T-12; 17 section 8 items 6 and 7; ADR-002)

The 21 rule factories of `ArchitectureRules` (MR1 to MR8) and the seven violation probes keep dependencies pointing the way the design says, and they are valuable for change cost. They are NOT a security boundary, for reasons that matter in a security review of any modular monolith:

- all modules run in one process, share one heap, one classpath and one thread pool: a vulnerability, a deserialisation bug or a malicious dependency in ANY module can read and change the state of every other module through reflection or the heap; the rules only constrain what the compiler sees;
- ArchUnit checks static class-file dependencies only: reflection, Spring wiring by name, event payloads by string and runtime proxies are invisible to it; the event types of the shared kernel are an allowed dependency of everyone (item 6);
- a rule that judges the accessed side sees only imported classes, so a probe must import the production classes AND the probe package, and the behaviour of ArchUnit 1.4.1 on an empty selection is UNVERIFIED (item 7; the guard tests of `ModuleBoundaryTest` assert that each rule's selection is non-empty);
- the shared kernel is framework-free (MR4) and the HTTP client lives in one class (MR6): both reduce the surface that a reviewer must read for network access, which is a genuine security benefit, but no rule inspects what is sent;
- real isolation needs a process boundary (extraction, section 4.8) plus an authenticated channel, or a stronger runtime boundary (separate class loaders, containers, accounts).

### 4.13 Differences between the three apps that matter to security (T-15)

| Difference | Modular | Baseline | Service | Effect |
|---|---|---|---|---|
| lab guard path test | raw URI, percent-decoded, normalised, case-insensitive | raw URI and servlet path, path parameters stripped | servlet path (container-normalised) | three implementations of one rule; the contract and S07-02 test the visible behaviour only |
| Host and header comparison | `127.0.0.1:<port>` exact, `localhost:<port>` ignoring case; header exactly `1` | lower-cased and stripped Host; header stripped | exact | a Host with trailing blanks passes on the baseline and is refused by the modular app |
| start-up checks | `BeanFactoryPostProcessor`, five properties | `InitializingBean`, `server.address` | `InitializingBean`, `server.address` and `slow-ms` | modular refuses a bad mode or timeout with a message naming the property before wiring fails |
| message text of a request-shape error | may echo an unknown property name | fixed text | fixed text | section 4.6 |
| injected failure | subscriber failure recorded, order answers 201 | 500 `order_failed`, order stuck `CONFIRMED`, stock reserved, no log | FAIL mode 503 inside controller methods | different failure semantics (pinned by `BaselineFlawTest` and S07-07) |
| other framework 4xx | 400 `invalid_request` (406 keeps status 406) | per its handler | `request_error` | the contract does not define them |

### 4.14 Transport: cleartext on loopback (T-14)

Every call is cleartext HTTP on 127.0.0.1: the client to the apps, the monolith to the service, the scripts to everything. On a single-user loopback the OS boundary is the protection and TLS would add certificate handling without a threat that it removes; the moment any listener leaves loopback (which `StartupChecks` refuses) or a second user shares the machine, cleartext is wrong. The remote client would need `https`, a trust store and host-name verification, and the loopback URL rule of `StartupChecks` would have to be replaced by an allow-list of service names (section 12).

## 5. Controls table: where each control lives and which test covers it

| ID | Control | Where | Test or scenario |
|---|---|---|---|
| K-01 | loopback bind, refused otherwise | `StartupChecks` of the three apps, `application.properties`, `scripts/start.sh` | `refusesAnyServerAddressButExactlyTheIpv4Loopback`, the service's `onlyExactlyOneTwentySevenDotZeroDotZeroDotOneIsAcceptedAsServerAddress`, S07-12 |
| K-02 | the remote URL must be loopback, no user info, no path | `StartupChecks.isLoopbackHttpUrl` | `remoteModeRefusesEveryNonLoopbackOrMalformedUrl`, S07-12 |
| K-03 | timeouts bounded 100..10000 ms; connect 500 ms and request 2000 ms by default | `StartupChecks`, `HttpFulfilmentPort` | `refusesTimeoutsOutsideOneHundredToTenThousandMillisecondsOrMissing`, `aSlowServerBeyondTheReadTimeoutIsGivenUpOnWithinABound`, S07-10, S07-12 |
| K-04 | an unknown fulfilment mode is refused naming the property (two lines of defence) | `StartupChecks`, `PortSelection.unsupportedFulfilmentMode` | `refusesAnUnknownOrMissingMode`, `anUnsupportedModeIsRefusedWithAMessageThatNamesTheProperty`, S07-12 |
| K-05 | lab flag off: 404 for every method and path under `/lab`, before the guard | `LabGuard.check`, `LabGuardFilter`, `@ConditionalOnProperty` on `LabController` | `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `ModularLabOffTest`, the service's `LabOffTest`, S07-12 |
| K-06 | Host must be loopback with the connection port | `LabGuard.isAllowedHost` and the copies | `hostMustBeALoopbackNameWithTheConnectionPort`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck`, S07-02, S07-12 |
| K-07 | lab POST needs `X-OrderTown-Lab: 1` | `LabGuard.hasLabHeader` and the copies | `postNeedsTheLabHeaderWithTheExactValueOne`, `labPostWithoutTheLabHeaderAnswers400AndChangesNothing`, S07-02 |
| K-08 | strict JSON: duplicates, trailing tokens, unknown properties, types, integral int | `ApiJson`, `OrderRequestParser`, `JsonSupport`, `StrictBodyReader` | the contract tests of section 4.5, `parseObjectRejectsEveryBadShape`, `requiredIntAcceptsOnlyIntegralNumbersThatFitAnInt`, S07-02 |
| K-09 | media type `application/json` in UTF-8, judged before the body | `ApiJson.requireJsonUtf8`, `StrictBodyReader.requireJsonContentType` | `nonJsonMediaTypeAnswers415`, `contentTypeMustBeJsonAndCharsetMustBeUtf8`, S07-02 cases 32 and 33 |
| K-10 | body cap 16 KiB, read with one extra byte | `ApiJson.MAX_BODY_BYTES`, `OrderRequestParser.readBody`, `StrictBodyReader.readLimited` | `parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies`, the service's `bodiesUpToTheLimitAreReadAndLargerOnesAreInvalidRequest` |
| K-11 | one three-field error body, generic 500, no stack to the client | `ApiExceptionHandler` of the three apps | `anUnexpectedExceptionIs500InternalErrorWithoutAnyDetail`, `everyErrorBodyHasExactlyStatusErrorMessageInOrder`, S07-02 |
| K-12 | the remote client never follows redirects, uses no proxy, reads at most 64 KiB, requires the fields, rejects another order's receipt, never copies a response body into a message | `HttpFulfilmentPort` | the 20 `HttpFulfilmentPortAdapterTest` tests |
| K-13 | the HTTP client is used by exactly one class | rule MR6 | `mr6HttpClientOnlyInTheRemoteAdapter`, `mr6FailsWhenOrderingUsesTheHttpClient` |
| K-14 | consumers are idempotent (event id and state), failures are isolated | subscribers, `InProcessEventBus.deliver` | S07-06, S07-07, `ModularBehaviourTest` |
| K-15 | the stock invariant: all or nothing, one lock, never below zero | `InMemoryInventory.reserve` | S07-03, `consistencyStaysTrueAfterAMixOfAcceptedAndRejectedOrders` |
| K-16 | the scrubbed environment of the JVMs started by the scripts, and the pid check before a stop | `scripts/start.sh`, `scripts/stop.sh`, `lib.sh` | S07-12 (refusal runs remove ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*`, `OT_*`, `JAVA_TOOL_OPTIONS`) |

## 6. Abuse cases

Expected results are PREDICTED from reading the code; none was run. "Succeeds" means the abuse works: a documented gap, not a test.

| ID | Attack | Expected result (PREDICTED) | Control | Test or scenario |
|---|---|---|---|---|
| AC-01 | `GET /lab/info`, `POST /lab/reset`, `POST /lab/fail?listener=none` with the lab flag off | 404 `not_found` in the contract body, also with a hostile Host and without the header | K-05 | S07-12, `ModularLabOffTest` |
| AC-02 | `Host: evil.example:20701` on a lab request (flag on) | 403 `forbidden_host`, nothing changes | K-06 | S07-02, S07-12 |
| AC-03 | `Host: 127.0.0.1:1` (right name, wrong port) on a lab request | 403 `forbidden_host` | K-06 | S07-02, S07-12 |
| AC-04 | `POST /lab/reset` without the header, with `X-OrderTown-Lab: 0`, or from a form POST | 400 `lab_header_required`; the shop is unchanged | K-07 | S07-02, S07-12 |
| AC-05 | `POST /lab/reset` with the header and a correct Host, from any local process | 200: SUCCEEDS (the guard is not authentication) | none: gap (4.2) | S07-02 (the accepted request) |
| AC-06 | a hostile page sends `POST /api/v1/orders/ORD-000001/cancel` | likely SUCCEEDS for a `CONFIRMED` order (a simple request: UNVERIFIED browser behaviour) | none: gap (4.3) | not a test |
| AC-07 | a hostile page sends `POST /api/v1/orders` as `text/plain` | 415 `unsupported_media_type`, no order | K-09 | S07-02 case 32 |
| AC-08 | a rebinding page (name rebound to 127.0.0.1) reads `/api/v1/orders` and places orders | SUCCEEDS (no Host check outside `/lab`) | none: gap (4.3) | not a test |
| AC-09 | body with a duplicate property, a trailing token, an unknown property, a string or fractional or exponent quantity, invalid UTF-8 | 400 `invalid_request`, nothing reserved or stored | K-08 | S07-02 cases 09 to 23, contract tests |
| AC-10 | a body of 20000 bytes | 400 `invalid_request` without parsing | K-10 | `parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies` |
| AC-11 | quantity 0, -1 or 101; the same product twice; six lines; an unknown product; a product whose stock is too low | 422 `invalid_quantity`, 422 `invalid_lines`, 404 `product_not_found`, 422 `insufficient_stock`; nothing reserved | K-08, K-15 | S07-02, S07-03 |
| AC-12 | ten parallel orders for the single P2 unit | exactly one 201 and nine 422; P2 never below 0; consistent | K-15 | S07-03 |
| AC-13 | an id with quotes, spaces or 33 characters, or an order id with the wrong digits | 400 `invalid_request` or 404; the value is never part of a query (there is none) | K-08 | S07-02 |
| AC-14 | start with `--ordertown.fulfilment.mode=bogus`, a timeout of 5 ms, `--server.address=0.0.0.0`, or a remote URL with a path or a non-loopback host | the JVM refuses to start, non-zero exit, a message that names the property and not the value | K-01 to K-04 | S07-12 |
| AC-15 | the fulfilment service answers 500, 503, malformed JSON, a huge body, a receipt for another order, or never answers | `FulfilmentUnavailableException`; the order stays `INVOICED`; the client still gets 201; no stack, no body copied | K-12 | S07-10, `HttpFulfilmentPortAdapterTest` |
| AC-16 | a process squats on 20703 and answers a well-formed receipt | the monolith records a shipment that never happened: SUCCEEDS (no authentication of the service) | none: gap (4.8) | not a test |
| AC-17 | a POST to the service's `/api/v1/shipments` from any local process or rebinding page | SUCCEEDS for a JSON request (a shipment appears for an order id the monolith never issued) | none: gap (4.8) | not a test |
| AC-18 | arm a failing listener, order, cancel, disarm, `redeliver-failed` | an invoice for a `CANCELLED` order, `consistent` false (the lab hazard of item 18) | detector only | S07-08 Part B, `ModularBehaviourTest` |
| AC-19 | redeliver the whole log and `OrderConfirmed` twice | one invoice, ignored counters grow | K-14 | S07-06 |
| AC-20 | place orders until the stock is gone | 422 for every later order; no oversell | K-15 | S07-03 |
| AC-21 | a slow service plus several parallel orders | the orders queue behind the bus lock, each 201 `INVOICED` after about k x 2 s (PREDICTED), threads held | partial: timeouts only | S07-10 covers one order; P-04 of [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| AC-22 | enumerate `ORD-000001`, `ORD-000002`, ... and the lists | every order, invoice and shipment is readable | none: gap (4.1) | not a test |
| AC-23 | a request with an unknown property whose name is 16000 characters | 400 `invalid_request` with the name echoed in the message (modular only) | none: doubt (4.6) | not a test |

## 7. Supply chain and build

The three `pom.xml` files use `spring-boot-starter-parent` 4.0.0 (UNVERIFIED, check C-01, 17 section 8 item 9: Spring Boot 4.0.0 could not be resolved on the generation machine, and Spring Modulith is not used because Modulith 2.x for Boot 4 could not be checked), Java 21, `spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test` (test scope) and, in the modular app, `com.tngtech.archunit:archunit:1.4.1` in test scope (the core library only; UNVERIFIED, check C-02); the contract sources of `contract/` are added to each app as a test source root by `build-helper-maven-plugin` 3.6.0 (UNVERIFIED, check C-03; 17 section 8 item 8: the shared folder is a coupling point). There is no Spring Security, no Mockito, no JPA, no database driver, no HTTP client library (the JDK `java.net.http` is used), no Maven wrapper, and no Spring Modulith.

The first build needs internet access and executes plugin and dependency code from Maven Central on your Mac. `scripts/test.sh` restricts the Maven arguments you can pass after `--` to `-Dname=value` and the flags `-q -B -e -o` (nothing that could point Maven at another pom or settings file), validates the `--tests` pattern, and removes ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*` and `FULFILMENT_*` variables first; `build.sh` skips test compilation (`-Dmaven.test.skip=true`, 17 section 8 item 15). `stop.sh` signals only the pid recorded in `.run/<app>.pid`, only after checking that the command line names the expected jar, and never uses `pkill` or `killall`. `tools/Coupling.java` is a single-file JDK source program: it needs no dependency, opens no network connection and writes no file, but running `java tools/Coupling.java` executes that source on your machine, so read it first like any script (it reads `src/main/java` and `src/test/java` of the paths you pass and treats them as text). Downloaded or extracted archives are untrusted data: put them in their own new, empty folder and never run a build tool from inside such a folder.

Not done: dependency and licence scanning, a dependency lock or BOM check beyond the Boot parent, a software bill of materials, signed artefacts, a pinned JDK vendor, a check of the Maven Central checksums. Production: all of those in CI, a patch policy for Spring and the embedded Tomcat, and a policy for the base image if a container is ever used (there is no Docker in this week).

## 8. Decisions with options (safest default first)

These are the open security decisions of the laboratory. Under the project rule for uncertain security choices, each lists the options, labels the safest default and records the trade-off. This documentation proceeds with the safest default as a RECOMMENDATION and changes no code. No option below needs a secret in the repository: where a future option needs a credential, it is generated per run into a mode 600 file under `.run/` (git-ignored), is never put on a command line and is never committed.

| ID | Decision | Options | Safest default (recommended) | Trade-off |
|---|---|---|---|---|
| D-01 | authentication and authorisation of the API | (A) none (today); (B) a per-start API key in a mode 600 file under `.run/`, compared in constant time, required on `/api/v1/**` and `/lab/**` (not on `/actuator/health`); (C) OAuth 2.0 / OpenID Connect for customers, per-customer authorisation (a caller may only read and cancel its own orders) and mutual TLS between services | C for anything real; B for the lab on a shared machine | B changes every script, scenario and the contract client (they would read the key from the file) and gives no per-customer identity; C needs infrastructure the lab does not have; A is the simplest and matches every existing scenario and the contract suites |
| D-02 | close the browser gaps of section 4.3 on the business API | (A) leave as is: documented, lab-only, loopback (today); (B) extend the Host check to EVERY path (not only `/lab/**`), so a rebinding page is refused everywhere; (C) B plus a required custom header (or a body the contract already needs) on every state-changing POST, including `POST /orders/{id}/cancel`, so a simple cross-site request cannot change state | B, then C | B and C change the filter and its tests and the scenarios that call the API from `curl` without a Host override (none do: `curl` sends the right Host); C changes the HTTP contract (a new required header) and therefore every client and both apps, the baseline included; A costs nothing and matches the contract as written |
| D-03 | authenticity of the fulfilment service | (A) none, loopback URL only (today); (B) a per-start shared key in a mode 600 file under `.run/` that the monolith sends and the service checks, plus the Host check; (C) mutual TLS with short-lived certificates and a service identity check | C in production, B for the lab | B adds a header to the extraction contract (a backward-compatible addition for a tolerant reader, but a required header on the service side breaks old callers: evolve it like `estimatedDeliveryDays`, optional first) and key handling to the scripts; C needs certificate infrastructure; A is the simplest and is what S07-09 to S07-11 assume |
| D-04 | request limits | (A) a body cap and bounded client timeouts only (today); (B) a per-client token bucket in a filter, a bounded queue in front of the bus lock with a fast 503 when it is full, and pagination on the list endpoints; (C) limits at a gateway plus a bulkhead per downstream | B, then C | B needs a client identity (D-01) to be per client; any limit changes the timing assertions of the concurrency scenarios and must answer with a clear status (429 or 503) that the contract does not define today |
| D-05 | echoing request text in error messages | (A) keep the modular unknown-property message (today); (B) a constant message for every request-shape error, as the service and the baseline do; (C) B plus a reviewed list of the few messages that carry a value | B | B changes one line of `ApiJson.requireOnlyFields` and its test; it removes the only reflection of attacker text; the contract compares status and `error` only, so no client breaks |
| D-06 | causal ordering of redelivery (item 18) and the lost-event window (item 3) | (A) the lab redelivery as is, with the consistency report as the detector (today); (B) consumers check the order state before acting (billing refuses to invoice a cancelled order even when it has not seen the cancel event) and redelivery goes per order with the cancel first; (C) a transactional outbox with ordered per-order delivery, event versions and a compensating void | C for a real system, B as the next lab exercise | B is a code change in `BillingSubscriber` and the order API; C needs a database (ADR-015: the data-ownership next step) |
| D-07 | transport security | (A) cleartext on loopback (today); (B) TLS on the apps with a local development certificate and host-name verification on the remote client; (C) TLS terminated at an ingress, mutual TLS between services | B if anything leaves the single-user Mac; C for production | B adds certificate generation and trust handling to the scripts and replaces the loopback URL rule; nothing here makes cleartext on a single-user loopback worse than the OS boundary already is |

## 9. Control-to-item mapping (17 section 8 items 1 to 26; items 27 to 40 are listed in 17 section 8 and not mapped here, those with a security reading are 30, 37, 38, 39 and 40)

| Item | Security reading | Where in this document |
|---|---|---|
| 1 | the shop is tiny and the modules cost more structure than they save | not a security matter (more files, not more controls) |
| 2 | all state is in memory and volatile | 4.7 (integrity after a restart is not promised), 4.10 |
| 3 | no outbox, a crash between a change and the publish loses the event | 4.7, 4.9, D-06 |
| 4 | eventual consistency: `CONFIRMED` after a 201, stock held by a failed `inventory` listener | 4.7, 4.10 (stock hoarding), 4.2 (what the failure switch can do) |
| 5 | no authentication or authorisation on any endpoint; the guard is not authentication | 4.1, 4.2, 4.3, D-01, D-02 |
| 6 | ArchUnit sees static dependencies only | 4.12 |
| 7 | ArchUnit probes must import both ends; empty selections UNVERIFIED | 4.12 |
| 8 | the shared contract sources are a coupling point of the builds | 7 |
| 9 | Spring Boot 4.0.0 and Modulith unverified | 7 |
| 10 | the remote client has no retry, no circuit breaker | 4.8, 4.10, D-04 |
| 11 | the service duplicates the shipment rules, and so also the strict reader and the lab guard | 4.13 (three copies of one rule can drift; only the contract suites and S07-09 catch it) |
| 12 | `ShipmentContract` covers the service over HTTP, not the in-process port | 4.8 |
| 13 | the baseline is deliberately flawed | 4.13 (never copy it) |
| 14 | the Coupling tool counts text | 7 (the tool opens no network connection and writes no file) |
| 15 | scripts target macOS; `build.sh` skips test compilation | 7 |
| 16 | a rejected order may burn an id | 4.1 (ids are sequential and enumerable; a gap reveals a rejected order, a minor information leak) |
| 17 | one bus-wide lock and one inventory lock serialise every order | 4.10, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| 18 | redelivery is not causally ordered | 4.9, D-06 |
| 19 | the two apps differ on the id after a rejection | 4.13 (a parity difference the contract does not test) |
| 20 | `/lab/consistency` can show a transient mismatch | 4.7 (a detector, not a guard) |
| 21 | the service in FAIL mode answers 405 for a wrong method | 4.8 |
| 22 | the 64 KiB cap is checked after buffering; the timeout covers the headers only | 4.8, 4.10 |
| 23 | `BillingSubscriber` marks the event processed before it publishes | 4.9 |
| 24 | the local port and the service differ on a repeated `orderId` with other lines | 4.8 |
| 25 | `ApiJson` carries extra helpers inside the framework-free shared kernel | 4.12 (framework code in the kernel, exempted by MR4) |
| 26 | Boot's error controller answers protocol-level errors in its own shape | 4.6 |

## 10. What the tests prove about security, and what they do not

The tests, once run, are written to prove: the lab guard decisions (flag first, then Host, then header) for every method, with a disguised path; the 404 of every lab endpoint with the flag off; the start-up refusals and that their messages name the property and never the value; the strict JSON rules; the media type and size limits; the contract error body for every failure and the generic 500; the remote client's handling of every bad answer without leaking a body; idempotent consumers; the stock invariant under a race; and, through the boundary rules, that no module reaches into another module's internals and that the HTTP client lives in one class.

They do NOT prove: any access control (there is none); that a browser refuses a cross-site request (no test sends a browser request); that the guard cannot be bypassed by a path spelling the tests did not think of (the modular `isLabPath` normalises percent-encoding, path parameters, repeated slashes and dot segments, and the service relies on the container's normalisation: UNVERIFIED for Tomcat 11, verify on the Mac); that Tomcat's own limits (headers, connections, slow clients) hold; that the service is the real service (section 4.8); the behaviour under load (no test asserts speed or capacity); or anything about dependencies (no scan ran). A green architecture test is not a security review (section 4.12). All counts are PREDICTED to pass and none was executed.

## 11. Verification commands

All commands touch 127.0.0.1 only and send no secret. Verify on the Mac; every expected result is PREDICTED.

```bash
# working directory: week-07 ; build once: bash scripts/build.sh all
# 1. lab OFF (the default): every /lab path answers 404 not_found, also with a hostile Host and without the header
bash scripts/stop.sh all ; bash scripts/start.sh --app modular
curl -s -i http://127.0.0.1:20701/lab/info                                              # expect 404 {"status":404,"error":"not_found",...}
curl -s -i -X POST http://127.0.0.1:20701/lab/reset                                     # expect 404 (the flag is judged before the guard)
curl -s -i -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/info                # expect 404, not 403

# 2. lab ON: the guard (Host first, then the header for POST)
bash scripts/stop.sh all ; bash scripts/start.sh --app modular --lab
curl -s -i -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/info                # expect 403 forbidden_host
curl -s -i -H 'Host: 127.0.0.1:1' http://127.0.0.1:20701/lab/info                       # expect 403 forbidden_host
curl -s -i -X POST http://127.0.0.1:20701/lab/reset                                     # expect 400 lab_header_required
curl -s -i -X POST -H 'X-OrderTown-Lab: 0' http://127.0.0.1:20701/lab/reset             # expect 400 lab_header_required
curl -s -i -X POST -H 'X-OrderTown-Lab: 1' -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/reset   # expect 403 (the host is judged first)
curl -s -i -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/reset             # expect 200 {"status":"reset"}
curl -s -i 'http://127.0.0.1:20701/lab/%2e%2e/lab/info'                                 # a disguised path: expect the guard to treat it as a lab path (verify on the Mac)

# 3. strict input: every line expects a 4xx with the three-field body and nothing stored
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: text/plain' -d '{}'                      # expect 415
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2.5}]}'   # expect 400 invalid_request
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","customerId":"C-101","lines":[]}'            # expect 400 (duplicate property)
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}]} x'  # expect 400 (trailing token)
curl -s http://127.0.0.1:20701/api/v1/orders                                            # expect {"orders":[]}

# 4. body cap: a 20000-byte body answers 400 invalid_request without being parsed
head -c 20000 /dev/zero | tr '\0' 'a' > .run/big.txt
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' --data-binary @.run/big.txt   # expect 400
rm -f .run/big.txt

# 5. the gap of section 4.3 (a bodiless POST needs no header): place an order with a failing listener, then cancel with a plain POST
curl -s -X POST -H 'X-OrderTown-Lab: 1' 'http://127.0.0.1:20701/lab/fail?listener=billing'
curl -s -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}]}'   # expect 201 CONFIRMED
curl -s -i -X POST http://127.0.0.1:20701/api/v1/orders/ORD-000001/cancel               # expect 200 CANCELLED with no header and no body: the documented gap
bash scripts/reset.sh modular

# 6. unsafe configuration is refused at start (each expects a non-zero exit and a message that names the property, never the value)
bash scripts/stop.sh all
bash scripts/start.sh --app modular --fulfilment-mode bogus
bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703

# 7. the listener address: must be 127.0.0.1:20701, never * or 0.0.0.0 (verify on the Mac: lsof flags)
bash scripts/start.sh --app modular
lsof -nP -iTCP:20701 -sTCP:LISTEN
bash scripts/stop.sh all
```

Scenarios that automate the same checks: `bash scripts/run-scenario.sh S07-02` (guard and parity), `S07-12` (refusals, lab off, guard on), `S07-10` (bounded remote failure).

## 12. What a real deployment would add

This lab shows controls that cost nothing on a laptop. A real deployment of an online shop, modular or not, needs at least:

1. identity: customer authentication (OpenID Connect), per-customer authorisation on orders (a caller reads and cancels only its own), service-to-service authentication (mutual TLS or signed tokens), and an audit trail that names the caller (D-01, D-03);
2. TLS everywhere, with certificate rotation, and no cleartext internal hop; the remote URL becomes a service name resolved by the platform, validated against an allow-list, never a free URL (D-07);
3. state-changing requests protected against cross-site use by authentication that is not ambient (a bearer token, not a cookie the browser attaches), a Host or origin check on every path, and CSRF protection where cookies are used (D-02);
4. a real data layer with owned schemas, constraints that enforce the stock invariant at the database (`reserved <= on_hand`), transactions, a transactional outbox with ordered delivery and idempotency keys for clients (ADR-015, D-06; Week 09 owns the multi-service version);
5. limits and isolation: rate limits per client, request timeouts at every hop, bounded queues and bulkheads so a slow downstream cannot hold every request thread, pagination, reservation expiry, a circuit breaker with a degraded answer and retries only with idempotency (D-04, 17 section 8 item 10);
6. secrets management for every credential (a secret manager, short-lived credentials, never an environment dump, never a repository), and logging that is structured, bounded and free of personal data, with alerting on the 5xx ratio and on stuck orders;
7. the supply chain: dependency and licence scanning, a lock or BOM, a software bill of materials, signed artefacts, a patch policy for Spring and Tomcat, and CI that runs the architecture tests and the contract suites on every change;
8. the lab endpoints REMOVED from the production artefact (not merely disabled), or served on a separate management network with real authentication, never reachable from the public side;
9. a security review of the module boundaries as a trust assumption: a modular monolith shares one process, so a compromised module owns every module; where that is not acceptable the answer is a process boundary with an authenticated channel, which is a reason to extract (ADR-016), not a property that ArchUnit provides.
