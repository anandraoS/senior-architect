# ADR-011: Loopback binding, token-protected admin endpoints, lab endpoints off by default

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. Seven tests in `SecureDefaultsApiTest` encode the intent; none has been run. Token exposure through process listings and JFR is UNVERIFIED (check C-13).
- Decided: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-spring-boot-4-spring-mvc.md), [ADR-006](ADR-006-bounded-lru-cache-with-leaky-baseline.md), [ADR-008](ADR-008-jfr-as-the-profiler.md), [ADR-012](ADR-012-shell-scripts-maven-wrapper-bootstrap.md).

## Context

### Business context

The administrator imports the catalogue; customers must not be able to. The laboratory also contains endpoints that exist to cause load, allocate memory, burn CPU or hold a lock, and a flawed cache that leaks memory. None of these may ever be reachable from another machine or enabled by accident.

### Functional requirements

- `POST /admin/import` (text/csv, at most 5 MiB, at most 50,000 rows, catalogue at most 200,000 books) and `POST /admin/cache/clear` need an `X-Admin-Token` header.
- Admin disabled (HTTP 503) while `booknest.admin.token` is empty, even for a caller that presents a token; wrong or missing token gives 401; a media type other than exactly `text/csv` (parameters such as `charset` are allowed) gives 415; oversize body gives 413; a body that is not valid UTF-8 gives 400 `invalid_csv` (strict decode). Each import and each cache clear writes one `java.util.logging` INFO line, never containing the token.
- `/lab/allocate`, `/lab/cpu`, `/lab/contend` and the `engine=` search override exist only when `booknest.lab.enabled=true` (404 and 400 otherwise); each lab endpoint has hard parameter caps.
- Actuator exposes only `health` and `metrics`; `show-details=never`.

### Non-functional requirements

- Secure by default: every default value is the safe one (empty token, lab off, loopback, bounded cache).
- Constant-time token comparison (`MessageDigest.isEqual`).
- The token must never appear on a command line or be printed; it is generated per run.
- Lab tools bounded in size and duration.

### Constraints

- Lab runs on one laptop; no identity provider, no TLS (loopback only), no containers.
- `scripts/start.sh` must hand the token to the JVM without a command-line argument: it uses the environment variable `BOOKNEST_ADMIN_TOKEN` (relaxed binding to `booknest.admin.token`, assumed, check C-19). `scripts/lib.sh` `curl_with_token` passes the header through curl's `-K -` standard-input configuration.
- The token file `.run/admin-token` is created with `umask 077` and `chmod 600`.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Bind `127.0.0.1`; static random per-run token in a header; admin disabled when empty; lab behaviour behind one property (chosen) | Yes | Smallest design that is safe by default and testable; every control is a single property or a single check. |
| B. Spring Security (HTTP Basic or form login, roles) | Yes | Rejected for Week 01: heavy dependency and configuration for a loopback lab; identity and RBAC are Week 19 subjects. |
| C. Bind `0.0.0.0` and rely on a host firewall | Yes | Rejected: unsafe default; one misconfiguration exposes lab endpoints. Violates "never expose insecure lab endpoints beyond localhost". |
| D. Separate management port for admin and lab (`management.server.port`) | Yes | Rejected: still needs the same checks, adds a second port to document and test; Actuator is the only management surface. |
| E. mTLS or JWT for admin | Yes | Rejected: out of scope; local certificates and key management are Week 04 and Week 19 topics. |
| F. No admin endpoint (import offline only) | Yes | Rejected: the specification requires an administrator CSV import. |
| G. Separate Maven profile that compiles lab code only for lab builds | Yes | Rejected: would remove the code from the production artifact (a stronger control), but at the cost of a second build and a harder scenario flow. Recorded as a hardening option. |

## Decision

- `server.address=127.0.0.1` in `application.properties`.
- `booknest.admin.token` defaults to empty (admin answers 503 for everyone). `scripts/start.sh` generates a random 48-hex-digit token per run (using `openssl rand`, falling back to `/dev/urandom`), stores it in `.run/admin-token` (mode 600) and passes it only through the JVM's environment.
- `booknest.lab.enabled` defaults to false; `LabController` is a conditional bean; the engine override and the leaky cache require lab mode.
- Actuator exposure limited to `health,metrics`.
- Request limits and validation are enforced in code (`AdminController`, `CsvImporter`, `RecommendationController`, `BookController`, `LabController`).

## Consequences

### Benefits

- Secure defaults: starting the jar with no arguments yields no admin and no lab surface.
- The controls are covered by explicit tests (`SecureDefaultsApiTest`: admin disabled with no token, closed even when a token is presented, lab endpoints absent by default, engine override refused, sensitive actuator endpoints not exposed, health exposed, loopback bind).
- Constant-time comparison avoids a timing side channel.

### Costs

- A per-run token means a fixed token cannot be shared between runs; the learner reads it from `.run/admin-token` through the scripts.
- Lab features need an explicit `--lab` on start, which makes the scenario scripts slightly longer.

### Risks

- The token lives in the JVM's environment, so it can appear in a JFR recording (environment variable events) and in heap dumps; it may be visible through `ps eww` on macOS (check C-13). Mitigation: per-run token, mode 600 file, documented deletion of `.run/`; the lab is loopback only. Not suitable for any shared host.
- The token is a static shared secret with no rotation, expiry or audit identity; acceptable only because the lab is local and short-lived. The one INFO log line per import and cache clear (added in the review round) records that an action happened, not who did it.
- Lab code is present in the production jar (option G rejected); the single property is the only barrier.

### Failure modes

- Token not generated (script failure): admin stays disabled (503), which fails closed.
- Relaxed binding of `BOOKNEST_ADMIN_TOKEN` not honoured on Boot 4 (C-19): the app would start with admin disabled and S01-10 would see 503 instead of 4 accepted rows; fails closed.
- Someone binds a different address with `--server.address`: not blocked by the scripts (they do not pass that option); the guard test only checks the default, and it asserts the resolved property `server.address`, not the real listening socket (OPEN test gap, [17-VERIFICATION.md](../17-VERIFICATION.md) section 8 item 42).

### Operational burden

Low. Delete `.run/` after use (`bash scripts/reset.sh --yes`). Do not paste recordings or dumps into tickets or chat.

## Reversibility and migration trigger

- Reversibility: HIGH for each control individually (each is a property or a small check).
- Migration trigger to a real identity layer: any exposure beyond loopback, more than one administrator, a need for audit of who imported what, or Week 19 (Spring Security, sessions, JWT, RBAC, Keycloak). Option G (compile lab code out) becomes mandatory the first time an artifact is deployed anywhere shared.
- See [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 10 (risks) and [12-SECURITY.md](../12-SECURITY.md).

## Evidence or pending experiment

- Tests: `SecureDefaultsApiTest` (7), `BookNestApiTest` (admin and lab paths with a test-only fake token literal), `CsvImporterTest` (15). PREDICTED to pass, not run.
- Scenario S01-10 (wrong token 401, no token 401, wrong media type 415, bad header 400, idempotent import).
- Pending checks: C-13 (token exposure through `ps eww` and JFR environment events), C-19 (relaxed binding of `BOOKNEST_ADMIN_TOKEN`). Both in [17-VERIFICATION.md](../17-VERIFICATION.md) section 4, NOT EXECUTED.
