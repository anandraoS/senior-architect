# 07 - Configuration (Week 07, OrderTown Modular Shop Lab)

Status: GENERATED / NOT EXECUTED. This document lists every property and environment variable that the three apps and the scripts read, as written in the files; no value was verified by running anything. Behaviour that depends on Spring Boot 4.0.0 / Spring 7 binding (relaxed names, conversion of values) is marked "verify on the Mac". There is no secret in this week: no database, no password, no token, no API key; none must ever be added to a configuration file, an environment variable or a command line.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | [ADR-010](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md) | [ADR-012](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md) | [ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md) | foundation: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)

## 1. Where a setting comes from (precedence)

Spring Boot reads settings from several sources; the first that defines a name wins. The relevant order for this project, highest first (verify on the Mac):

| Rank | Source | How the scripts use it |
|---|---|---|
| 1 | command-line arguments of `java -jar`, for example `--ordertown.lab.enabled=true` | `start.sh` passes EVERY setting this way, so nothing else can override it |
| 2 | operating-system environment variables with the relaxed names (`ORDERTOWN_LAB_ENABLED`, `SERVER_PORT`, ...) | `start.sh` starts the JVM with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`), so no ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*` or `OT_*` variable reaches it |
| 3 | `application.properties` inside the jar (`apps/<dir>/src/main/resources/application.properties`) | the defaults of section 3 |
| 4 | defaults written in code (`@Value` with a default, `FulfilmentProperties.DEFAULT_SLOW_MS`, `Boolean.FALSE`) | only reached when a property is absent |

Consequences: (a) the properties files are the defaults, the scripts are the overrides; (b) if you run a jar yourself with `java -jar` the ambient environment is NOT cleaned and `SERVER_ADDRESS=0.0.0.0` in your shell would be seen, and then refused by `StartupChecks` (the safety net does not depend on the script); (c) `server.port` is fixed by the files and by `start.sh` (there is no `--port`), the Spring tests use random ports.
The tests are configured by annotation properties (for example `ordertown.lab.enabled=true` in `ModularContractTest`), never by a file or the environment: `test.sh` removes `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*` and `FULFILMENT_*` from its own environment before Maven starts.

## 2. Ports and binding

| Port | App | Property | Value | Changeable? |
|---|---|---|---|---|
| 20701 | modular | `server.port` | 20701 | not by script (no `--port`); `start.sh` also passes `--server.port=20701` |
| 20702 | baseline | `server.port` | 20702 | same, `--server.port=20702` |
| 20703 | fulfilment service | `server.port` | 20703 | same, `--server.port=20703` |
| (none) | all three | `server.address` | `127.0.0.1` | NO: any other value, or a missing value, makes the app refuse to start (section 4) |

The ports follow `20000 + week * 100 + n` ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) port table). The default URL of the service in the modular app is `http://127.0.0.1:20703`. If you change a port by running a jar yourself (`java -jar ... --server.port=...`), the scripts, scenarios and the `Host` check of the lab guard assume the fixed ports; the guard compares the Host header with the port of the CONNECTION, so a changed port still works for `curl`, but `health.sh`, `reset.sh` and the scenarios will not find the app. This is unsupported.
No database port, no Docker port, no management port exists: actuator shares the main port.

## 3. The properties of each app

All settings below are read at startup and need a restart to change; there is no refresh endpoint and no dynamic reconfiguration.

### 3.1 Modular app (`apps/modular/src/main/resources/application.properties`)

