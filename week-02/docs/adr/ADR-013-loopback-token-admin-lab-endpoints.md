# ADR-013: Loopback binding, token-protected admin endpoints, lab endpoints and flawed baselines off by default

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. AdminApiTest (8), AdminDisabledApiTest (3), SecureDefaultsTest (9) and LabEndpointsTest (5) encode the intent; none has run. Token exposure through process listings (C-17) and relaxed binding of `PHONERUSH_ADMIN_TOKEN` (C-19) are UNVERIFIED.
- Date: 2026-12-07 (generation date).
- Related: [ADR-010](ADR-010-bounded-admission-lanes.md), [ADR-014](ADR-014-per-run-random-database-passwords.md), [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md).

## Context

### Business context

Operations staff can reset the sale fixture, trigger the expiry sweep and read internal statistics; customers must not. The laboratory also contains endpoints and modes that exist to cause harm (hold a connection, pin a thread, oversell stock, remove admission limits). None of these may be reachable from another machine or enabled by accident.

### Functional requirements

- `server.address=127.0.0.1`; the database is published on `127.0.0.1:20202` only; the baseline instance listens on 20203 (loopback).
- Admin endpoints (`POST /admin/expire`, `POST /admin/fixture/reset`, `GET /admin/stats`) require header `X-Admin-Token`: 503 `admin_disabled` while `phonerush.admin.token` is empty (even for a caller that presents a token), 401 `unauthorized` for a missing or wrong token; comparison with `MessageDigest.isEqual`.
- Reset needs `confirm=RESET-PHONERUSH` (400 otherwise), stock 0..1000, and only empties THIS schema (carts, reservations, stock events).
- `/lab/hold`, `/lab/slow`, `/lab/pin`, `/lab/nopin`, `/lab/context` and the `holdMs` product parameter exist only with `phonerush.lab.enabled=true` (404 and 400 `lab_only` otherwise); `ms` is capped at 5000.
- `phonerush.reservation.mode=unsafe` and `phonerush.admission.mode=unbounded` are refused at start-up (`IllegalStateException`) unless lab mode is on.
- Actuator exposes only `health` and `metrics`, `show-details=never`.

### Non-functional requirements

- Secure by default: every default is the safe value (empty token, lab off, atomic strategy, bounded admission, loopback).
- The token never appears on a command line, in a log line or in a response (AdminApiTest `theTokenIsNeverEchoedInAnyResponseBodyOrHeader`).
- Admin actions that change state write one INFO log line (`admin expire: released=N`, `admin fixture reset: stock=N`) without the token.

### Constraints

- No identity provider and no TLS: loopback only. Spring Security and mTLS are later subjects ([../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md)).
- `scripts/start.sh` generates a random 48-hex-digit token (`openssl rand -hex 24`, fallback `/dev/urandom`) into `.run/admin-token` (mode 600) and hands it to the JVM only through `PHONERUSH_ADMIN_TOKEN` in the environment; scripts send it with `curl -K -` (standard-input configuration), never as an argument. The second (baseline) instance reuses the token while the first runs.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Loopback bind; per-run static token header; admin disabled when empty; lab behaviour behind one property (chosen) | Yes | Smallest design that is safe by default and testable; each control is one property or one check. |
| B. Spring Security (HTTP Basic, roles) | Yes | Right for real users and rotation; heavy for a loopback lab; identity is a later week. |
| C. Bind `0.0.0.0`, rely on a firewall | Yes | Unsafe default: one misconfiguration exposes lab endpoints. Rejected. |
| D. Separate management port for admin and lab | Yes | Still needs the same checks and adds a port to document. |
| E. Compile lab code out with a Maven profile | Yes | Stronger (code absent from the artifact), at the cost of a second build and harder scenarios. Recorded as the hardening before any shared deployment. |
| F. mTLS or JWT for admin | Yes | Out of scope for a laptop lab. |

