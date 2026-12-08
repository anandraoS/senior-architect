# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a threat model written by reading the code, the scripts and the tests. No control was exercised, no scan was run and no penetration test was made. Whether a control holds on the Mac depends on behaviour of Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 and grpc-java that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)); commands that rely on macOS tools or on that behaviour are marked "verify on the Mac". ParcelPath is a laboratory: every listener is on 127.0.0.1 and the data is a fixed fictional fixture of 100 parcels. Nothing here makes the project production-safe, and the "production checklist" in section 12 lists what a real deployment would still need. Known defects are cited only as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S04-02, S04-04, S04-08, S04-11), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [adr/ADR-007-uniform-error-model-and-input-validation.md](adr/ADR-007-uniform-error-model-and-input-validation.md), [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md), [adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md), [adr/ADR-013-loopback-token-and-lab-endpoints.md](adr/ADR-013-loopback-token-and-lab-endpoints.md), [adr/ADR-014-idempotent-courier-events-by-event-id.md](adr/ADR-014-idempotent-courier-events-by-event-id.md).

## 1. Scope, assets and rules of this document

| Asset | Where it lives | Why it matters |
|---|---|---|
| Courier token (shared secret for `POST /api/v1/parcels/{id}/events`) | generated at every start by `scripts/start.sh` (48 hex characters from `/dev/urandom`), stored in `.run/courier-token` (mode 600), passed to the JVM only as environment variable `PB_COURIER_TOKEN` | lets the holder append events and change parcel status |
| TLS keystore and its password | `.run/tls/keystore.p12`, `.run/tls/keystore.pass` (mode 600), passed to the JVM only as `PB_TLS_KEYSTORE_PASSWORD` | protects the TLS 20403 connector; self-signed (17 section 8 item 6) |
| Parcel data (fictional) | memory of the runtime | integrity of status and events; the data itself is not sensitive |
| Availability of the runtime | the Tomcat pool, the gRPC executor, the courier connection | a slow dependency or many callers can exhaust it (S04-05, S04-10) |
| Lab controls | `/lab/**` (only with `parcelpath.lab.enabled=true`) | reset the fixture and read internal counters |
| Logs and result files | `.run/logs/`, `.run/results/` | must never contain a secret |

Rules followed by the code and by this documentation (organisation rules plus the project brief): no secret in code, configuration, logs, tests, scripts or examples; no secret on a command line; secure defaults (loopback, lab off, TLS off, empty token disables updates); a security control is never disabled to make something work; external input (headers, bodies, query parameters, cursors, files read by the tools) is untrusted. The fixed test token constant in the test sources is a non-secret value for an in-process test context on an ephemeral loopback port (see "Doubts" in [10-TESTING.md](10-TESTING.md), section 16); this document does not quote it.

Reading the courier token for a manual call, without a command-line secret (standard-input curl configuration; verify on the Mac that the helper works with the macOS curl, check C-07):

```bash
# working directory: week-04; the runtime was started with: bash scripts/start.sh
. scripts/lib.sh
curl -sS -X POST "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" \
  -H 'Content-Type: application/json' \
  --data '{"eventId":"manual-evt-0001","status":"IN_TRANSIT","location":"Dune Depot","note":"manual"}' \
  -K - < <(courier_token_config)
```

`courier_token_config` prints one `header = "X-Courier-Token: ..."` line to standard output; use it only as the standard input of `curl -K -`, never in a pipeline that logs it and never with `set -x`.

## 2. Trust boundaries and data flow

```mermaid
flowchart LR
  U["Local user process (same OS user, 127.0.0.1)"] -->|"HTTP 20401 (h1 and h2c)"| R["ParcelPath MVC runtime"]
  U -->|"HTTPS 20403 (--tls only)"| R
  U -->|"gRPC plaintext 20402"| R
  U -->|"HTTP 20404"| W["ParcelPath WebFlux runtime (REST only)"]
  R -->|"ETA call, X-Request-Id and X-Deadline-Ms"| C["Courier simulator (SIMULATED dependency, 127.0.0.1:20405, no token)"]
  W -->|"ETA call"| C
  L["Lab tools (loopback guard)"] --> R
  F[".run/ files, mode 600 (token, keystore, pids, logs)"] -.-> R
```

Boundaries: (1) the machine boundary: nothing listens on a non-loopback address (REST and TLS connector through Tomcat properties, gRPC through an explicit `127.0.0.1` socket address in `GrpcServerLifecycle`, the WebFlux runtime through `server.address=127.0.0.1`); (2) the OS user boundary: any process of the same user can connect, read `.run/` and read the environment of the JVM (17 section 8 item 11); (3) the application boundary: every HTTP header, path segment, query value, cursor, JSON body and gRPC field is untrusted; (4) the dependency boundary: the courier reply is untrusted too (checked for shape and for the matching ids, not trusted blindly).