| Property | Default | Allowed | Read by | Effect and validation | Restart |
|---|---|---|---|---|---|
| `server.address` | `127.0.0.1` | exactly `127.0.0.1` | Boot; `platform.config.StartupChecks` | the listener binds loopback only; any other value or none: refused (`server.address must be 127.0.0.1: OrderTown is a local lab`) | yes |
| `server.port` | `20701` | a free TCP port | Boot | HTTP port; fixed by `start.sh` | yes |
| `spring.main.banner-mode` | `off` | Boot values | Boot | no startup banner in `.run/modular.log` | yes |
| `spring.mvc.problemdetails.enabled` | `false` | `true` or `false` | Boot | keeps Boot's problem-details format off so every error is the three-field contract body (`platform.web.ApiExceptionHandler`) | yes |
| `spring.web.resources.add-mappings` | `false` | `true` or `false` | Boot | no static resource handler: an unknown path is a 404 `not_found` in the contract body | yes |
| `management.endpoints.web.exposure.include` | `health` | endpoint ids | Actuator | only `/actuator/health` is exposed | yes |
| `management.endpoint.health.show-details` | `never` | `never`, `when-authorized`, `always` | Actuator | health answers `{"status":"UP"}` without details; keep `never` | yes |
| `ordertown.lab.enabled` | `false` | exactly `true` or `false` | `OrderTownProperties` (binder), `@ConditionalOnProperty` on `platform.web.LabController`, `platform.web.LabGuardFilter` | `true` exposes `/lab/**` behind the guard; `false`: every method on `/lab/**` answers 404 `not_found` before the guard. Use only `true` or `false`: the controller is registered only for the text `true`, while the binder also accepts words such as `yes` (verify on the Mac), which would give a 404 from a missing controller | yes |
| `ordertown.fulfilment.mode` | `in-process` | `in-process` or `remote` | `StartupChecks`, `fulfilment.internal.PortSelection`, `OrderTownProperties` (reported by `/lab/info`) | `in-process` wires `LocalFulfilmentPort` (and its resettable `LocalShipmentLedger`); `remote` wires `HttpFulfilmentPort`; another value is refused (twice: by `StartupChecks`, and by a fourth bean of `PortSelection` as a second line of defence) | yes |
| `ordertown.fulfilment.url` | `http://127.0.0.1:20703` | `http://127.0.0.1:<port>` or `http://localhost:<port>` (port 1..65535, no user info, path empty or `/`, no query, no fragment) | `StartupChecks` (only when mode is `remote`), `PortSelection` (`@Value`, same default) | base URL of the service; the client posts to `{url}/api/v1/shipments`; ignored in `in-process` mode (not even validated) | yes |
| `ordertown.fulfilment.connect-timeout-ms` | `500` | integer 100..10000 | `StartupChecks`, `PortSelection` (`@Value`, default 500) | maximum time to establish the TCP connection of the remote client; missing, non-numeric or outside the range: refused | yes |
| `ordertown.fulfilment.read-timeout-ms` | `2000` | integer 100..10000 | `StartupChecks`, `PortSelection` (`@Value`, default 2000) | the REQUEST timeout of the remote client (`HttpRequest.timeout`): the longest wait for the answer to one `POST /api/v1/shipments`. The name says "read" but it bounds the wait for the response headers, not a slow body (known defect 22); missing, non-numeric or outside the range: refused | yes |

The two timeout properties and the mode are checked even in `in-process` mode (a bad timeout is refused although the remote client is not built), because the check is one function over the five values.

### 3.2 Baseline app (`apps/baseline/src/main/resources/application.properties`)

| Property | Default | Allowed | Read by | Effect and validation | Restart |
|---|---|---|---|---|---|
| `server.address` | `127.0.0.1` | exactly `127.0.0.1` | Boot; `baseline.config.StartupChecks` | loopback only; other or missing: refused (`server.address must be 127.0.0.1: OrderTown is a local lab`) | yes |
| `server.port` | `20702` | a free TCP port | Boot | HTTP port; fixed by `start.sh` | yes |
| `spring.main.banner-mode` | `off` | Boot values | Boot | no banner | yes |
| `spring.mvc.problemdetails.enabled` | `false` | `true` or `false` | Boot | every error is the contract body (`baseline.config.ApiExceptionHandler`) | yes |
| `spring.web.resources.add-mappings` | `false` | `true` or `false` | Boot | no static resources | yes |
| `management.endpoints.web.exposure.include` | `health` | endpoint ids | Actuator | only health | yes |
| `management.endpoint.health.show-details` | `never` | `never`, `when-authorized`, `always` | Actuator | no details | yes |
| `ordertown.lab.enabled` | `false` | exactly `true` or `false` | `baseline.config.LabGuardFilter` (reads it once, as a Boolean, default false, when the filter is created) | `true` lets `/lab/**` pass the guard to `baseline.controller.LabController` (which is always registered: the FILTER is the gate); `false`: every method on `/lab/**` answers 404 `not_found` | yes |

