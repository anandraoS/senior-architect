# ADR-014: Loopback binding, a token-protected admin surface and lab endpoints that exist only in lab mode

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. Relaxed binding of the admin token and datasource variables (C-19), how Boot 4 / Jackson 3 treats unknown JSON properties on the production endpoint, and the 404 behaviour of the conditional controllers on Spring 7 are UNVERIFIED. Limits: 17 section 8 items 20 and 21 (OPEN).
- Date: 2026-12-07 (generation date).
- Related: [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md), [ADR-015](ADR-015-per-run-random-credentials.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

PocketBank has three kinds of callers: customers (transfers and reads), an operator (fixture reset, statistics) and a student running experiments that are dangerous by design (the unsafe strategy, opposite lock order, injected failures, gaps that hold row locks for seconds). The dangerous and destructive capabilities must not be reachable by accident or by anyone other than the person at the keyboard, and a student must not be able to start the production endpoint in a flawed mode.

### Functional requirements

- The HTTP server listens on `127.0.0.1` only (`server.address=127.0.0.1`, `server.port=20301`); PostgreSQL and MongoDB ports are published on `127.0.0.1` only (ADR-015).
- Admin endpoints (`POST /admin/fixture/reset`, `GET /admin/stats`, `POST /admin/stats/reset`) need header `X-Admin-Token`: 503 `admin_disabled` while no token is configured (even if a token is presented), 401 `unauthorized` for a missing or wrong token, constant-time comparison ([AdminAuth](../../src/main/java/com/senior/pocketbank/admin/AdminAuth.java)). Authentication runs BEFORE any parameter binding or validation, so a bad number cannot produce a 400 before the 401 or 503 (17 section 8 item 31, FIXED by reading).
- `POST /admin/fixture/reset` also needs the exact value `confirm=RESET-POCKETBANK`, accepts `balanceMinor` 0..100000000 and `accounts` 2..20, and touches only the current schema or database (item 10).
- Lab endpoints (`POST /lab/transfers`, `GET /lab/isolation-probe`, `GET /lab/statement`, `GET /lab/persistence`) exist only when `pocketbank.lab.enabled=true`; otherwise every method on `/lab/**` answers 404 `not_found` ([LabDisabledController](../../src/main/java/com/senior/pocketbank/api/LabDisabledController.java), item 28).
- Flawed defaults are refused at start-up unless lab mode is on: `UNSAFE_READ_MODIFY_WRITE` and `LockOrder.REQUEST` as `pocketbank.transfer.*` defaults throw `IllegalStateException` in `EngineConfig` (item 9). The production `POST /transfers` always uses the property-defined options; `gapMs`, `failAt`, `strategy` in its body are never honoured.
- Actuator exposes only `health` and `metrics`; `management.endpoint.health.show-details=never`.

### Non-functional requirements

- Secure by default: every switch that makes the system less safe is off, empty or loopback-bound until a human turns it on.
- The token never appears in a log line, an error body, an environment dump of the application's own making, or a command line (`PocketBankProperties.Admin.toString` masks it, item 34).
- Error bodies contain no SQL, class names or stack traces; the request id is echoed in `X-Request-Id` for correlation.

### Constraints

- No authentication framework is on the class path (no Spring Security): the lab gives a minimal token check and relies on loopback for everything else.
- Lab endpoints carry no token (same posture as Week 02): the lab flag and the loopback binding are the controls.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Loopback binding, a shared token for admin, no token but a conditional controller for lab (chosen) | Yes | Small, testable and honest about its limit; works with `curl`. |
| B. Spring Security with users and roles | Yes | The production answer; heavy for a loopback lab and a second concept in a week about transactions. |
| C. Bind to all interfaces and rely on a firewall | No | A destructive reset and a lock-holding lab endpoint reachable from a network. |
| D. Mutual TLS | Yes | Strongest local transport control; certificates and trust stores are a separate lesson in a later week. |
| E. Lab endpoints behind the admin token too | Yes | Safer; a token on every `/lab` call makes scenario scripts longer; the lab flag already removes the paths in normal mode. Reasonable hardening, not required for a loopback lab. |
| F. A separate lab application | Yes | Strong separation; two builds and two code paths to keep equal. |

Selection criteria, in order: (1) nothing dangerous is reachable from another host, (2) nothing dangerous runs by accident, (3) scripts and tests stay simple, (4) the limits are written down.

## Decision

Option A. `server.address=127.0.0.1` ([application.properties](../../src/main/resources/application.properties)); the Compose ports are `127.0.0.1:20302` and `127.0.0.1:20303`. The admin token is generated by `scripts/start.sh` for every start into `.run/admin-token` (mode 600) and reaches the JVM only through the environment variable `PB_ADMIN_TOKEN`, which `pocketbank.admin.token=${PB_ADMIN_TOKEN:}` reads; scripts send it through `curl -K -` standard-input configuration, never as an argument. An empty token disables the admin surface (503). `LabController`, `IsolationProbe` and the lab-only options exist only with `pocketbank.lab.enabled=true` (`@ConditionalOnProperty`); `LabDisabledController` exists only when the property is false or absent, so the two never compete and a POST to `/lab/**` is 404 instead of 405 from the static resource handler. Lab input is parsed strictly: enum values are case sensitive, an empty `isolation`, `limit` or `variant` is 400 instead of a silent default (item 29), `gapMs` is limited to 0..2000, `amountMinor` accepts only integers (item 30), the statement endpoint chooses its table from a fixed whitelist (never from client text), and the probe refuses a pool smaller than 3 (`probe_needs_pool`, item 15). `EngineConfig` validates start-up settings and throws `IllegalStateException` with a clear message. The `RequestContextFilter` generates or echoes `X-Request-Id`; `ApiExceptionHandler` returns the `{status, error, message}` body and logs details server-side only.

## Rejected alternatives and reasons

- B and D: correct for production, out of scope for a loopback lab; recorded as the evolution ([../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../12-SECURITY.md](../12-SECURITY.md)).
- C: unsafe.
- E: a reasonable hardening if the lab is ever run on a shared machine; deferred because lab mode already removes the paths and the machine is single-user.
- F: more code for little added safety.

## Consequences

### Positive

- Both a missing token and a wrong token fail closed; an unset token fails closed too (503), so forgetting to configure a token does not leave an open admin surface.
- The production endpoint cannot be made unsafe by a request body or a flag: the options come from properties that `EngineConfig` validated, and the tests assert it (`theProductionEndpointIgnoresOrRefusesLabOptions`: a 2000 ms gap is not honoured and `failAt` is ignored).
- Lab mode off means no `/lab/**` surface at all: nothing that holds row locks for seconds can be triggered by a stray request.

### Negative

- Lab endpoints have no authentication: any local process (or any user on the machine) can run a transfer with a 2 s gap or an isolation probe that takes two pool connections, and thereby slow the application; loopback is the only control (17 section 8 item 21, OPEN).
- No rate limit on admin token guesses (item 21); the token is 48 hex characters from `openssl rand -hex 24` (or 24 bytes from `/dev/urandom` when openssl is missing), so guessing is impractical, but the missing limit is a real gap that must be stated.
- JSON request bodies are not size-capped, only form posts (`server.tomcat.max-http-form-post-size=16KB`, header size 16 KB; item 20); loopback only.
- A shared single token has no identity: the log cannot say which operator reset the fixture.
- How an unknown field (for example `strategy`) in the production body is treated depends on Boot 4 / Jackson 3 defaults: the test accepts either 400 or an ordinary 201; it only forbids honouring the field.
- `POST /admin/fixture/reset` truncates ledger and transfers, which the append-only trigger does not block (ADR-004); the token and the `RESET-POCKETBANK` confirmation are the only protections, and the engine refuses to run unless the schema is `pocketbank` or `pocketbank_test`.

## Risks and failure modes

- A reverse proxy or a port forward exposes `127.0.0.1:20301` to a network: the admin and lab surfaces become reachable; the token is then the only guard for admin and nothing guards lab.
- The scrubbing in `start.sh` does not remove `JAVA_TOOL_OPTIONS` (documented warning); a heap dump or JFR file can contain the environment including `PB_ADMIN_TOKEN` (ADR-015).
- Relaxed binding does not apply to `PB_*` names (not a Spring prefix); only the explicit `${PB_ADMIN_TOKEN:}` placeholder reads it (C-19).
- A future controller under `/lab/` or `/admin/` that forgets `auth.require` is open; every admin method calls it first, and `AdminApiTest` iterates all three endpoints.

## Operational burden

Low. Start in lab mode only for experiments (`bash scripts/start.sh --lab`), stop with `bash scripts/stop.sh`, delete `.run/` with `bash scripts/reset.sh --yes` when finished.

## Reversibility

HIGH. Authentication can be strengthened (Spring Security, mTLS, per-lab token) without changing the controllers' logic; the lab flag is already a property.

## Evidence

- Tests: [AdminApiTest](../../src/test/java/com/senior/pocketbank/AdminApiTest.java) (12: wrong or missing token gives 401 and changes nothing, the wrong token is never echoed, confirmation and ranges, boundaries, extra accounts, stats keys); [AdminDisabledApiTest](../../src/test/java/com/senior/pocketbank/AdminDisabledApiTest.java) (4: 503 `admin_disabled` even with a token, before the confirm check, public endpoints still work); [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java) (`labEndpointsAnswer404WhenLabModeIsOff`, `theProductionEndpointIgnoresOrRefusesLabOptions`, `unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff`, `lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff`, `theSameFlawedDefaultsStartWhenLabModeIsOn`, `anInvalidPersistenceValueFailsStartup`, `theServerIsBoundToTheLoopbackAddress`, `errorBodiesNeverContainDatabaseOrJavaInternals`, `actuatorExposesOnlyHealthAndMetrics`); [LabEndpointsTest](../../src/test/java/com/senior/pocketbank/LabEndpointsTest.java) (strict lab parameter validation); [ApiErrorShapeTest](../../src/test/java/com/senior/pocketbank/ApiErrorShapeTest.java) (9). PREDICTED to pass, not run.
- Scenarios: every scenario that uses `/lab/**` starts the application with `--lab` through `run-scenario.sh`.
- Pending checks: C-17 (token exposure through `ps eww` and `docker inspect`), C-19 (relaxed binding of the admin token and datasource variables).

## Migration trigger

Reconsider if: the application is reachable from a network (authentication framework, per-user roles, rate limiting, TLS); lab endpoints are needed on a shared machine (put them behind the admin token or a separate profile); an audit of admin actions is required (identity, structured audit log).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-20 authentication state), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../12-SECURITY.md](../12-SECURITY.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md)
- Known limitations: [17 section 8 item 9](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md), [item 28](../17-VERIFICATION.md), [item 31](../17-VERIFICATION.md), [item 34](../17-VERIFICATION.md)