## 3. Threat model (STRIDE summary)

| ID | Threat | S/T/R/I/D/E | Short answer in this lab | Section |
|---|---|---|---|---|
| T-01 | an unauthorised client appends courier events | S, T, E | token required, constant-time compare, disabled when no token | 4.1 |
| T-02 | malformed, oversized or hostile request bodies | T, D | body limit 16384 bytes, strict reader, field rules | 4.2, 4.3 |
| T-03 | the service is reachable from other machines | S, I, E | loopback binding of every listener | 4.4 |
| T-04 | the lab endpoints are used to reset or read internal state | T, I, D | lab flag, loopback, 404 otherwise | 4.5 |
| T-05 | traffic is read or changed on the wire | I, T | TLS connector (self-signed), loopback only | 4.6 |
| T-06 | gRPC traffic is read or changed | I, T | plaintext only: accepted risk on loopback | 4.7 |
| T-07 | every parcel is enumerated through sequential ids | I | not mitigated (read endpoints are unauthenticated) | 4.8 |
| T-08 | a secret is read from the process list or files | I | environment and mode 600 files; visible to the same user | 4.9 |
| T-09 | a web page in the user's browser reaches the loopback service (DNS rebinding, cross-site requests) | S, T, I | not mitigated for the lab endpoints and the read endpoints | 4.10 |
| T-10 | the slow dependency exhausts threads and connections | D | deadline budget, bounded courier client, WebFlux pool | 4.11 |
| T-11 | error bodies reveal internals | I | uniform body, no class names or traces | 4.12 |
| T-12 | log forging or response splitting through `X-Request-Id` | T, R | accepted only when 1 to 64 of `[A-Za-z0-9_-]` | 4.13 |
| T-13 | a typo or a hostile field reaches the model | T | strict reader rejects unknown properties | 4.3 |
| T-14 | a tampered pagination cursor | T, I | opaque base64url, strict decode, 400 on tamper | 4.14 |
| T-15 | the courier client is used to call another host (SSRF) | I, T | base URL from configuration only, parcel and courier ids come from the fixture and are format-checked | 4.15 |
| T-16 | the lab tools are pointed at a remote host | T, D | loopback guard | 4.16 |
| T-17 | repudiation: nobody can tell who posted an event | R | one shared token, no identity (17 section 8 item 3) | 4.1 |

## 4. Controls, their residual risk and the defect items

Each subsection names the code that implements the control (as read), what it does, what it does not do, and a residual risk. Nothing was run.

### 4.1 Courier token (T-01, T-17)

What it does: `CourierEventController` compares the presented `X-Courier-Token` to the configured value with `MessageDigest.isEqual` over the UTF-8 bytes of both strings, so the comparison does not stop at the first different byte. The order of checks is fixed and tested (`CourierEventApiTest`): the body-size filter first (411 without `Content-Length`, 413 above 16384 bytes, decided from the header alone), then the token (401 `unauthorized`), then the parcel id, then the media type, the JSON parse and the field rules. A missing or wrong token therefore stores nothing and reveals nothing about the parcel. When the configured token is empty the endpoint answers 503 `courier_updates_disabled` for every caller, with or without a token (secure default; `SecureDefaultsTest`, `ReactiveSecureDefaultsTest`). The token is generated fresh at every start and never written to a script, a log or a result file.

What it does not do: one shared secret for all couriers, no identity per courier, no expiry, no rotation without a restart (17 section 8 item 3); `isEqual` is documented to run in time that depends only on the length of the second argument in current JDKs, but a different length can still be detected quickly (the length of the token is not secret here: always 48 hex characters; verify on the Mac JDK 21, UNVERIFIED); no lockout or rate limit, so a loopback client can guess as fast as the CPU allows (the 192-bit random value makes guessing infeasible; the brute force risk is theoretical).

Residual risk: any process of the same OS user can read `.run/courier-token` or the JVM environment (section 4.9). Production: per-courier credentials from a secret manager, short-lived tokens or mutual TLS, an audit record of who posted which event.

### 4.2 Body limit, `Content-Length` and the order of checks (T-02)

What it does: `BodyLimitFilter` rejects a POST without `Content-Length` (411 `length_required`), with a non-numeric length (400 `invalid_request`) or with a declared length above 16384 bytes (413 `payload_too_large`) before the body is read. The controller then reads at most 16384 + 1 bytes and refuses more (a lying `Content-Length` cannot make it buffer an unbounded body), and decodes strictly as UTF-8. Tests: `CourierEventApiTest` 21 to 23, `ReactiveValidationTest` 13 and 14.

