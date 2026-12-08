# ADR-013: Loopback binding, a per-start courier token for event posts, and lab endpoints that exist only in lab mode

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Spring relaxed binding of `PB_COURIER_TOKEN` (C-19), whether the secret is visible through `ps eww` (C-17), the 404 behaviour of the conditional controllers on Spring 7 and the effect of the environment scrub on macOS bash 3.2 (C-16) are UNVERIFIED. Limits: 17 section 8 items 2, 3, 11 and 13 (OPEN); items 27 and 33 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-007](ADR-007-uniform-error-model-and-input-validation.md), [ADR-008](ADR-008-deadline-header-and-timeout-budget.md), [ADR-011](ADR-011-local-tls-with-self-signed-keystore.md), [ADR-014](ADR-014-idempotent-courier-events-by-event-id.md), [ADR-016](ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## Context

### Business context

Three kinds of caller exist: partners and customers reading tracking, couriers posting events, and the student running dangerous experiments (a counter reset, a fixture reset, an unbounded courier call that is deliberately flawed). Posting events changes data and must be authenticated; the experiments must not be reachable by accident or from another host.

### Functional requirements

- Every listener binds `127.0.0.1`: REST (20401), gRPC (20402), TLS (20403), WebFlux (20404), the courier simulator (20405).
- `POST /api/v1/parcels/{id}/events` needs header `X-Courier-Token`: 503 `courier_updates_disabled` when no token is configured, 401 `unauthorized` when it is missing or wrong, constant-time comparison (`MessageDigest.isEqual`).
- The token is random per start: `scripts/start.sh` writes 48 hexadecimal characters (24 bytes from `/dev/urandom`) to `.run/courier-token` (mode 600) and hands it to the JVM only as `PB_COURIER_TOKEN`, which `parcelpath.courier-token=${PB_COURIER_TOKEN:}` reads; `curl` receives it only through `-K -` (standard-input configuration), never on a command line.
- `/lab/stats`, `/lab/stats/reset`, `/lab/reset`, `/lab/config` exist only with `parcelpath.lab.enabled=true`; otherwise every method on `/lab/**` answers 404 `not_found` (a separate `LabDisabledController`, so a POST is 404 and not 405 from the static resource handler).
- The flawed baseline `parcelpath.lab.unbounded-courier=true` is refused at startup (and by `start.sh --unbounded-courier`) unless lab mode is on.
- Actuator exposes only `health` and `metrics`, `show-details=never`.

### Non-functional requirements

- Secure by default: lab off, token empty unless `start.sh` generates one, loopback only.
- The token never appears in a log line, an error body or `/lab/config` (only `updatesEnabled` true or false); `ParcelPathProperties.toString` masks it.
- No ambient `SPRING_*`, `SERVER_*`, `PARCELPATH_*`, `MANAGEMENT_*`, `PB_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` or `_JAVA_OPTIONS` may change behaviour: the JVM starts with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`) plus the two generated secrets.

### Constraints

- No Spring Security on the class path; one shared secret for all couriers (item 3); read endpoints are unauthenticated and ids are sequential (item 2).

## Options considered

The safest option for the lab is labelled; the option implemented is stated after the table.

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Loopback binding, one shared per-start token for event posts, a lab flag with 404 when off (implemented) | Yes | Small, testable, honest about limits; works with `curl`. |
| B. Spring Security with users and roles, JWT or OAuth2 client credentials per courier | Yes | The production answer: per-courier identity, rotation and expiry (SAFEST for production); heavy for a loopback lab and a second concept in a network week. |
| C. Mutual TLS for couriers | Yes | Strong transport identity; needs certificate issuance and trust management beyond this week (ADR-011). |
| D. Bind to all interfaces and rely on a firewall | No | Event posts and a destructive reset reachable from a network. |
| E. Lab endpoints behind the token too | Yes | Safer if the lab ever runs on a shared machine (SAFEST for lab endpoints); scenario scripts get longer; the lab flag already removes the paths in normal mode. |
| F. A separate lab application | Yes | Strong separation; two builds and two code paths kept equal. |

Selection criteria, in order: (1) nothing dangerous reachable from another host, (2) nothing dangerous runs by accident, (3) scripts and tests stay simple, (4) the limits are written down.

## Decision

Option A (the lab implements A; B and E are the recorded hardening, B for production and E for a shared machine).

- [CourierEventController.authorize](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/CourierEventController.java): empty configured token gives 503 even if a token is presented; otherwise a missing or different token gives 401. The size checks of `BodyLimitFilter` (411, 413) run before the token check (documented; item 33 FIXED in the files), so an unauthenticated client can receive 411 or 413.
- [LabController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabController.java) is `@ConditionalOnProperty(parcelpath.lab.enabled=true)`, [LabDisabledController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/LabDisabledController.java) when false or absent; the stats filter only counts `/api/v1/**`, so reading the stats does not change them. The reactive runtime mirrors both.
- [StartupChecks](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/StartupChecks.java) throws `IllegalStateException` naming the property (never a secret value) for unbounded courier without lab mode, for ports outside 0..65535, for a TLS block without keystore path, password and file, and for deadline settings out of order.
- [start.sh](../../scripts/start.sh): `umask 077`, token regenerated at every start, `export -n` of its own variables before the scrub (item 27 FIXED in the files: an ambient variable with the same name used to kill the subshell under `set -u`), `_scrub_environment` inside a subshell that then `exec`s `java`, so the secrets live only in that process's environment.
- The simulator has no token on purpose: lab tool, loopback only (item 15).

## Rejected alternatives and reasons

- B: correct for production; out of scope for a loopback lab; recorded in [../12-SECURITY.md](../12-SECURITY.md) and [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md).
- C: a later security week.
- D: unsafe.
- E: deferred; reasonable hardening if the lab runs on a shared machine.
- F: more code for little added safety.

## Consequences

### Positive

- A forgotten flag fails closed: no lab flag means 404 on `/lab/**`, no token means 503 on event posts, `--unbounded-courier` without `--lab` is refused twice.
- The token changes at every start, so a leaked file from yesterday is useless.
- The environment scrub prevents a stray `SERVER_PORT` or `JAVA_TOOL_OPTIONS` from silently changing a scenario.

### Negative

- One shared secret, no per-courier identity, rotation or expiry (item 3).
- Reads are unauthenticated and ids sequential, so every parcel can be enumerated (item 2); production would use unguessable tracking numbers, rate limits and authentication.
- `/lab/**` has no token, only loopback and the flag; DNS rebinding is not mitigated because the Host header is not validated (item 13).
- Same-user visibility of the token and the TLS password through `ps eww` and the mode-600 files (item 11), accepted for a local lab.
- The courier token travels in plaintext on 20401 (TLS is optional and not default).

## Risks and failure modes

- A browser visiting a malicious page could reach `127.0.0.1` lab endpoints through DNS rebinding (item 13); keep lab mode off when browsing untrusted sites.
- Another local user could read `.run/courier-token` if the file mode or umask is wrong; the script sets 600 and `umask 077`.
- Relaxed binding of `PB_COURIER_TOKEN` may not map as assumed (C-19): the symptom is 503 `courier_updates_disabled` although a token file exists.
- Safe default versus convenience: the safest default (no token, no lab) makes the first scenario need `--lab`; the convenient default (lab always on) would expose reset and stats endpoints. The lab chooses safety.

## Operational burden

Low: `bash scripts/start.sh --lab` for experiments; `bash scripts/reset.sh --yes` deletes `.run/` (tokens, logs, keystore).

## Reversibility

HIGH: the controllers are conditional beans and the check is one method.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `SecureDefaultsTest` (7: `labEndpointsAnswer404NotFoundWhenLabModeIsOff`, `actuatorExposesOnlyHealthAndMetrics`, `theServerIsBoundToTheLoopbackAddress`, `anEmptyCourierTokenDisablesCourierUpdatesWith503`), `ReactiveSecureDefaultsTest` (9, including `unboundedCourierWithoutLabModeFailsStartup`), `UnboundedBaselineTest.theUnboundedBaselineIsRefusedWhileLabModeIsOff`, `CourierEventApiTest.aMissingTokenIs401`, `aWrongTokenIs401`, `authorisationIsCheckedBeforeTheIdAndTheBody`, `RequestStatsTest.theLabConfigDescribesTheEffectiveSettings`.
- Scenarios: S04-02 (missing token is one of the twelve bad inputs), S04-04 (wrong token gives 401).
- Pending checks: C-16, C-17, C-19.

## Migration trigger

Reconsider if: more than one courier organisation exists (per-courier credentials with rotation: option B); the lab runs on a shared machine (put `/lab/**` behind the token and validate the Host header); a non-loopback bind is needed (TLS, authentication and rate limits first); secrets must leave the process environment (a secret store or mounted files).

## Links

- [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (identity, secrets), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 27](../17-VERIFICATION.md), [item 33](../17-VERIFICATION.md)