The baseline has NO `ordertown.fulfilment.*` properties: its fulfilment is always in-process, and `/lab/info` reports `fulfilmentMode` `in-process` by constant. Passing `--ordertown.fulfilment.mode=...` to the baseline jar is silently ignored by it (the script refuses the flag for any app but modular).

### 3.3 Fulfilment service (`apps/fulfilment-service/src/main/resources/application.properties`)

| Property | Default | Allowed | Read by | Effect and validation | Restart |
|---|---|---|---|---|---|
| `server.address` | `127.0.0.1` | exactly `127.0.0.1` (surrounding blanks are stripped) | Boot; `fulfilment.config.StartupChecks` | loopback only; other or missing: refused (`server.address must be 127.0.0.1: the fulfilment service is a local lab`) | yes |
| `server.port` | `20703` | a free TCP port | Boot | HTTP port; fixed by `start.sh` | yes |
| `spring.main.banner-mode` | `off` | Boot values | Boot | no banner | yes |
| `spring.mvc.problemdetails.enabled` | `false` | `true` or `false` | Boot | every error is the contract body (`api.ApiExceptionHandler`) | yes |
| `spring.web.resources.add-mappings` | `false` | `true` or `false` | Boot | no static resources | yes |
| `management.endpoints.web.exposure.include` | `health` | endpoint ids | Actuator | only health; the lab mode never changes it | yes |
| `management.endpoint.health.show-details` | `never` | `never`, `when-authorized`, `always` | Actuator | no details | yes |
| `fulfilment.lab.enabled` | `false` | exactly `true` or `false` | `FulfilmentProperties`, `@ConditionalOnProperty` on `api.LabController`, `api.LabGuardFilter` | `true` exposes `/lab/reset`, `/lab/mode`, `/lab/info` behind the guard; `false`: every method on `/lab/**` answers 404 `not_found` | yes |
| `fulfilment.lab.slow-ms` | `4000` | integer 100..30000 | `FulfilmentProperties`, `StartupChecks`, `api.ShipmentController` | the delay of the lab mode `SLOW` in milliseconds; checked at startup even when the lab is off; outside the range: refused (`fulfilment.lab.slow-ms must be between 100 and 30000`) | yes |

The service has no mode property: its lab mode (`NORMAL`, `FAIL`, `SLOW`, `EVOLVED`) is RUNTIME state held in `config.LabMode` and changed only by `POST /lab/mode?name=...`; it is `NORMAL` after a start and after `POST /lab/reset`, and it is lost with the process.

## 4. Startup refusals (secure defaults, fail fast, name the property)

A refusal is an `IllegalStateException` thrown while the Spring context is built; Spring Boot logs it and the JVM exits with a non-zero status, so `start.sh` sees the process die, prints the last 30 log lines and exits 1. The messages name the PROPERTY and never a value (a value could be a URL with user info). The first violation throws; later rules are not evaluated.