What it does not do: Tomcat's own limits (header size, number of headers, request-line length, maximum HTTP/2 streams) are at Boot defaults and were not tuned or tested (17 section 8 item 14); rejections made by Tomcat before the servlet use Boot's error body, not the contract body, and carry no request id (17 section 8 item 16); there is no limit on the NUMBER of requests (no rate limiting).

Residual risk: a slow-body (slowloris style) client can hold a handler thread until Tomcat's connection timeout. Production: connection and header timeouts, a reverse proxy or gateway with request limits, rate limiting per client.

### 4.3 Strict reader and field rules (T-02, T-13)

What it does: the event body is parsed as a JSON tree and checked field by field: unknown properties give 400 `invalid_request`, missing required properties, wrong types (no coercion of a number into a string), and the rules `eventId` `^[A-Za-z0-9._-]{8,64}$`, `status` one of the three exact upper-case names (CREATED is never postable), `location` `^[A-Za-z0-9 .,'-]{1,60}$`, `note` at most 200 characters without control characters. Parcel ids use `^PP-[0-9]{6}$` with look-alike characters refused (`ParcelIdTest` pins the trailing newline and the Arabic-Indic digit). Query values are exact: `limit` 1 to 100, `status` exact upper-case, `X-Deadline-Ms` 1 to 5000.

Trade-off: the strict reader makes request-side evolution non-additive for a client that sends a new field to an old server (17 section 8 item 12): this is a deliberate choice of typo detection over tolerance (the response side stays tolerant, S04-11). The WebFlux runtime parses raw bytes, so Jackson also accepts UTF-16 and UTF-32 bodies there while MVC decodes strictly as UTF-8 (17 section 8 item 23); the fields are still checked after decoding, so this is a parity gap, not a bypass of the rules.

Residual risk: the field rules prevent markup and control characters in what is stored, but any consumer that renders `location` or `note` must still encode on output. Production: output encoding, a schema validator generated from one source of truth.

### 4.4 Loopback binding (T-03)

What it does: Tomcat `server.address=127.0.0.1` (`application.properties` of both runtimes), the additional TLS connector `address` property set to `127.0.0.1` in `TlsConnectorConfig`, the gRPC server bound to `new InetSocketAddress("127.0.0.1", port)`, the courier simulator on 127.0.0.1:20405. Tests: `SecureDefaultsTest.thePackagedDefaultIsLoopbackToo` and `ReactiveSecureDefaultsTest.theServerIsBoundToTheLoopbackAddress` read the effective property; no test opens a socket from a non-loopback address (impossible on one host) and none checks the gRPC or TLS bind by connecting (10-TESTING section 9). The check `lsof -nP -iTCP -sTCP:LISTEN | grep -E ':(20401|20402|20403|20404|20405)'` should show only 127.0.0.1 (verify on the Mac, C-16).

Residual risk: a property override (`SERVER_ADDRESS`) would change the binding of Tomcat; `scripts/start.sh` unsets `SERVER_*` and the other prefixes before starting so an ambient variable cannot do so (item 27 is the related FIXED script bug), but nothing in the application refuses a non-loopback `server.address`. Production: bind to the private interface behind a gateway, not to all interfaces, and enforce network policy outside the process.

### 4.5 Lab endpoint guard (T-04)

What it does: `LabController` exists only with `parcelpath.lab.enabled=true` (`@ConditionalOnProperty`). Without it every method on `/lab/**` is answered by `LabDisabledController` with the uniform 404 `not_found` (tested for GET, POST, PUT and DELETE). The lab-only flawed baseline `parcelpath.lab.unbounded-courier` is refused at startup without lab mode (`StartupChecks`). The effective settings endpoint never includes the token or the keystore password. The lab endpoints are not counted in the statistics. The actuator exposes only `health` (no details) and `metrics`; `env`, `beans`, `heapdump`, `shutdown` and the others answer 404 (tested).

What it does not do: `/lab/**` has no token, only loopback and the flag; the guard is the flag (ADR-013, 17 section 8 item 13). It is a laboratory switch, not an authentication mechanism, and the POST endpoints change state (`/lab/reset`, `/lab/stats/reset`).

Residual risk: see section 4.10 (a browser can reach a loopback service). Production: no lab endpoints at all; build them out of the artefact or protect them with a separate management port, authentication and network policy.

### 4.6 TLS with a self-signed certificate (T-05)

