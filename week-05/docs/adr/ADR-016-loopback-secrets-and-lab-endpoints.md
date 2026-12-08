# ADR-016: Loopback binding, per-start generated secrets that never touch a command line, an admin token that is off by default, and lab endpoints that exist only in lab mode

## Status

- Decision status: ACCEPTED for Week 05, with a documented residual risk (lab endpoints without a token) that the design contract chose and this ADR labels.
- Evidence status: GENERATED / NOT EXECUTED. Spring relaxed binding of `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` (C-12), the visibility of the environment through `ps eww` (C-11), macOS curl `-K -` stdin configuration (C-10), bash 3.2 behaviour of the environment scrub (C-09), the body-limit filter and 411 for chunked requests (C-15) and the 404 behaviour of the conditional lab controllers on Spring 7 are UNVERIFIED until run on the Mac. Limits: 17 section 8 items 3, 10, 12, 14 and 15 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

PayPlay is a payment gateway, so even a fictional one must model how money-moving software treats secrets. Three secrets-like things exist: the webhook secret (the HMAC key that authenticates provider callbacks, ADR-014), the admin token (the only credential that can trigger reconciliation, ADR-012) and the fake instrument strings (fictional test constants such as `tok_card_ok_001`, not credentials, but a 16-digit PAN-like string must never be echoed or logged because real card data must never be). Next to them sit the operational conveniences of a lab: reset, vendor steering, a faulty-listener switch, the legacy engine. Those are dangerous on a real system: `POST /lab/reset` forgets every payment, `POST /lab/vendors/cardco/mode?mode=DOWN` takes a provider down. The rule that follows: powerful and unsafe features exist only when the operator turned them on, the service listens only where it should, and no secret is ever pasted into a file in the repository, a command line, a log or an error message.

### Functional requirements

- The server binds to `127.0.0.1` on the fixed port 20501; a non-loopback `server.address` refuses the start. There is no `--port` option.
- Webhook secret and admin token: random per start (48 hexadecimal characters each, from `/dev/urandom`), written by `start.sh` to `.run/webhook-secret` and `.run/admin-token` (files mode 600, directory `.run` mode 700), handed to the JVM only as the environment variables `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN`, never as a program argument, never printed.
- Start-up refuses: a blank or shorter than 16 characters webhook secret; an admin token that is set but shorter than 16 characters. A blank admin token is allowed and means "endpoint disabled": `POST /api/v1/admin/reconcile` answers 503 `admin_disabled`. A wrong or missing token is 401 `unauthorized`.
- Token comparison in constant time for any content and any length: both sides are hashed with SHA-256 and the digests are compared with `MessageDigest.isEqual`.
- Lab endpoints (`/lab/**`: stats, reset, config, vendors, listeners, patterns) are mounted only when `payplay.lab.enabled=true`. When it is false, every `/lab/**` request of any method answers 404 `not_found` (an unmapped method must not answer 405 and reveal the family). The legacy engine requires lab mode (ADR-015).
- The lab tool (`Cli`, JDK classes only) targets only `127.0.0.1` or `localhost`; the webhook command reads the secret only from a file (`--secret-file`, first line, trimmed, at most 4096 bytes) and never accepts it as an option.
- No response, log line, error message or `toString` contains a secret or an instrument.

### Non-functional requirements

- Secure defaults: lab mode off, no admin token needed to start but none accepted until set, loopback only, one process.
- Defence in depth for input: body limit 4096 bytes with 411/413/415 answered before any token or JSON check, strict JSON, `Cache-Control: no-store`, request-id validation (1 to 64 characters of `[A-Za-z0-9_-]`, else a generated UUID).
- Tests generate random secrets per JVM (`UUID`), never a literal; no secret in any file of the repository, in `env.example` (only `PAYPLAY_HEAP`) or in a document.
- The environment of the JVM is cleaned so that an ambient `SPRING_*`, `SERVER_*`, `PAYPLAY_*`, `JAVA_TOOL_OPTIONS` or `JDK_JAVA_OPTIONS` cannot change the behaviour (for example silently set `server.address=0.0.0.0` or enable lab mode).

### Constraints

- Cleartext HTTP, no TLS, no authentication of providers (item 2); the loopback binding is the transport protection.
- Same-user visibility: any process of the same operating-system user can read the `.run/` files and, through `ps eww`, the environment of the JVM (item 14, check C-11); accepted for a local lab only.
- macOS ships bash 3.2 and an older toolset (check C-09), which shaped the scripts (no `mapfile`, careful empty arrays).