| # | App | Rule | Message (verbatim) | Where | Plain test |
|---|---|---|---|---|---|
| 1 | modular | `ordertown.fulfilment.mode` is null or not `in-process` / `remote` | `ordertown.fulfilment.mode must be in-process or remote` | `platform.config.StartupChecks` (a `BeanFactoryPostProcessor`: runs before the first singleton exists) and `fulfilment.internal.PortSelection` (fourth bean, same text) | `StartupChecksPlainTest`, `PortSelectionPlainTest` |
| 2 | modular | mode `remote` and the URL is null or blank | `ordertown.fulfilment.url is required when ordertown.fulfilment.mode=remote` | `StartupChecks` | `StartupChecksPlainTest` |
| 3 | modular | mode `remote` and the URL is not `http://127.0.0.1:<port>` or `http://localhost:<port>` with port 1..65535, no user info, path empty or `/`, no query, no fragment | `ordertown.fulfilment.url must be http://127.0.0.1:<port> or http://localhost:<port> (loopback only, no user info, no path)` | `StartupChecks` | `StartupChecksPlainTest` |
| 4 | modular | `ordertown.fulfilment.connect-timeout-ms` missing, non-numeric or outside 100..10000 | `ordertown.fulfilment.connect-timeout-ms must be between 100 and 10000` | `StartupChecks` | `StartupChecksPlainTest` |
| 5 | modular | `ordertown.fulfilment.read-timeout-ms` missing, non-numeric or outside 100..10000 | `ordertown.fulfilment.read-timeout-ms must be between 100 and 10000` | `StartupChecks` | `StartupChecksPlainTest` |
| 6 | modular | `server.address` is not exactly `127.0.0.1` (a missing value would bind every interface and is refused too) | `server.address must be 127.0.0.1: OrderTown is a local lab` | `StartupChecks` | `StartupChecksPlainTest` |
| 7 | baseline | `server.address` is not `127.0.0.1` after stripping blanks, or missing | `server.address must be 127.0.0.1: OrderTown is a local lab` | `baseline.config.StartupChecks` (an `InitializingBean`) | `StartupChecksPlainTest` (baseline) |
| 8 | service | `server.address` is not `127.0.0.1` after stripping blanks, or missing | `server.address must be 127.0.0.1: the fulfilment service is a local lab` | `fulfilment.config.StartupChecks` (an `InitializingBean`) | `StartupChecksPlainTest` (service) |
| 9 | service | `fulfilment.lab.slow-ms` below 100 or above 30000 | `fulfilment.lab.slow-ms must be between 100 and 30000` | `fulfilment.config.StartupChecks` | `StartupChecksPlainTest` (service) |

Why the modular check is a `BeanFactoryPostProcessor`: it runs after the bean definitions are loaded and BEFORE the first singleton is created and reads the `Environment` directly. A plain bean would be created in registration order, after the `billing` and `fulfilment` beans; with `ordertown.fulfilment.mode=bogus` no `FulfilmentPort` bean exists, the wiring of `FulfilmentSubscriber` would fail first with a generic "no qualifying bean" error, and the refusal that names the property would never be reached. The baseline and the service have no such ordering problem and use `InitializingBean` checks. All behaviour of Spring's bean lifecycle here is UNVERIFIED until run (C-16).

Things the rules deliberately do NOT do: they do not read the lab flag (a bad `ordertown.lab.enabled` value is a plain Boot binding error); they do not validate `ordertown.fulfilment.url` in `in-process` mode; they do not check that the service is reachable (a dead service is a runtime failure, handled by redelivery, not a startup refusal). The script `start.sh` adds its own earlier refusals for bad option combinations (section 5), which are not the same thing as these.

PREDICTED refusal drills (S07-12 asserts them; each is a non-zero exit and the property name in the output, none was run):