Selection criteria: safe default, fail-closed behaviour, test coverage, effort proportional to the threat model.

## Decision

Option A, as listed under functional requirements. Failure behaviour is closed: a missing token or a failed binding of the environment variable leaves the admin surface at 503; an unknown strategy or admission mode stops start-up; lab controllers are a conditional bean, so without the flag the paths are plain 404.

## Rejected alternatives and reasons

- B, F: heavier than the threat model needs; later weeks.
- C: unsafe default.
- D: more surface, same checks.
- E: not rejected on merit; it is the recommended hardening (migration trigger).

## Consequences

### Positive

- A jar started with no flags exposes no admin and no lab surface; SecureDefaultsTest asserts lab endpoints absent, health and metrics exposed, sensitive actuator endpoints not exposed, loopback address, unsafe and unbounded refused without lab mode.
- The baseline instance is clearly a lab artefact: it runs with `--baseline` in schema `baseline` on its own port.
- Destructive reset requires an exact confirmation value and token.

### Negative

- Per-run tokens mean a fixed token cannot be shared across runs; scripts read `.run/admin-token`.
- Lab features need an explicit `--lab` on start, lengthening scenario commands.
- Lab code is present in the production artifact; only a property guards it (option E not taken).

## Risks and failure modes

- Rate limiting is absent ([17 section 8 item 17](../17-VERIFICATION.md), OPEN): admin token guesses are not throttled (mitigated by loopback and a 192-bit token), lab endpoints have no token (lab flag plus loopback only), and a lab request can hold a Tomcat thread for up to 5 s, bypassing the admission lanes for `/lab/pin`, `/lab/nopin`, `/lab/context` (ADR-010).
- The token lives in the JVM environment: visible through `ps eww` on macOS (C-17), in heap dumps and thread dumps, and possibly in JFR (`jdk.InitialEnvironmentVariable` is disabled for `--jfr` recordings, option syntax UNVERIFIED). `thread-dump.sh --any-pid` can dump an unrelated JVM ([17 section 8 item 23](../17-VERIFICATION.md)). Do not paste recordings or dumps into tickets or chat.
- JSON request bodies are not size-capped ([17 section 8 item 16](../17-VERIFICATION.md), OPEN): loopback only, but unbounded buffering is possible.
- Relaxed binding of `PHONERUSH_ADMIN_TOKEN` not honoured on Boot 4 (C-19): admin stays disabled and scenarios receive 503; fails closed.
- Someone passes `--server.address=0.0.0.0` manually: scripts do not, the test asserts the resolved property rather than the listening socket.

## Operational burden

Low. Delete the `.run/` folder after use (`bash scripts/reset.sh --yes`). Never run the lab on a shared host.

## Reversibility

HIGH for each control (a property or a small check).

## Evidence

- Tests: AdminApiTest (8: 401 for wrong and missing token, 200, reset needs confirm, reset sets stock and empties, stock range, expire uses the injected clock, stats shape, token never echoed), AdminDisabledApiTest (3), SecureDefaultsTest (9), LabEndpointsTest (5). PREDICTED, not run.
- Scenarios using the token path: S02-04 (sweeps with `POST /admin/expire`), every scenario that resets the fixture through `seed.sh` or `GET /admin/stats` (S02-05 reads stats during the load), and S02-10 for the lab-flag behaviour.
- Pending checks: C-17 (token and password exposure through `ps eww` and JFR), C-19 (relaxed binding), C-20 (`jcmd`, `jfr` on PATH).

## Migration trigger

Move to a real identity layer when: any exposure beyond loopback, more than one administrator, audit of who acted, or a shared environment. Compile lab code out (option E) the first time an artifact is deployed anywhere shared.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md)
- [../12-SECURITY.md](../12-SECURITY.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md)
- Known limitations: 17 section 8 items 16, 17, 23 ([17-VERIFICATION.md](../17-VERIFICATION.md))