## Options considered

### Secrets: how do they reach the application

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Random per start, files mode 600, environment variables for the JVM, `curl -K -` on stdin for the admin token, `--secret-file` for the Cli (chosen) | Yes | Nothing in the repository, nothing on a command line, a new secret at every start, no long-lived value to leak. Visible to the same user through `ps eww` and the files. |
| B. A fixed value in `application.properties` or `.env` | Yes | Convenient and the classic mistake: it ends in version control, in screenshots and in every log. Rejected. |
| C. Program arguments (`--payplay.webhook-secret=...`) or `-D` system properties | Yes | Visible to every local user through `ps`; rejected outright. |
| D. The application reads secrets from files itself (`spring.config.import=configtree:`/`file:` or a custom loader) | Yes | Removes the secret from the process environment (`ps eww` shows nothing); one more configuration path and a file-permission check in the application. The best next step for a real deployment and the first improvement named by the migration trigger. |
| E. macOS Keychain or a secret manager | Yes | The production answer; needs an account or an OS integration that this lab avoids (no cloud account, generate and do not install). |

### Lab endpoints: how are they protected

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Present only with `payplay.lab.enabled=true`, otherwise 404; loopback only; no token (chosen by the design contract) | Yes | Simple scripts and tests; the surface does not exist by default. When lab mode is on, any local process, and any web page the user visits (DNS rebinding, a cross-site POST to `127.0.0.1:20501`), can call `POST /lab/reset` and the vendor-steering endpoints (item 12). |
| B. Same as A plus a per-start lab token header (as the Week 04 courier token and as this week's admin token) | Yes | Closes the browser-page and local-process holes at the price of one more secret in every lab script and in `Cli` options; the machinery exists already for the admin token. |
| C. Same as B plus a Host header check and an `Origin` check | Yes | Mitigates DNS rebinding as well; more filter code. This is the SAFEST of the three. |
| D. No lab endpoints at all; steer through the scripts and restarts | Yes | Smallest surface; the scenarios that need vendor modes and statistics (S05-02 to S05-12) would need restarts or an in-process hook. |

Labelled safest default: C (then B, then A). Trade-off: each step adds a secret or a filter to every lab script and test, which costs speed and simplicity. The design contract (brief section 3.6) chose A and records the exposure as known defect 12 (OPEN) because the lab runs one short-lived process on a laptop with fictional data; this ADR keeps that choice, states the risk, and names B and C as the upgrade path. If the lab is ever started with sensitive data or on a shared machine, use the safer option first.

### Admin token: how is reconciliation protected

| Option | Viable? | Assessment |
|---|---|---|
| A. A token required in `X-Admin-Token`, endpoint disabled (503) while none is configured, constant-time compare via SHA-256 digests (chosen) | Yes | Secure default: no token, no operation. One shared token, no rotation, no per-operator identity, no rate limit (item 10). |
| B. No authentication because the endpoint is loopback | Yes | Same hole as lab option A, applied to an operation that changes payment states. |
| C. Per-operator credentials with roles and an audit identity | Yes | The production design; needs an identity provider, which this curriculum treats in a later week. |
| D. Leave the endpoint always enabled with a default token | Yes | A default credential is a secret in the repository by another name; rejected. |

Selection criteria, in order: (1) no secret in the repository or on a command line, (2) unsafe features absent by default, (3) a failing safety check stops the start or the request, never degrades silently, (4) the same rule is visible in scripts, code and tests, (5) tolerable cost for a laptop lab.

## Decision

Secrets option A, lab option A with a stated residual risk, admin option A.

- Binding and start checks: [StartupChecks](../../src/main/java/com/senior/payplay/config/StartupChecks.java) is an `InitializingBean`; the beans that read secrets or settings are `@DependsOn("startupChecks")` in `ServiceBeans`, so an unsafe configuration is reported with a clear message before any of them fails with a lower-level error. Its messages name properties and lengths, never values. Rules: webhook secret not blank and at least 16 characters; admin token at least 16 characters when set; engine `refactored` or `legacy`, and `legacy` only with lab mode; routing value known; provider list non-empty, known, without duplicates; timeouts and ages in range; `server.address` a loopback address (`127.x.x.x`, `localhost`, `::1`; a missing value, which would bind all interfaces, is refused, as are `0.0.0.0`, private addresses and names).
- Defaults: [application.properties](../../src/main/resources/application.properties) sets `server.address=127.0.0.1`, `server.port=20501`, `payplay.lab.enabled=false`, `payplay.webhook-secret=${PAYPLAY_WEBHOOK_SECRET:}` and `payplay.admin-token=${PAYPLAY_ADMIN_TOKEN:}` (placeholders with empty defaults: no secret in the file), `management.endpoints.web.exposure.include=health`. [PayPlayProperties](../../src/main/java/com/senior/payplay/config/PayPlayProperties.java) overrides `toString` to print `webhookSecret=***, adminToken=***`, so logging the whole object cannot leak them.
- Start script: `scripts/start.sh` validates every option before building or stopping anything; scrubs the ambient `PAYPLAY_*` (except the consumed `PAYPLAY_HEAP`), `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS` from its own environment and prints only their NAMES; generates new secrets (48 characters from `od -An -N24 -tx1 /dev/urandom`, checked for length) under `umask 077`; builds the JVM command from non-secret arguments only (`--payplay.engine=...`, `--payplay.lab.enabled=...`); and starts the JVM from a subshell that unsets everything except `PATH`, `HOME`, `LANG` and `TMPDIR` and exports the two secret variables, so the secrets live only in that process's environment and in the mode-600 files. It drops the export attribute of its own variable names first (`export -n`), which fixes a Week 04 defect where an ambient variable with the same name as one of the script's variables made the scrub kill the subshell. It prints one `started ...` line and the pid, never a secret.
- Admin endpoint: [AdminController](../../src/main/java/com/senior/payplay/api/AdminController.java) answers 503 `admin_disabled` without a configured token, otherwise compares `SHA-256(expected)` with `SHA-256(presented)` through `MessageDigest.isEqual` (equal-length digests, so the comparison takes the same time for any content and any length) and answers 401 `unauthorized` on a miss. Scripts send the token through `curl -K -` (a configuration read from stdin), never as `-H` on the command line.
- Callback secret: [WebhookSigner](../../src/main/java/com/senior/payplay/core/WebhookSigner.java) (ADR-014) is created from the validated secret; the `Cli` `webhook` command signs inside its own process from `--secret-file`; the in-process emitter signs with the same bean.
- Lab surface: [LabController](../../src/main/java/com/senior/payplay/api/LabController.java) is `@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "true")`; [LabDisabledController](../../src/main/java/com/senior/payplay/api/LabDisabledController.java) is the mirror (`havingValue = "false", matchIfMissing = true`) and maps `/lab/**` for every method to 404 `not_found`. The lab controller reaches the vendors only through `config.LabVendors` (the `api` package never imports `provider.vendor`, ADR-010), and `/lab/config` shows effective settings without secrets. Scenarios that need the lab call `require_lab` and exit 2 when it is off; every scenario that mutates state starts with `POST /lab/reset`.
- Cli safety: [Loopback](../../src/main/java/com/senior/payplay/lab/Loopback.java) parses `--base` with `java.net.URI` and accepts only `http` or `https`, no user info, no path, query or fragment, and host exactly `127.0.0.1` or `localhost` (the host comes from the parsed URI, never from a substring, so `http://127.0.0.1@example.com` and `http://127.0.0.1.example.com` are refused) before any socket is opened. `WebhookCommand` requires exactly one of `--secret-file` and `--bad-signature`, reads the first line of a regular file of at most 4096 bytes, and its error messages never echo option values.
- Input hardening that protects the secrets indirectly: `BodyLimitFilter` (411 without `Content-Length` except the body-less reconcile, 413 above 4096 bytes, before any token check), `RequestIdFilter`, `NoStoreFilter`, the strict JSON reader, `ErrorBody` with no stack trace or class name, and messages that name fields, never values.
- Worked examples:
  1. Start with a bad secret. A secret of 8 characters (a hand-made `PAYPLAY_WEBHOOK_SECRET`, impossible through `start.sh`) refuses the start with `payplay.webhook-secret must be at least 16 characters`; the value is not in the message (`aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt`).
  2. Bind to everything. `--server.address=0.0.0.0` refuses the start with `server.address must be a loopback address (127.0.0.1)...` (`aNonLoopbackServerAddressIsRefused`, which tries `0.0.0.0`, `192.168.1.10`, `10.0.0.5`, `example.org` and `::`).
  3. Reconcile without a token. With no admin token configured: 503 `admin_disabled`; with a token and no header: 401 `unauthorized`; with the right header (read from `.run/admin-token` and sent through curl stdin): 200 with a `ReconcileReport` (`withoutAnAdminTokenReconcileIs503AndNothingElseChanges`, `aMissingOrWrongTokenIs401`).
  4. Lab off. `GET /lab/stats`, `POST /lab/reset` and `DELETE /lab/anything` all answer 404 `not_found` with the standard body (`everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff`).
  5. A typo in the Cli. `--base http://127.0.0.1.example.com:20501` is a usage error (exit 2) before a socket is opened (`webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened`).
  6. A card-like instrument. A 16-digit PAN-like string in `instrument` is rejected `invalid_instrument` and appears in no response body (S05-12; `aCardNumberLikeInstrumentIsRejectedAndNeverEchoed`).

## Rejected alternatives and reasons

- Secrets B and C: a secret in the repository or on a command line is a leak by construction. E and D are the right production directions and are named as migration targets.
- Lab B, C and D: accepted trade-off of the design contract, explicitly OPEN as item 12; B or C should be adopted before any use beyond a single-user laptop. D contradicts the scenario set.
- Admin B and D: an unauthenticated or default-credential state-changing endpoint is not acceptable even on loopback.
- TLS with a self-signed keystore (Week 04): out of scope here; the callback and admin traffic never leave the loopback interface in this lab, and generated artefacts must not need new installed software.

## Consequences

### Positive

- No secret exists in the repository, in `env.example`, in `application.properties`, in a script, in a document or in a test literal: there is a new random value per start (192 bits each) and per test JVM (`UUID`-based).
- An unsafe start fails loudly and early, with messages free of values (`StartupChecksTest`, 9 tests).
- Powerful features are absent by default: with lab mode off the whole `/lab/**` family is 404 for every method, and `payplay.engine=legacy` cannot start.
- The admin operation is off until a token exists, and the comparison does not leak length or prefix.
- The environment scrub removes a class of silent misconfiguration (`SERVER_ADDRESS=0.0.0.0` in the shell, an ambient `JAVA_TOOL_OPTIONS`).
- Tools cannot be pointed at a foreign host by a typo or a URL trick, so a signed callback or an admin call cannot leave the machine.

### Negative

- With lab mode on, `/lab/**` has no token: any local process and any page the user visits (DNS rebinding is not mitigated, a cross-site POST can reach `127.0.0.1:20501`) can reset state, take a vendor down or enable the faulty listener (item 12). Lab mode is not a state for a machine that holds anything real.
- The two secrets are readable by the same OS user: `.run/` files (mode 600) and `ps eww` (environment of the JVM; item 14, C-11). Option D (the application reading secret files) would remove the second exposure.
- One shared webhook secret for all providers and one shared admin token: no rotation, no per-operator identity, no rate limit, no timestamp (items 3 and 10).
- Container-level rejections (an invalid request line, bad percent-encoding) use Spring Boot's error body, not the contract body, and the MVC handler adds `not_acceptable` and `request_error` codes (item 15); the no-secret property still holds, the shape is just different.
- The loopback test `isLoopback` accepts any `127.x.y.z` string that matches three digit groups (including values that are not valid addresses, which would then fail at bind time) and the IPv6 forms `::1`; it is a string check, not a resolution.
- Unknown provider on `/webhooks/{provider}` answers 404 before any signature check (the provider list is public anyway at `GET /api/v1/providers`).
- A scrub subshell and `export -n` trick are shell-version sensitive (C-09); a new variable naming collision would need the same care.

## Risks and failure modes

- A developer starts the JVM by hand (`java -jar target/payplay.jar`) with the secrets on the command line to "make it work": the secure path is `start.sh`; the properties file has empty placeholders, so a hand start without the variables refuses (blank secret).
- A secret printed by a future log statement: `PayPlayProperties.toString` is masked, but a statement that logs `props.webhookSecret()` is not caught by a test; S05-12 greps `.run/logs/app.log` for the token and secret values (read from the files, never printed), which is the detector.
- `.run/` copied into a ZIP or a screenshot: secrets are per start and worthless after a restart, which limits but does not remove the leak; `bash scripts/reset.sh --yes` deletes `.run/`.
- Lab mode left on while browsing the web: use lab mode only for the scenario session and stop the application afterwards (`bash scripts/stop.sh`).
- A reverse proxy or port forward exposes 20501: the application cannot see it; the loopback rule protects only what binds to it.

## Operational burden

Low. New secrets at every start (no rotation procedure needed), `.run/` removed by `reset.sh --yes`, one lab flag, one admin token file. The cost appears when someone wants a persistent token: there is none by design.

## Reversibility

HIGH for the lab and admin options (a token and a Host or Origin check can be added in one filter plus the scripts' header); MEDIUM for the secret-handling convention (every script and the Cli follow it).

## Evidence and verification

- Tests (PREDICTED to pass, not run): `StartupChecksTest` (9: `aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt`, `aShortAdminTokenIsRefusedButABlankOneIsAllowed`, `theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused`, `anUnknownRoutingValueIsRefused`, `aNonLoopbackServerAddressIsRefused`, `unknownEmptyOrRepeatedProvidersAreRefused`, `valuesOutOfRangeAreRefused`, `validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade`, `thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff`), `AdminApiTest` (6, including `aMissingOrWrongTokenIs401`, `theBodyIsIgnoredAndAMissingContentLengthIsTolerated`), `LabDisabledTest` (3: `everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff`, `theApiKeepsWorkingAndOnlyHealthIsExposed`, `withoutAnAdminTokenReconcileIs503AndNothingElseChanges`), `LabApiTest.configShowsTheEffectiveSettingsWithoutSecrets`, `InputHardeningTest` (11, including `aMissingContentLengthIs411BeforeAnyOtherCheck`, `anOversizeBodyIs413BeforeAnyTokenOrJsonCheck`, `onlyApplicationJsonWithUtf8IsAccepted`, `aCardNumberLikeInstrumentIsRejectedAndNeverEchoed`, `noErrorBodyLeaksInternals`, `theRequestIdIsEchoedWhenValidAndReplacedWhenNot`, `everyApiAndWebhookResponseIsNoStore`), `CliDispatchTest` (`nonLoopbackBaseIsRefusedByEveryNetworkCommand`, `loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks`), `CliGatewayTest` (`webhookIsSignedWithTheFirstLineOfTheSecretFile`, `webhookUsageErrorsExitTwoAndNeverEchoTheSecret`, `webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened`), `ArgsTest.unknownOptionIsAUsageErrorAndDoesNotEchoTheValue`, `WebhookSignerTest.differentSecretsSignDifferentlyAndABlankSecretIsRefused`, `ArchitectureRulesTest.theWebLayerDoesNotReachIntoVendorsOrLegacy`. Test secrets are random per JVM (`UUID` in `AbstractPayPlayTest`), never literals.
- Scenarios: S05-12 (twelve bad inputs with exact statuses and error codes; no body contains a stack trace or class name; the webhook secret and the admin token never appear in any response or in `.run/logs/app.log`; PREDICTED, UNVERIFIED until run), S05-05 (reconcile without a token is 401), S05-09 (a bad webhook signature is 401 and changes nothing), S05-11 (lab patterns), every lab scenario (`require_lab`, exit 2 when lab mode is off).
- Checks: C-04 (HmacSHA256 and `MessageDigest.isEqual`), C-07 (JDK `HttpClient` and `Content-Length`), C-09 (bash 3.2 and macOS tools), C-10 (curl `-K -` and `-w`), C-11 (secrets visible through `ps eww`), C-12 (relaxed binding of the two environment variables), C-15 (body-limit filter and 411 for chunked requests).

## Migration trigger

Reconsider if: the application is started on a shared or remote machine, or with any non-fictional data (adopt lab option C first: token, Host and Origin checks, then drop lab mode entirely from production artefacts); the secrets must not be visible in the process environment (Option D: read them from mode-600 files through Spring's config import, or a secret manager); several operators or providers appear (per-operator credentials, per-provider webhook secrets with rotation and a timestamp window, items 3 and 10); a real network or TLS is introduced (TLS termination and mutual TLS for callbacks, ADR-014); a log statement leaks a secret once (add a log-redaction test).

## Links

- [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md) (port table and local tools), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (secrets and identity entries), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-20 authentication state, relevant to the per-operator identity direction), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (security technologies)
- [../02-SETUP.md](../02-SETUP.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 3](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md)