| Drill | Command (working directory `week-07`; the jar must be built) | PREDICTED message names |
|---|---|---|
| bogus mode through the script | `bash scripts/start.sh --app modular --fulfilment-mode bogus --lab` | the script refuses first: `unknown fulfilment mode 'bogus': --fulfilment-mode must be in-process or remote` (exit 1, no JVM started) |
| bogus mode in the jar | `java -jar apps/modular/target/ordertown-modular.jar --server.port=0 --server.address=127.0.0.1 --ordertown.fulfilment.mode=bogus` | `ordertown.fulfilment.mode` |
| non-loopback remote URL | `bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703` | `ordertown.fulfilment.url` (in `.run/modular.log`; the script prints the last 30 lines and exits 1) |
| URL with a path | `java -jar ... --ordertown.fulfilment.mode=remote --ordertown.fulfilment.url=http://127.0.0.1:20703/evil` | `ordertown.fulfilment.url` |
| too short a timeout | `java -jar ... --ordertown.fulfilment.read-timeout-ms=5` | `ordertown.fulfilment.read-timeout-ms` |
| bind to every interface | `java -jar ... --server.address=0.0.0.0` | `server.address` |

## 5. `start.sh`: flags, environment and what reaches the JVM

`bash scripts/start.sh --app NAME [--fulfilment-mode in-process|remote] [--fulfilment-url URL] [--lab] [--heap 256m]` (from `week-07`). Every option is validated BEFORE anything is built or stopped.

| Flag | Values | Default | Becomes (JVM argument) | Refused when |
|---|---|---|---|---|
| `--app` | `modular`, `baseline`, `fulfilment` | required | selects the jar `apps/<dir>/target/<jar>` and the port | missing or unknown |
| `--fulfilment-mode` | `in-process`, `remote` | `in-process` (modular) | `--ordertown.fulfilment.mode=<m>` (modular only) | used with another app; any other value |
| `--fulfilment-url` | a plain URL: `scheme://` then letters, digits and `. _ : @ / % -` only, at most 200 characters | the app default `http://127.0.0.1:20703` | `--ordertown.fulfilment.url=<url>` (modular, remote mode only) | used with another app, or without `--fulfilment-mode remote`, or with a character outside the set. Whether the URL is ACCEPTABLE (loopback, no path) is decided by `StartupChecks` in the app, not by the script |
| `--lab` | flag | off | `--ordertown.lab.enabled=true` (modular, baseline) or `--fulfilment.lab.enabled=true` (service); without the flag the script passes `=false` explicitly | never |
| `--heap` | digits then `m` or `g` (for example `256m`, `2g`), at most five digits | `OT_HEAP` from the environment or `.env`, else `256m` | `-Xmx<value>` | a value that does not match `^[0-9]{1,5}[mMgG]$` |
| `--port` | not offered | | | always refused: `--port is not offered: the ports are fixed (20701, 20702, 20703)` |
| `-h`, `--help` | | | prints the header of the script | |

The JVM command is `java -Xmx<heap> -jar apps/<dir>/target/<jar> --server.port=<fixed> --server.address=127.0.0.1 <lab flag> [<mode> [<url>]]` started with `nohup` in the background; its output is appended to `.run/<app>.log`. Always passed: `--server.address=127.0.0.1` and `--server.port`. No JVM tuning flag other than `-Xmx` is set (no GC choice, no `-XX` option, no JMX, no remote debug port): the defaults of JDK 21 apply.
It refuses to start (exit 1) when a live pid file of the same app exists (`stop.sh` first) or when something that is not ours already listens on the port (it prints `lsof` lines when available). It waits at most 60 seconds for `GET /actuator/health` to answer `"status":"UP"`.

## 6. Environment variables