What it does: with `--tls` an additional connector listens on 127.0.0.1:20403 with TLS 1.3 and 1.2 only (no 1.1, no 1.0), ALPN `h2` and `http/1.1`, a PKCS12 keystore generated by `scripts/tls-setup.sh` with a random password stored in a mode 600 file and passed to the JVM through `PB_TLS_KEYSTORE_PASSWORD`. Clients trust the certificate by passing the PEM (`curl --cacert`, `connbench --cacert`); `TlsTest` pins that the default trust store rejects it, that plaintext to the TLS port does not succeed and that a TLS 1.2 client works. The runtime refuses to start with TLS enabled and no keystore path or password (`StartupChecks`).

What it does not do: the certificate is self-signed and valid for 30 days, has no revocation and no rotation drill (17 section 8 item 6); TLS 1.1 refusal is only weakly tested (a JDK client may refuse before contacting the server; S04-08 repeats it with `openssl` when the local build supports `-tls1_1`); no mutual TLS; no HSTS or cipher policy beyond the JDK defaults; the WebFlux runtime has no TLS connector (17 section 8 item 4). The PEM is a public certificate, not a secret; the keystore holds the private key and is protected only by file mode 600 and the same-user boundary.

Residual risk: a script or developer that disables certificate verification (curl `-k`, a trust-all `SSLContext`) to "make it work" removes the protection; this project never does it (the tools accept only the given PEM) and the documentation forbids it. Production: certificates from a managed authority (ACM, Key Vault, Certificate Manager), automatic renewal, TLS terminated at the load balancer or mesh, mutual TLS between services (see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

### 4.7 gRPC without TLS (T-06)

What it does: the gRPC server is plaintext on 127.0.0.1:20402, with a maximum inbound message of 65536 bytes (`RESOURCE_EXHAUSTED` above, tested), no keep-alive or connection-age tuning is configured (UNVERIFIED), errors carry the REST error code in the `error-code` trailer and never an exception text, and there is no reflection service (use the `.proto` file with a client).

What it does not do: gRPC over TLS and mutual TLS are not demonstrated (17 section 8 item 5); there is no authentication on the gRPC methods (the read-only methods are open, like the REST reads); the call count is unlimited.

Residual risk: any local process can call the three read-only methods and read parcel data; the data is fictional and loopback is the only boundary. Production: TLS or mutual TLS on every gRPC hop (often in a mesh), per-method authentication (JWT in metadata), per-client quotas, deadlines required on every call.

### 4.8 Enumeration of sequential ids (T-07)

Tracking, history and list are unauthenticated and the ids are sequential (`PP-000001` to `PP-000100`), so every parcel can be read by a loop; the list endpoint even returns them all (17 section 8 item 2). The 404 for a well-formed unknown id (`PP-000000`, `PP-000999`) lets a client learn which ids exist. Tests prove correctness of the 400 versus 404 split, not resistance to enumeration.

Residual risk: accepted for a laboratory with fictional data. Production: unguessable tracking numbers (random, long, with a check digit), authorisation that ties a request to the owner or to a signed link, rate limiting and anomaly detection on 404 bursts, and a policy for what a list endpoint may return.

### 4.9 Secrets in the process list and in files (T-08)

What it does: the token and the keystore password never appear on a command line: `start.sh` generates them, writes the token to `.run/courier-token` and passes the values through the environment of the Java process only; curl calls use the standard-input configuration (`-K -`); `umask 077` makes `.run/`, results, logs and tokens readable by the user only (the directory is mode 700); logs name property names, never values; the effective-config endpoint omits both secrets; error messages name the property, never the value (`StartupChecks`).

What it does not do: the environment of a running JVM is visible to the same OS user through `ps eww` and to anyone with `root`; `.run/` files are readable by the same user (17 section 8 item 11; check C-17 prints names only). Spring relaxed binding means ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` variables can change settings, which is why `start.sh` and `test.sh` scrub them (C-19).

Check without printing a value (verify on the Mac):

```bash
# working directory: week-04; prints only the NAMES of PB_ variables in the JVM environment, never their values
ps eww -p "$(cat .run/tracking.pid)" | tr ' ' '\n' | grep -o '^PB_[A-Z_]*' | sort -u
ls -l .run/courier-token .run/tls 2>/dev/null     # modes only (expect -rw-------)
```

Residual risk and options: see section 8, decision D-03. Production: a secret manager with workload identity, secrets mounted as files or injected at run time with short lifetimes, no secret in environment dumps or crash reports.

### 4.10 DNS rebinding and cross-site requests to a loopback service (T-09)

What it does: nothing specific. The Host header is not validated (17 section 8 item 13) and there is no CORS configuration, so a browser denies a cross-origin page from READING a response; simple cross-site requests can still be SENT. Courier event posts need the custom header `X-Courier-Token` (which forces a preflight that the server does not grant) and a JSON content type, so they are not a CSRF target. The read endpoints answer GET without any credential, so a web page the user opens could cause the browser to request them but could not read the answers, unless DNS rebinding makes the attacker's host name resolve to 127.0.0.1 (then the page is same-origin to the service and can read everything that needs no credential).

Additional observation, not listed in 17 section 8: the lab POST endpoints (`/lab/reset`, `/lab/stats/reset`, and the simulator's `/courier/config` and `/courier/stats/reset`) need no header and no body, so a cross-site form post or a request without a preflight could trigger them from a web page while lab mode is on. The effect is limited to resetting the fictional fixture and the counters or changing the simulator delay (an availability and integrity nuisance, no data loss that matters), and it exists only while the lab flag is on.

Residual risk: accepted for the lab. Production: validate the Host header against an allow-list, bind to named interfaces, require a token on state-changing management endpoints, disable the lab surface, use `SameSite` cookies and CSRF tokens where cookies exist, and never rely on "it is only on localhost".

### 4.11 Availability: bounded waiting (T-10)

What it does: the ETA path is bounded by a deadline budget (`X-Deadline-Ms` 1 to 5000, default 1000; courier timeout `max(1, remaining - 50)` ms, connect timeout 200 ms), so a stuck courier cannot hold a request longer than the budget; gRPC and WebFlux cancel the courier call when the client goes away; the WebFlux client has its own connection pool (512 connections, 1024 pending, 10 s acquire, 10 s idle; item 28 FIXED); the flawed unbounded baseline exists only in lab mode and only to demonstrate the damage (S04-05); the tracking, history and list paths do not touch the courier, so a stuck ETA does not slow them as long as threads are not exhausted (`EtaTimeoutTest.trackingStaysFastWhileAnEtaCallIsStuck`, and the pool caveat of [11-PERFORMANCE.md](11-PERFORMANCE.md) E-08).

What it does not do: MVC REST does not cancel the courier call on client disconnect (17 section 8 item 7), so abandoned requests keep a thread until the budget ends; there is no bulkhead (no limit on concurrent courier calls), no rate limit, no load shedding, no circuit breaker; the courier simulator ignores `X-Deadline-Ms` (17 section 8 item 15).

Residual risk: an attacker (or a bug) sending many ETA requests with a long deadline can occupy the Tomcat pool for up to the budget each; the upper bound of 5000 ms limits the damage per request, not the number of requests. Production: bulkheads per dependency, a bounded queue with 429 or 503, circuit breakers, retry budgets, autoscaling with limits.

### 4.12 Error bodies without internals (T-11)

What it does: every handled error uses `{"status","error","message"}` with fixed message texts; unhandled exceptions are mapped to a generic 500; tests (`SecureDefaultsTest` 6 with nine forced error paths, `ReactiveSecureDefaultsTest` 13 with eight, and the contract suite for every error) assert that no class name, package, stack line or framework text appears. gRPC errors carry only the status code, a short message and the `error-code` trailer.

What it does not do: errors raised by Tomcat before the servlet use Boot's body and could contain framework wording (17 section 8 item 16; the content was not checked); the message texts differ between the runtimes (17 section 8 item 18), so clients must rely on status and `error` code.

### 4.13 Request id handling (T-12)

An incoming `X-Request-Id` is echoed only when it has 1 to 64 characters of `[A-Za-z0-9_-]`; anything else is replaced by a generated UUID, so no newline, space or other control character can reach a log line or a response header. Tests: `RestApiTest` 6 to 8, `ReactiveRestApiTest` 5. The id is forwarded to the courier and never contains user data beyond what passed the rule.

### 4.14 Cursors (T-14)

Cursors are base64url texts of `h1:<seq>` or `l1:<id>`; decoding is strict (canonical digits, positive, within range, no padding, correct prefix, bounded length) and every failure is 400 `invalid_cursor`. A cursor is NOT a security token: it is not signed, a client can construct one for any valid position, and that is the intended behaviour (keyset pagination). Never put an authorisation decision into a cursor. `CursorTest` pins 8 tamper and range cases; the list cursor assumes ids are never deleted (17 section 8 item 10).

### 4.15 Outbound call to the courier (T-15)

The courier base URL comes from configuration and `StartupChecks` requires an http or https URL with a host; the path is built from a parcel id that passed `^PP-[0-9]{6}$` and a courier id from the fixture (format `^CR-[0-9]{2}$`), so request data cannot redirect the call to another host or path; the courier reply must have the right shape and the matching ids or the answer is 502. The courier URL has no credentials and the simulator has no token, so no secret is sent to it.

Residual risk: production couriers need authentication and TLS toward the dependency, and the base URL must be controlled by deployment configuration only.

### 4.16 Lab tools loopback guard (T-16)

`Loopback` accepts only the hosts `127.0.0.1` and `localhost` for `--base`, `--rest`, `--target` and `--grpc` (`CliDispatchTest` 12 to 14: userinfo tricks such as `127.0.0.1@example.com` and suffix tricks such as `127.0.0.1.example.com` are refused, and no socket is opened). The load tools can therefore not be used as a stress tool against another machine by mistake; `localhost` could resolve to another address on a manipulated host file (the same-user boundary). `grpc-call` accepts any identifier-shaped parcel id so that S04-02 can send malformed ids (item 25 FIXED); the other tools keep the strict check. The tools print only `key=value` lines and never echo a bad option value.

## 5. Abuse cases

| ID | Abuse | Expected behaviour (PREDICTED) | Evidence (test or scenario) |
|---|---|---|---|
| AC-01 | POST an event with no token | 401 `unauthorized`, nothing stored | `CourierEventApiTest` 1; S04-02 |
| AC-02 | POST with a wrong token of the right length | 401 | `CourierEventApiTest` 2 |
| AC-03 | POST a 20 MB body with `Content-Length` | 413 before the body is read | `CourierEventApiTest` 22, 23 |
| AC-04 | POST chunked, no `Content-Length` | 411 `length_required` | `CourierEventApiTest` 21 |
| AC-05 | POST JSON with an unknown property `isAdmin` | 400 `invalid_request`, nothing stored | `CourierEventApiTest` 7 |
| AC-06 | post a markup string in `location` | 400 `invalid_request` | `CourierEventApiTest` 10 |
| AC-07 | replay the same event id with other content | 409 `event_id_reused` | `CourierEventApiTest` 18 |
| AC-08 | deliver a parcel, then post more events | 409 `invalid_transition` | `CourierEventApiTest` 19, 20 |
| AC-09 | `X-Request-Id` with a newline or 200 characters | replaced by a UUID | `RestApiTest` 8 |
| AC-10 | tracking id `PP-000001\n` or with Arabic-Indic digits | 400 `invalid_parcel_id` | `ValidationTest` 2, `ParcelIdTest` 2 |
| AC-11 | tampered cursor, list cursor on history | 400 `invalid_cursor` | `CursorTest`, `ValidationTest` 6 and 7 |
| AC-12 | `X-Deadline-Ms: 99999999999999999999` | 400 `invalid_deadline`, courier not called | `ValidationTest` 9 |
| AC-13 | call `/lab/reset` on a normal start | 404 `not_found` | `SecureDefaultsTest` 1 |
| AC-14 | request `/actuator/env`, `/actuator/heapdump` | 404 | `SecureDefaultsTest` 2 |
| AC-15 | start the flawed baseline without lab mode | startup refused naming the property | `UnboundedBaselineTest` 3 |
| AC-16 | start with TLS on and no password | startup refused naming the property | `StartupChecks` (no dedicated test; S04-08 covers the working case) |
| AC-17 | plaintext HTTP to the TLS port, TLS 1.1 handshake | no 200 | `TlsTest` 11, 12; S04-08 |
| AC-18 | 70000-character gRPC id | `RESOURCE_EXHAUSTED` | `GrpcApiTest` 11 |
| AC-19 | a wave of ETA requests with a stuck courier | 504 within the budget, tracking unaffected | `EtaTimeoutTest` 2, 10; S04-05 |
| AC-20 | point a lab tool at an external host | usage error, exit 2, no socket | `CliDispatchTest` 12 to 14 |
| AC-21 | loop over `PP-000001` to `PP-000999` on tracking | NOT prevented: 200 for the first 100, 404 after | item 2; no test |
| AC-22 | request with a foreign `Host` header | NOT prevented: served normally | item 13; pending test P-03 of [10-TESTING.md](10-TESTING.md) |
| AC-23 | cross-site POST to `/lab/reset` while lab mode is on | NOT prevented | section 4.10 observation; no test |

## 6. Secrets: how they are handled across the project

| Item | Generated by | Stored | Passed to | Never |
|---|---|---|---|---|
| courier token | `start.sh`, 24 random bytes as 48 hex characters, new at every start | `.run/courier-token`, mode 600 | the JVM through `PB_COURIER_TOKEN`; `curl` through standard input | on a command line, in a script, in a log, in a document |
| keystore password | `tls-setup.sh`, random | `.run/tls/keystore.pass`, mode 600 | `keytool` through `-storepass:file`; the JVM through `PB_TLS_KEYSTORE_PASSWORD` | on a command line, in a log |
| keystore and PEM | `tls-setup.sh` | `.run/tls/` | the JVM (keystore), clients (PEM, which is public) | committed to a repository |
| test token | a constant in test sources | test sources | in-process contexts only | used outside tests |

Hygiene rules for people using the lab: do not copy `.run/` into a repository or an archive (`bash scripts/reset.sh --yes` deletes it); do not paste `ps eww` output or `env` output into a ticket; do not run the scripts with `bash -x` (it would print the token configuration line); use `.gitignore` for `.run/`.

## 7. Supply chain and build

| Topic | State |
|---|---|
| Dependencies | versions pinned in the parent `pom.xml`: Spring Boot 4.0.0 (UNVERIFIED, C-01), grpc-java 1.71.0 and protobuf 3.25.5 (UNVERIFIED, C-02), the protobuf Maven plugin; no Spring gRPC starter (ADR-005) |
| Resolution | from Maven Central on the first build; no checksum or signature verification beyond Maven's defaults; no dependency lock file; no software bill of materials |
| Code generation | `protoc` and the gRPC plugin are downloaded binaries for macOS arm64 (C-02) |
| Scanning | no dependency or secret scanner was run (not executed); a fixed non-secret test constant may be flagged (see [10-TESTING.md](10-TESTING.md), section 16) |
| Containers and CI | none in this week (no Docker, no pipeline) |

Production: a lock or BOM, dependency and licence scanning in CI, a software bill of materials, signed artefacts, pinned base images, and a patch policy for the framework and for Tomcat.

## 8. Decisions with options (safest default first)

These are the open security decisions of the laboratory. Under the project rule for uncertain security choices, each lists the options, labels the safest default and records the trade-off; this documentation proceeds with the safest default and changes no code.

| ID | Decision | Options | Safest default (recommended) | Trade-off |
|---|---|---|---|---|
| D-01 | protect the lab POST endpoints | (A) keep flag plus loopback only; (B) require a token on POST `/lab/**` and on the simulator's POST endpoints; (C) validate the Host header and reject non-loopback names | B, then C | A is simplest and matches the scripts; B adds a token to the scripts and scenarios and changes the 404 contract for lab mode; C blocks DNS rebinding but not a cross-site POST to the real loopback address |
| D-02 | enumeration of ids | (A) leave as is; (B) opaque random tracking numbers; (C) authorisation plus rate limit | C, with B as the longer-term answer | B changes the fixture, the regex, the documents and every test; C needs an identity that the lab does not have |
| D-03 | secret visibility to the same OS user | (A) environment variable (today); (B) read the token from a mode 600 file inside the JVM at start and clear the environment; (C) a platform secret store | B for a lab on a shared machine, C for any real deployment | B removes the `ps eww` exposure (still readable from the file by the same user) and needs code and a changed start script; C needs infrastructure the lab does not have |
| D-04 | gRPC transport security | (A) plaintext on loopback (today); (B) TLS on the gRPC port with the same keystore; (C) mutual TLS | B, C for service-to-service | B needs a channel credential in every client tool and a second hostname check; C adds certificate distribution |
| D-05 | rate limiting and bulkheads | (A) none; (B) a semaphore around courier calls; (C) per-client token bucket in a filter | B then C | B protects the pool from a slow dependency (see [11-PERFORMANCE.md](11-PERFORMANCE.md) E-08) but changes timing assertions; C needs a client identity |

## 9. Control-to-item mapping

| Item | Topic | Where covered here |
|---|---|---|
| 1 | in-memory state | 1 (assets), 4.1 (no durable audit) |
| 2 | enumeration | 4.8, AC-21, D-02 |
| 3 | one shared token | 4.1, T-17 |
| 4 | WebFlux without gRPC and TLS | 4.6 |
| 5 | gRPC plaintext, no reflection | 4.7, D-04 |
| 6 | self-signed certificate, 30 days | 4.6 |
| 7 | MVC does not cancel on disconnect | 4.11 |
| 8 | `distinctRemotePorts` proxy | not a security control; see [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| 9 | microbenchmarks | not a security matter |
| 10 | list cursor assumes no deletion | 4.14 |
| 11 | secrets visible through `ps eww` | 4.9, D-03 |
| 12 | strict reader | 4.3 |
| 13 | lab endpoints, Host not validated | 4.5, 4.10, AC-22, D-01 |
| 14 | h2c and HTTP/2 limits at defaults | 4.2 |
| 15 | simulator ignores the deadline | 4.11 |
| 16 | Tomcat-level rejection body | 4.2, 4.12 |
| 17 | POST on an unknown path is 405 on MVC | harmless difference; clients rely on status and code |
| 18 | message texts differ | 4.12 |
| 19 to 22 | script and contract-suite limits | not security controls |
| 23 | UTF-16 body on WebFlux | 4.3 |
| 24 to 35 | FIXED review findings | 4.4 (27), 4.11 (28, 29), 4.16 (25, 26) |

## 10. What the tests prove about security, and what they do not

Proved by tests (once run; all PREDICTED): the order of checks of the event endpoint, the 401, 411, 413, 415 and 400 responses, the 503 when no token is configured, the strict reader, the field rules, the uniform error body without internals, the lab surface being absent without the flag, the sensitive actuator endpoints being absent, the flawed baseline being refused without lab mode, TLS behaviour of the JDK client (pinned certificate accepted, default trust rejected, plaintext to the TLS port fails, TLS 1.2 works), request-id replacement, cursor tamper rejection, the gRPC message size limit, the loopback guard of the tools.

Not proved: the binding of the gRPC and TLS listeners by a connection test; timing equality of the token comparison; behaviour under a slow-body client; Host header handling; cross-site requests; secrets absent from every log line (a scenario greps the scenario output only; check C-17 and C-19 cover the environment names); anything about Tomcat limits; any scan result.

## 11. Verification commands

```bash
# working directory: week-04. Nothing here prints a secret. Verify on the Mac.
# 1. listeners only on loopback (expect 127.0.0.1 for 20401 to 20405)
lsof -nP -iTCP -sTCP:LISTEN | grep -E ':(2040[1-5])'
# 2. the lab surface is absent on a normal start (expect 404 for each)
bash scripts/stop.sh && bash scripts/start.sh
curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:20401/lab/stats"
curl -s -o /dev/null -w '%{http_code}\n' -X POST "http://127.0.0.1:20401/lab/reset"
curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:20401/actuator/env"
# 3. no token: expect 401 (never use a literal token on a command line)
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" \
  -H 'Content-Type: application/json' --data '{"eventId":"probe-evt-0001","status":"IN_TRANSIT","location":"Dune Depot"}'
# 4. body limit: chunked request without Content-Length: expect 411 (curl -H 'Transfer-Encoding: chunked')
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" \
  -H 'Content-Type: application/json' -H 'Transfer-Encoding: chunked' --data '{}'
# 5. error body shape without internals: expect {"status":400,"error":"invalid_parcel_id","message":"..."} and no stack text
curl -s "http://127.0.0.1:20401/api/v1/parcels/PP-12/tracking"
# 6. file modes and environment NAMES (see section 4.9)
ls -l .run/courier-token
# 7. a strict-reader probe with the token from stdin (expect 400 invalid_request, nothing stored)
. scripts/lib.sh
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" \
  -H 'Content-Type: application/json' --data '{"eventId":"probe-evt-0002","status":"IN_TRANSIT","location":"Dune Depot","role":"admin"}' \
  -K - < <(courier_token_config)
# 8. scenarios that assert security behaviour
bash scripts/run-scenario.sh S04-02
bash scripts/run-scenario.sh S04-08
```

Record results in the blank table below; an unexpected result is a finding to report, not a reason to relax a control.

| Check | Expected | Observed | Date | Notes |
|---|---|---|---|---|
| listeners on 127.0.0.1 only | five loopback listeners (TLS only when started with `--tls`) | | | |
| `/lab/stats` on a normal start | 404 | | | |
| event without token | 401 | | | |
| chunked event | 411 | | | |
| unknown property with token | 400 | | | |
| `.run/courier-token` mode | `-rw-------` | | | |
| `PB_` names in the JVM environment | `PB_COURIER_TOKEN` (and `PB_TLS_KEYSTORE_PASSWORD` with `--tls`) | | | |

## 12. Production checklist (what this lab does not have)

1. Identity and authorisation on every endpoint, including reads; per-client and per-courier credentials; tokens with expiry and rotation.
2. Unguessable identifiers, rate limiting, abuse detection on enumeration patterns.
3. TLS everywhere with managed certificates, automatic renewal, modern cipher policy, HSTS where a browser is involved, mutual TLS between services; gRPC over TLS.
4. Host header validation, CORS policy, CSRF protection for any cookie-based flow, security headers.
5. Management surface on a separate port or network, authenticated; no lab endpoints.
6. Secrets from a secret manager with workload identity; no secrets in environment dumps, logs, crash reports or images.
7. Bulkheads, load shedding, circuit breakers, connection and header timeouts, request size limits at the edge; cancellation propagated on every path.
8. Audit log of who changed what, with a request id and a retention policy; log hygiene review.
9. Dependency and image scanning, signed artefacts, a patch policy, a software bill of materials.
10. Threat model reviewed against the real deployment, penetration test, incident response runbook (see [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

Cloud equivalents of several items (gateway authentication, WAF, certificate managers, secret stores, mesh mutual TLS) are in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md); they are ESTIMATE and UNVERIFIED there.