| Variable | Read by | Meaning | Default | Notes |
|---|---|---|---|---|
| `OT_HEAP` | `start.sh` (through `lib.sh`) | the `-Xmx` of each app JVM, `^[0-9]{1,5}[mMgG]$` | `256m` | from the real environment, or from `.env` when not exported; `--heap` wins over both; an invalid value is refused by `start.sh` with `--heap must look like 256m or 2g` (the message says `--heap` also when the bad value came from the environment) |
| `PATH` | all scripts and the started JVMs | selects `java`, `mvn`, `curl`, `lsof` | yours | the way to select a JDK 21 per command ([02 Setup](02-SETUP.md) section 3) |
| `HOME`, `LANG`, `TMPDIR` | the started JVMs; `TMPDIR` also by `lib.sh` (temporary header files) | | yours | the only other variables the JVM inherits |
| `JAVA_HOME` | Maven only | selects the JDK of `mvn` | unset | the scripts never read or change it; a stale value is the classic cause of a wrong-JDK build |
| `API_OMIT_LAB_HEADER` | `lib.sh` `api` (scenario helper) | `true` makes a call omit `X-OrderTown-Lab` so a scenario can prove `lab_header_required` | unset | for scenarios only |
| `ORDERTOWN_LIB_LOADED` | `lib.sh` | internal guard so the library loads once | set by `lib.sh` | do not set it |

Variables the scripts REMOVE so they cannot change behaviour: for the started JVM everything except `PATH`, `HOME`, `LANG`, `TMPDIR` (the effect of `env -i`); `start.sh` also names, in its report line `ignored inherited variables`, the ones it removed with the prefixes `OT_` (except `OT_HEAP`), `ORDERTOWN_`, `FULFILMENT_`, `SPRING_`, `SERVER_`, `MANAGEMENT_` and the names `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS` (names only, never values); `test.sh` removes the prefixes `SPRING_`, `SERVER_`, `MANAGEMENT_`, `ORDERTOWN_`, `FULFILMENT_` before Maven starts.
Relaxed-name environment variables exist as an alternative for a jar you start yourself (UNVERIFIED, verify on the Mac): `ORDERTOWN_LAB_ENABLED`, `ORDERTOWN_FULFILMENT_MODE`, `ORDERTOWN_FULFILMENT_URL`, `ORDERTOWN_FULFILMENT_CONNECT_TIMEOUT_MS`, `ORDERTOWN_FULFILMENT_READ_TIMEOUT_MS`, `FULFILMENT_LAB_ENABLED`, `FULFILMENT_LAB_SLOW_MS`, `SERVER_ADDRESS`, `SERVER_PORT`. The scripts never use them.

## 7. `.env` and `env.example`

`env.example` (the spec calls it `.env.example`; the generation tool could not write a name that starts with `.env`) contains ONE key: `OT_HEAP=256m`, plus comments. `lib.sh` `load_env_file` reads `week-07/.env` if it exists, at load time of every script:

- only the keys in `ENV_KEYS` (`OT_HEAP`) are read; every other line is ignored; the file is parsed line by line and NEVER sourced as shell code;
- a value may contain only letters, digits, dot, underscore and dash (one pair of double quotes is removed); an empty value or another character makes the line ignored with the message `ignoring .env value for OT_HEAP (empty or unsupported characters)`;
- an exported variable ALWAYS wins over the file; the flag `--heap` wins over both; `start.sh` reports the source of the heap as `flag --heap`, `.env (OT_HEAP)`, `environment (OT_HEAP)` or `script default`.

`.env` is git-ignored. No secret is stored there, and none belongs there.

## 8. Values that are NOT configurable (constants in code or scripts)

These are not properties; changing one means editing code or a script and rebuilding. They are listed because a learner will look for a knob.

| Constant | Value | Where | Why it is fixed |
|---|---|---|---|
| Lab guard header name and value | `X-OrderTown-Lab: 1` (exact value `1`) | modular `shared.web.LabGuard`, baseline `config.LabGuardFilter`, service `api.LabGuard` | a custom header forces a CORS preflight that no endpoint answers; a configurable value would invite a shared "token" that is not one |
| Lab guard Host rule | `127.0.0.1:<port>` or `localhost:<port>` with the port of the connection | the same three classes | blocks DNS rebinding; not configurable on purpose |
| Request body cap | 16 KiB (`MAX_BODY_BYTES = 16 * 1024`), read with a bound (`readNBytes(max + 1)`); an empty body is also refused; larger or empty answers 400 `invalid_request` | modular `shared.web.ApiJson`, baseline `config.JsonSupport`, service `api.StrictBodyReader` | an order has at most 5 lines; the bound stops a memory attack |
| Response cap of the remote client | 64 KiB (`MAX_BODY_CHARS = 64 * 1024`), checked after the body is buffered (known defect 22) | `fulfilment.internal.remote.HttpFulfilmentPort` | a receipt is tiny |
| Remote client transport | HTTP/1.1, no redirects, no proxy, one `HttpClient` per port, no retry, no circuit breaker (known defect 10) | `HttpFulfilmentPort` | keeps the failure model simple |
| Lines per order, quantity range | 1..5 lines, quantity 1..100 | modular `ordering.internal.OrderService` (`MAX_LINES`, `MAX_QUANTITY`), the baseline equivalent, service `ShipmentRules` | the contract |
| Tax | 18 percent, `(subtotal * 18 + 50) / 100` | `billing.internal.InvoiceService`, baseline `BillingService` | the contract |
| Event log size | the last 1000 envelopes | `platform.bus.EventLog` | bounded memory |
| Failing-listener names | `billing`, `fulfilment`, `inventory`, `ordering`, `none` (baseline: `billing`, `fulfilment`, `none`) | `platform.bus.FailureSwitch`, baseline `config.FailureSwitch` | the subscriber names |
| Service lab modes | `NORMAL`, `FAIL`, `SLOW`, `EVOLVED` (exact upper case) | `config.LabMode` | the contract |
| Fixture | P1 "Notebook" 25000 stock 5; P2 "Desk Lamp" 120000 stock 1; currency `INR` | `shared.Fixture`, baseline `config.Fixture` | the story |
| Health wait of `start.sh` | 60 seconds, polling every 0.5 s | `scripts/start.sh` | bounded waits |
| Stop wait of `stop.sh` | 10 seconds after SIGTERM, then SIGKILL of that pid tree only | `scripts/stop.sh` | bounded waits |
| Failed start report | the last 30 lines of `.run/<app>.log` | `scripts/start.sh` | |
| Default heap | `256m` | `scripts/start.sh` | `OT_HEAP` and `--heap` override it |
| HTTP timeouts of `curl` in scripts | 30 s total for a scenario call (`http_call`), 2 s for the readiness probe, 3 s for `health.sh` | `scripts/lib.sh`, `start.sh`, `health.sh` | bounded waits; a scenario that expects a slow service passes its own `--max-time` |
| Maven plugin versions and dependency versions | Boot 4.0.0 (parent), ArchUnit 1.4.1 (property `archunit.version`), `build-helper-maven-plugin` 3.6.0 | the three `pom.xml` | pinned, UNVERIFIED (C-01, C-02, C-03) |
| Java release | 21 (`java.version`) | the three `pom.xml`; `require_java21` in the scripts | |

## 9. Relationships between settings (tuning notes, PREDICTED reasoning)

| Question | Reasoning | What would prove it wrong |
|---|---|---|
| Why does the SLOW mode (4000 ms) make the order give up after about 2000 ms? | the remote client's request timeout is `ordertown.fulfilment.read-timeout-ms` = 2000 and the service sleeps `fulfilment.lab.slow-ms` = 4000, so the client times out first; the order answers 201 `INVOICED` after roughly the request timeout, not after the delay (PREDICTED; S07-10 asserts at least 1500 ms and at most 9999 ms) | an elapsed time near 4000 ms means the request timeout is not applied |
| What if `fulfilment.lab.slow-ms` is lower than `read-timeout-ms`? | the call completes and the order ends `SHIPPED`, only slower; set `slow-ms` above the timeout to provoke the failure and below it to see a slow success | a failure with `slow-ms` below the timeout means the timeout is not the only bound |
| Why is the connect timeout (500 ms) shorter than the request timeout (2000 ms)? | on loopback a connection is established in well under a millisecond or refused at once; a connect that takes 500 ms is already a failure, whereas a shipment creation may take longer | none: both are bounded by 100..10000 |
| Why 100 as the minimum timeout? | a smaller value is within the noise of a JVM garbage collection pause and would make the lab flaky; 5 ms is refused (S07-12) | |
| Why a maximum of 10000 ms? | the order request holds the bus lock while it waits for the service, so every order is serialised behind it (known defect 17); a long timeout parks every request | an order taking longer than the timeout while the lock is free |
| Can two apps share one service? | the baseline never calls the service; one modular app in `remote` mode is the intended pairing. Two modular apps would need two ports, which the scripts do not offer | |
| What does `remote` mode add to the order latency? | a loopback HTTP round trip with connection setup per call is added to an in-process method call: PREDICTED slower per order; no number is claimed (blank table in [11 Performance](11-PERFORMANCE.md)) | a measurement within run-to-run noise of the in-process mode |

## 10. Restart matrix

| What changes | Needs a restart of | Notes |
|---|---|---|
| any property of section 3 | that app | no refresh endpoint; `start.sh` stops nothing, so `stop.sh NAME` first |
| `--lab` on or off | that app | the lab endpoints exist or not for the life of the process |
| `--fulfilment-mode`, `--fulfilment-url` | the modular app | the port adapter is chosen at startup; the service is unaffected |
| `OT_HEAP`, `--heap` | that app | `-Xmx` is a JVM flag |
| `.env` | the next `start.sh` only | the file is read at the start of each script run |
| the failing listener (`/lab/fail`) | nothing | runtime state; cleared by `listener=none`, by `/lab/reset` and by a restart |
| the service lab mode (`/lab/mode`) | nothing | runtime state; `NORMAL` after `/lab/reset` and after a restart |
| the fixture and every sequence | nothing | `POST /lab/reset` (all state is in memory); a restart also resets everything |
| the contract suites, scenarios, scripts | nothing | read by `test.sh` and `run-scenario.sh` at each run |

## 11. Secrets

There is no secret in Week 07 (known defect 5 concerns authentication, not secrets): no database, no password, no token, no API key, no certificate. Consequently no configuration file, environment variable, command line, URL, log line or response body carries one, and no variable name here is a placeholder for one. `ps` shows the command line of each app: it contains only ports, `127.0.0.1`, the lab flag, the fulfilment mode and a loopback URL, all fine to share. If a later change introduces a credential, it must go through an environment variable or a mode 600 file, never an argument or a properties file (the rule of Week 06).

## 12. Quick reference: every knob in one table

| Knob | Where | Default | Allowed | Applies to |
|---|---|---|---|---|
| `ordertown.lab.enabled` | properties, `--lab` | `false` | `true`, `false` | modular, baseline |
| `fulfilment.lab.enabled` | properties, `--lab` | `false` | `true`, `false` | service |
| `ordertown.fulfilment.mode` | properties, `--fulfilment-mode` | `in-process` | `in-process`, `remote` | modular |
| `ordertown.fulfilment.url` | properties, `--fulfilment-url` | `http://127.0.0.1:20703` | loopback `http://host:port` | modular, remote mode |
| `ordertown.fulfilment.connect-timeout-ms` | properties | `500` | 100..10000 | modular |
| `ordertown.fulfilment.read-timeout-ms` | properties | `2000` | 100..10000 | modular |
| `fulfilment.lab.slow-ms` | properties | `4000` | 100..30000 | service |
| `server.address` | properties, fixed by `start.sh` | `127.0.0.1` | `127.0.0.1` only | all |
| `server.port` | properties, fixed by `start.sh` | 20701 / 20702 / 20703 | fixed | all |
| `OT_HEAP`, `--heap` | environment, `.env`, flag | `256m` | `^[0-9]{1,5}[mMgG]$` | all, through `start.sh` |
| `spring.*`, `management.*` | properties | see section 3 | | all |
