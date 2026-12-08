# 07 - Configuration (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Every default below was read from `src/main/resources/application.properties`, `config/PayPlayProperties.java`, `config/StartupChecks.java`, `config/ServiceBeans.java`, `pom.xml`, `env.example` and the scripts in `scripts/`.
Nothing was started, so every "effective value" line, every predicted output and every timing is PREDICTED, ILLUSTRATIVE or an ASSUMPTION; the profile tables of section 17 are BLANK until measured. Anything that depends on macOS, the JDK output
format, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).

Related: the code that reads each key is in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the procedures in [08-RUNBOOK.md](08-RUNBOOK.md), the setup steps in [02-SETUP.md](02-SETUP.md), the security reasoning in
[12-SECURITY.md](12-SECURITY.md), the capacity reasoning in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), the scenarios that change a key in
[09-SCENARIOS.md](09-SCENARIOS.md). Foundation background: [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Layers and precedence, 2 application.properties key by key, 3 The typed view PayPlayProperties, 4 Relaxed binding and environment variables, 5 start.sh flags and the Spring arguments they pass, 6 The other scripts,
7 Lab tool options, 8 Maven and pom, 9 Ports, 10 Startup refusals (StartupChecks and the scripts), 11 Fixed values that are not keys, 12 Effective values and log lines, 13 The .env file, 14 The .run folder, 15 Secret handling,
16 Restart matrix, 17 Profiles and BLANK measurement tables, 18 Mistakes table, 19 Verify on the Mac.

All commands run from `week-05` (the project root) unless stated otherwise. The parent folder name contains a space: quote paths in your own shell.

---

## 1. Layers and precedence

PayPlay is ONE Spring Boot process (port 20501, no database, no Docker, no second process, no gRPC, no TLS). Configuration reaches the JVM through these layers. Higher rows win.

| Rank | Layer | Who writes it | Notes |
|---|---|---|---|
| 1 | Command-line arguments of the JVM (`--key=value`) | `scripts/start.sh` (section 5.2) | non-secret settings only: engine, routing, provider list, lab flag, and (when you pass the flag) the provider timeout and the reconcile minimum age |
| 2 | Operating-system environment of the JVM | `scripts/start.sh` (a subshell that unsets everything except `PATH HOME LANG TMPDIR`, exports the two secrets, then `exec java`) | `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` always; relaxed binding (section 4) |
| 3 | `application.properties` inside the jar | the repository | the defaults; a change needs a rebuild (section 16) |
| 4 | Script defaults | `start.sh` (`HEAP=512m`), `env.example`, `.env` | decide only what the scripts pass |

Spring Boot's own order (command line, then OS environment, then the packaged `application.properties`) is what ranks 1 to 3 rely on: verify on the Mac (check C-12). The tests rely on the same order from the other side: `StandaloneApp` passes every
override as a `--key=value` argument so that it beats the file (`SpringApplicationBuilder.properties(...)` would only set the lowest-precedence defaults).

What `start.sh` does to the ambient environment, in this order:

1. It reads the one tunable `PAYPLAY_HEAP` (from the exported environment, else from `.env`, section 13) BEFORE the scrub.
2. It UNSETS every exported variable of THIS script whose name starts with `PAYPLAY_` (except `PAYPLAY_HEAP`), `SPRING_`, `SERVER_` or `MANAGEMENT_`, plus `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS`, and remembers only the NAMES for the
   "ignored inherited variables" log line. (The generation brief lists a shorter set; the script also scrubs `MANAGEMENT_*` and `_JAVA_OPTIONS`. The script is what is documented here.)
3. It calls `export -n` on the script's own variable names (`WEBHOOK_SECRET ADMIN_TOKEN JAR_REL JVM_OPTS APP_ARGS PROJECT_DIR APP_LOG`) so that an ambient variable that happens to have one of these names cannot be unset inside the subshell and then kill it under
   `set -u` (a defect of the Week 04 start script, avoided here on purpose; the design contract names it).
4. Inside the subshell that starts the JVM, `_scrub_environment` unsets EVERY other exported variable except `PATH`, `HOME`, `LANG` and `TMPDIR` (the effect of `env -i`, without putting a secret on a command line). So the JVM never inherits `JAVA_HOME`, a proxy variable,
   an ambient `SPRING_*` or `PAYPLAY_*`: `java` is found through `PATH`.
5. Only then does it export `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` and `exec nohup java ...`.
6. `test.sh` does a smaller scrub (`PAYPLAY_`, `SPRING_`, `SERVER_`, `MANAGEMENT_`) before Maven; it does NOT scrub `JAVA_TOOL_OPTIONS` (Maven and corporate proxies may need it).

Consequence: a variable you export yourself (for example `SERVER_PORT=9999` or `PAYPLAY_LAB_ENABLED=true`) is IGNORED by `start.sh`. Use the flag (`--lab`). A hand-started `java -jar` is not scrubbed: run
`env | grep -E '^(PAYPLAY_|SERVER_|SPRING_|MANAGEMENT_)'` first (it should print nothing), and give the two secrets yourself in the same shell for that JVM only (section 15).

---

## 2. application.properties key by key

The file has 16 keys in 41 lines. It contains no secret: the webhook secret and the admin token are `${...}` placeholders that read the environment and default to empty.

### 2.1 HTTP server and web layer

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `server.address` | `127.0.0.1` | bind to loopback: nothing outside this machine can connect. Changing it exposes the unauthenticated lab endpoints (known defect 12); `StartupChecks` refuse every non-loopback value (127.x.x.x, `localhost`, `::1`, `[::1]`, `0:0:0:0:0:0:0:1`) and a missing value | `StartupChecksTest#aNonLoopbackServerAddressIsRefused`, `#thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff` |
| `server.port` | `20501` | the one port of the application (rule `20000 + week*100 + 1`). There is NO `--port` flag. Tests set `server.port=0` (random port) | `StartupChecks` (range 0..65535 when set) |
| `spring.main.banner-mode` | `off` | no start-up banner in `.run/logs/app.log` | none |
| `spring.mvc.problemdetails.enabled` | `false` | Boot's RFC 9457 problem details stay off: every error uses the contract body `{"status","error","message"}`. Boot 4 key name and effect UNVERIFIED (C-01) | `InputHardeningTest#noErrorBodyLeaksInternals` |
| `spring.web.resources.add-mappings` | `false` | no static resource handler: an unknown path, on any method, is a plain 404 `not_found` (in Week 04 the default handler made a POST to an unknown path 405) | `PaymentApiTest#anUnknownPathAndAWrongMethodUseTheContractBody` |

Not set (Boot, Tomcat and Jackson defaults apply): Tomcat thread and connection limits (`server.tomcat.threads.max` is the Boot default, 200), `server.max-http-request-header-size`, keep-alive settings, HTTP/2 (off), `spring.threads.virtual.enabled` (off: platform threads),
`spring.jackson.*` (the project builds its own strict mapper, section 11). Container-level rejections (an invalid request line, bad percent-encoding) use Boot's error body, not the contract body (known defect 15).

### 2.2 Actuator

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `management.endpoints.web.exposure.include` | `health` | only `GET /actuator/health`; `env`, `beans`, `heapdump`, `shutdown`, `metrics` answer 404 | `LabDisabledTest#theApiKeepsWorkingAndOnlyHealthIsExposed` |
| `management.endpoint.health.show-details` | `never` | `/actuator/health` shows only `{"status":"UP"}` (the readiness check of the scripts matches `"status" *: *"UP"`) | `LabDisabledTest` |

### 2.3 Gateway keys (prefix `payplay`)

| Key | Default | Range or values (enforced by `StartupChecks`) | Meaning and reason | Script flag |
|---|---|---|---|---|
| `payplay.engine` | `refactored` | `refactored` or `legacy`; `legacy` needs `payplay.lab.enabled=true` | which `PaymentFacade` bean exists: `PaymentService` (the pattern-based gateway) or `LegacyPaymentProcessor` (the coupled baseline, lab only, defective on purpose: ADR-015, known defect 6) | `--engine` (always passed) |
| `payplay.routing` | `BY_METHOD` | `BY_METHOD`, `FAILOVER` or `LOWEST_FEE` | the INITIAL routing mode of `SwitchableRouting`; in lab mode it can be switched at run time with `POST /lab/config?routing=...` and `POST /lab/reset` sets it back to `BY_METHOD` | `--routing` (always passed) |
| `payplay.providers.enabled` | `cardco,upinet,walletly` | a non-empty list of distinct names from `cardco`, `upinet`, `walletly`, `zenpay` (the names of the `ProviderBlueprint` components found by component scan) | which providers the `ProviderFactory` registers. `zenpay` is the "new provider" of S05-01: adding it needs a blueprint class (already present) and this list, nothing in the core | `--providers` (always passed) |
| `payplay.provider.timeout-ms` | `800` | 1..10000 | the budget of ONE provider call in `TimeoutGuardProvider`; a slower call is cancelled by interrupt and answered `UNKNOWN provider_timeout` (the payment becomes UNKNOWN, never FAILED). With the default 800 ms the simulated `late` and `timeout` instruments (1500 ms and 5000 ms) time out and `slow` (300 ms) does not | `--timeout-ms` (only when given) |
| `payplay.idempotency.wait-ms` | `3000` | 100..30000 | how long a duplicate request waits for the first request of the same key to publish its payment id; on timeout the duplicate gets 503 `request_in_progress`. It must be larger than the slowest first request (800 ms guard plus listeners) | none (edit the file, or pass `--payplay.idempotency.wait-ms=...` to a hand-started JVM) |
| `payplay.reconcile.min-age-ms` | `0` | 0..3600000 | the minimum age of a PENDING or UNKNOWN payment before `POST /api/v1/admin/reconcile` examines it. 0 examines everything at once (what the scenarios need); a production value would be the provider's documented processing window | `--min-age-ms` (only when given) |
| `payplay.webhook-secret` | `${PAYPLAY_WEBHOOK_SECRET:}` | at least 16 characters; blank is refused | the HMAC-SHA256 key of the simulated provider callbacks (`X-Provider-Signature`). Generated per start by `start.sh`, 48 hex characters. Never logged; masked as `***` by `PayPlayProperties.toString` | none (generated) |
| `payplay.admin-token` | `${PAYPLAY_ADMIN_TOKEN:}` | blank allowed (the endpoint then answers 503 `admin_disabled`); when set, at least 16 characters | the token of `POST /api/v1/admin/reconcile` (`X-Admin-Token`, constant-time compare after hashing both sides with SHA-256). Generated per start by `start.sh`, 48 hex characters. Masked as `***` | none (generated) |
| `payplay.lab.enabled` | `false` | boolean | `true` exposes `/lab/**` (loopback, no token) and allows `engine=legacy`; `false`: every method on `/lab/**` answers 404 `not_found` (`LabDisabledController`). The lab controller itself is `@ConditionalOnProperty` on this key | `--lab` (always passed as `true` or `false`) |

Notes on the table:

- `StartupChecks` reads `server.address` and `server.port` through the Spring `Environment`, not through `PayPlayProperties`.
- Two keys are set by the script even when you give no flag for them (`engine`, `routing`, `providers.enabled`, `lab.enabled`): the file default and the script default are the same on purpose, so a plain `start.sh --lab` and a plain `java -jar` agree except for the lab flag.
- The idempotency wait must stay above the provider timeout: with `--timeout-ms 10000` (the maximum) a duplicate of a slow first request would give up after 3000 ms with 503 `request_in_progress` while the first request is still being served.
  That is a real interaction of two keys, not checked by `StartupChecks` (ASSUMPTION: nobody sets both extremes).

---

## 3. The typed view PayPlayProperties

`config/PayPlayProperties` is a `@ConfigurationProperties("payplay")` record registered by `@ConfigurationPropertiesScan` on `PayPlayApplication` (check C-03: constructor binding of nested records; verify on the Mac). The defaults live ONLY in
`application.properties`; the record only describes the shape.

| Record component | Type | Property | Note |
|---|---|---|---|
| `engine` | `String` | `payplay.engine` | |
| `routing` | `String` | `payplay.routing` | parsed by `RoutingMode.parse` (exact upper-case names) |
| `providers` | `Providers(List<String> enabled)` | `payplay.providers.enabled` | a comma separated value binds to the list |
| `provider` | `Provider(long timeoutMs)` | `payplay.provider.timeout-ms` | |
| `idempotency` | `Idempotency(long waitMs)` | `payplay.idempotency.wait-ms` | |
| `reconcile` | `Reconcile(long minAgeMs)` | `payplay.reconcile.min-age-ms` | |
| `webhookSecret` | `String` | `payplay.webhook-secret` | `toString()` prints `webhookSecret=***` |
| `adminToken` | `String` | `payplay.admin-token` | `toString()` prints `adminToken=***` |
| `lab` | `Lab(boolean enabled)` | `payplay.lab.enabled` | |

Cross-field rules (engine needs lab mode, ranges, loopback, secret length, provider names) are NOT in the record: `StartupChecks` enforces them in `afterPropertiesSet` (section 10). The beans that consume the settings (`webhookSigner`, `providerFactory`, `switchableRouting`,
`paymentFacade`) are declared `@DependsOn("startupChecks")` in `ServiceBeans`, so a bad value is reported with a clear message before a lower-level exception can hide it. A missing nested block (for example a hand-edited file without `payplay.lab.enabled`) is
reported as "the payplay.* settings are incomplete".

---

## 4. Relaxed binding and environment variables (check C-12: verify on the Mac)

Spring's relaxed binding lets an environment variable bind to a property: upper-case, dots and dashes become underscores or are dropped. The forms below are the ones that WOULD work for a hand-started JVM; `start.sh` never uses them for the project
keys because it passes non-secret values as `--key=value` arguments and scrubs the ambient environment.

| Property | Environment form | Used by the scripts? | Comment |
|---|---|---|---|
| `payplay.engine` | `PAYPLAY_ENGINE` | no: `--payplay.engine=...` is passed | scrubbed if you export it |
| `payplay.routing` | `PAYPLAY_ROUTING` | no: argument | |
| `payplay.providers.enabled` | `PAYPLAY_PROVIDERS_ENABLED` | no: argument | a comma list |
| `payplay.provider.timeout-ms` | `PAYPLAY_PROVIDER_TIMEOUTMS` | no: argument, only with `--timeout-ms` | the dash is DROPPED in the environment form |
| `payplay.idempotency.wait-ms` | `PAYPLAY_IDEMPOTENCY_WAITMS` | no | no script flag |
| `payplay.reconcile.min-age-ms` | `PAYPLAY_RECONCILE_MINAGEMS` | no: argument, only with `--min-age-ms` | dash dropped |
| `payplay.lab.enabled` | `PAYPLAY_LAB_ENABLED` | no: argument | |
| `payplay.webhook-secret` | the placeholder `${PAYPLAY_WEBHOOK_SECRET:}` in the file | YES: `PAYPLAY_WEBHOOK_SECRET` is exported | the variable name is spelled out in the file, so it does not depend on relaxed binding of the dash. A variable `PAYPLAY_WEBHOOKSECRET` would also bind and would OVERRIDE the placeholder (another reason the scripts scrub `PAYPLAY_*`) |
| `payplay.admin-token` | the placeholder `${PAYPLAY_ADMIN_TOKEN:}` | YES: `PAYPLAY_ADMIN_TOKEN` is exported | same reasoning (`PAYPLAY_ADMINTOKEN` would bind too) |
| `server.address`, `server.port` | `SERVER_ADDRESS`, `SERVER_PORT` | no | scrubbed; the file values are the only ones used by `start.sh` |

Keys with NO script flag (change them by editing `application.properties` and rebuilding, or by passing a `--key=value` argument to a hand-started JVM): `payplay.idempotency.wait-ms`, `server.address`, `server.port`, `management.*`, `spring.*`.
Exporting `SERVER_*` or `PAYPLAY_*` variables for them is pointless because `start.sh` scrubs them.

### 4.1 Environment variables read by the scripts (host side)

| Variable | Default | Read by | Meaning |
|---|---|---|---|
| `PAYPLAY_HEAP` | `512m` (script default) | `start.sh` (also from `.env`) | the `-Xmx` of the JVM; must match `^[0-9]{1,5}[mMgG]$`; the flag `--heap` wins |

No other variable is read from the environment or from `.env`. The scripts never read `PAYPLAY_WEBHOOK_SECRET` or `PAYPLAY_ADMIN_TOKEN` from the caller (they generate fresh ones), and they never read or change `JAVA_HOME` (the `java` and `mvn` on `PATH` are used;
`require_java21` checks the major version of `java -version`, tolerating an ambient "Picked up JAVA_TOOL_OPTIONS" line).

### 4.2 Exported BY `start.sh` to the application JVM

| Variable | Value | When | Never |
|---|---|---|---|
| `PAYPLAY_WEBHOOK_SECRET` | 48 hex characters from `od -An -N24 -tx1 /dev/urandom` (a NEW one at every start), also written to `.run/webhook-secret` (mode 600) | always | on a command line, in a log, in this document |
| `PAYPLAY_ADMIN_TOKEN` | 48 hex characters, a new one at every start, also written to `.run/admin-token` (mode 600) | always | the same |
| inherited | `PATH`, `HOME`, `LANG`, `TMPDIR` | always | everything else is unset |

### 4.3 What `test.sh` and the tests do with configuration

`test.sh` exports nothing; it only REMOVES ambient `PAYPLAY_*`, `SPRING_*`, `SERVER_*` and `MANAGEMENT_*` so a leftover value cannot change what the tests expect. The Spring tests start their OWN servers (`RANDOM_PORT`, `server.address=127.0.0.1`,
`payplay.lab.enabled=true`, the three default providers) and publish a webhook secret and an admin token that are random per JVM (`"ws-"` and `"at-"` plus two `UUID`s, generated in a static initializer, never a literal, never written to a file) through
`@DynamicPropertySource`. A test that needs another configuration declares its own `@SpringBootTest` and is marked `@DirtiesContext(AFTER_CLASS)`; the refusal tests start extra contexts through `StandaloneApp` (command-line overrides, no web server).
Surefire runs one forked JVM and the test classes one after another (check C-18), because the classes share one in-memory gateway.

---

## 5. start.sh flags and the Spring arguments they pass

### 5.1 Flags

`bash scripts/start.sh [--engine refactored|legacy] [--routing BY_METHOD|FAILOVER|LOWEST_FEE] [--providers a,b,c] [--lab] [--timeout-ms N] [--min-age-ms N] [--heap 512m]`

| Flag | Default | Range or values | Effect | Refusal (the script dies with exit 1 before anything is built or stopped) |
|---|---|---|---|---|
| `--engine X` | `refactored` | `refactored`, `legacy` | `--payplay.engine=X` | any other value; `legacy` without `--lab` ("the coupled lab baseline ... refused without --lab") |
| `--routing X` | `BY_METHOD` | `BY_METHOD`, `FAILOVER`, `LOWEST_FEE` | `--payplay.routing=X` (the start mode; lab mode can switch later) | any other value |
| `--providers LIST` | `cardco,upinet,walletly` | comma list of `cardco`, `upinet`, `walletly`, `zenpay` | `--payplay.providers.enabled=LIST` | an unknown name, an empty entry (`a,,b`, a trailing comma), a duplicate |
| `--lab` | off | flag | `--payplay.lab.enabled=true` (otherwise `=false`, ALWAYS passed) | n/a |
| `--timeout-ms N` | the application default 800 | 1..10000 | `--payplay.provider.timeout-ms=N` | outside the range or not an integer |
| `--min-age-ms N` | the application default 0 | 0..3600000 | `--payplay.reconcile.min-age-ms=N` | outside the range or not an integer |
| `--heap SIZE` | `PAYPLAY_HEAP` from the environment or `.env`, else `512m` | `^[0-9]{1,5}[mMgG]$` | `-Xmx` | any other value |
| `--port` | not offered | | the port is fixed (20501) | always, with an explanation |
| `-h`, `--help` | | | prints the header comment and exits 0 | |

A flag that needs a value and is followed by another option (`--engine --lab`) or nothing is refused ("needs a value"). An unknown option prints the usage and exits 1.

Order of work, read from the script: parse and validate every option (including the provider list) before any side effect; require Java 21 and `curl`, `od`, `tr`; `ensure_built` (builds only when `target/payplay.jar` or the lab `Cli.class` is missing, or a file under `src/main` or
`pom.xml` is newer); scrub the ambient environment of the script; `mkdir -p .run/logs` (mode 700); `stop.sh` (a running instance is stopped, idempotent); refuse when port 20501 is held by a process that is not ours (a bash `/dev/tcp` probe; `lsof` prints a hint when it exists, nothing is ever killed);
print the effective settings; generate NEW secrets into `.run/webhook-secret` and `.run/admin-token`; truncate `.run/logs/app.log`; start the JVM in the background; record `.run/app.pid`, `port`, `lab`, `engine`, `routing`, `providers`; wait at most 60 seconds for `GET /actuator/health` to answer UP.
On success one line is printed on standard output:

```text
started engine=<e> routing=<r> providers=<list> lab=<true|false> url=http://127.0.0.1:20501
```

On failure the last 30 log lines are printed, what the call started is stopped and the exit status is 1.

### 5.2 The exact JVM command (secrets excluded)

```text
java -Xmx<HEAP> -jar target/payplay.jar \
     --payplay.engine=<refactored|legacy> --payplay.routing=<MODE> --payplay.providers.enabled=<a,b,c> --payplay.lab.enabled=<true|false> \
     [--payplay.provider.timeout-ms=N] [--payplay.reconcile.min-age-ms=N]
```

The JVM is started with `nohup`, standard input from `/dev/null`, output appended to `.run/logs/app.log`; the working directory is the project root. Environment of the JVM: `PATH`, `HOME`, `LANG`, `TMPDIR`, `PAYPLAY_WEBHOOK_SECRET`, `PAYPLAY_ADMIN_TOKEN`, nothing else (verify with
`ps eww -p <pid>` as the same user: check C-11).

---

## 6. The other scripts

All are invoked as `bash scripts/<name>.sh`. All except `lib.sh` (sourced, never executed) print their header comment with `--help`. Every script sources `lib.sh`, which sets `umask 077`, fixes the port (20501) and the paths, reads `.env` and provides the helpers.

| Script | Arguments | Effect and exit status |
|---|---|---|
| `build.sh` | none | `mvn -q -Dmaven.test.skip=true package` in the project root (tests are neither compiled nor run), then touches and checks the two artefacts (`target/payplay.jar`, `target/classes/com/senior/payplay/lab/Cli.class`); 0 built, 1 build failed or an artefact is missing |
| `stop.sh` | none | SIGTERM, a bounded wait of 10 s, then SIGKILL of that pid tree, only for the pid in `.run/app.pid` after checking that its command line contains `payplay.jar`; removes `app.pid`, `port`, `lab`, `engine`, `routing`, `providers` (NEVER the secret files or the logs); always 0 |
| `health.sh` | none | prints `engine=`, `routing=`, `providers=`, `lab=`, `app=UP\|DOWN`, then `HEALTHY`; 0 healthy, 1 started but not UP, 2 not running at all |
| `seed.sh` | none | `POST /lab/reset` (needs lab mode) and prints the JSON; 0 reset done, 1 the call failed, 2 nothing running or lab mode off |
| `test.sh` | `--class NAME` | `mvn -q test` (or `-Dtest=NAME -Dsurefire.failIfNoSpecifiedTests=false`; NAME is letters, digits, `_ . * # ,`), output saved under `.run/results/test-<timestamp>.txt`, then `tests_run=N failures=N errors=N skipped=N` and `maven_exit_status=N`; the exit status is Maven's, 1 for a usage error |
| `run-scenario.sh` | `list` (default), `S05-NN`, `all` | lists, runs one (uses the application that already runs) or runs all twelve in order, preparing each with `start.sh --lab`; `all` prints a PASS / FAIL / SKIPPED table and `passed=N failed=M skipped=K total=12`; keeps `.run/results/last-<id>.txt`; one scenario: its status (0 pass or skipped, 1 fail, 2 precondition missing); `all`: 1 when any failed. In `all` an exit 2 counts as FAIL (known defect 22) |
| `tool.sh` | the `Cli` arguments | builds when needed, then `java -cp target/classes com.senior.payplay.lab.Cli ARGS` from the project root; the tool's exit status (0, 2, 3), 1 when the build fails |
| `reset.sh` | `--yes` (required) | stops the application and deletes only `.run/` after real-path checks (not a link, `pwd -P` equal to `<project>/.run`, `pom.xml` and `src/main/java/com/senior/payplay` present); 0 done or nothing to delete, 1 refused or failed |

Scenarios use the helpers of `lib.sh` (`pay`, `pay_wait`, `refund_pay`, `admin_reconcile`, `webhook_post`, `lab_reset`, `lab_stat`, `vendor_stat`, `vendor_mode`, `set_routing`, `restart_runtime`, `restore_default_runtime`, `idem_key`). None of them prints or accepts a secret:
the admin token reaches curl only through `-K -` on standard input (`admin_token_config`), the webhook secret is read by the `Cli` from `.run/webhook-secret` (`--secret-file`), and `idem_key` builds keys from a per-shell tag.

---

## 7. Lab tool options (all through `Cli`)

`java -cp target/classes com.senior.payplay.lab.Cli <command> [options]` (JDK classes only: no Jackson, no Spring; `scripts/tool.sh` wraps it). Every `--base` must be `127.0.0.1` or `localhost` (exit 2 otherwise). Output is `key=value` lines and, when the command ran, a final
`result=done`; exit status 0 when the command ran (even when the gateway answered an error: the scenario judges), 2 for a usage error, 3 when a request could not be made. `--help` prints the usage and exits 0 without `result=done`.

| Command | Options (range; default) | Output keys |
|---|---|---|
| `duplicates` | `--base URL --count N (1..200, required) --mode same-key\|different-keys (required) [--order O1] [--method CARD\|UPI\|WALLET; CARD] [--instrument TEXT; the method's ok instrument] [--concurrency C (1..64); min(count, 64)] [--amount MINOR; the order total]` | `requests`, `created_201`, `accepted_202`, `replay_200`, `conflict_409`, `unprocessable_422`, `other`, `distinct_payment_ids`, `elapsed_ms` |
| `webhook` | `--base URL --merchant-ref ID --event payment.succeeded\|payment.declined\|payment.failed --event-id ID (--secret-file FILE \| --bad-signature, exactly one) [--provider upinet]` | `http_status`, `result` (the webhook's own result, printed BEFORE the final `result=done`: read the FIRST `result=` line), `reason`, `body` (whitespace runs replaced by `_`, cut at 2000 characters), then `result=done` |
| `timeline` | `--base URL --payment-id ID [--timeout-ms 1..600000; 5000] [--interval-ms 1..60000; 50]` | `first_status`, `final_status`, `polls`, `elapsed_ms` (polls `GET /api/v1/payments/{id}` until the status is not CREATED or PENDING or the time is up) |
| `changecost` | `--root DIR` (the week folder; reads `src/main/java/com/senior/payplay`) | `core_files`, `core_lines`, `core_branches`, `core_provider_mentions`, `core_vendor_imports`, `legacy_files`, `legacy_lines`, `legacy_branches`, `legacy_provider_mentions`, `legacy_vendor_imports`, `provider_files`, `provider_lines` |

`--secret-file` names a file whose FIRST LINE (trimmed, at most 4096 bytes) is the HMAC key; the secret is never printed, never part of a message and never an argument. `--bad-signature` sends 64 zero characters, which the gateway must answer 401.
In the code the `duplicates` default concurrency is `min(count, 64)` (the brief says "default N"; the same for count up to 64). The `--amount` option of `duplicates` is not in the brief. HTTP timeouts inside the tool: 15 s per request (`duplicates`, `webhook`), 10 s per poll (`timeline`).

---

## 8. Maven and pom

`pom.xml` (single module, packaging `jar`, parent `spring-boot-starter-parent:4.0.0`, UNVERIFIED: check C-01; if 4.0.0 does not resolve, known defect 26 says to pin 4.0.3):

| Item | Value | Meaning |
|---|---|---|
| `groupId` / `artifactId` / `version` | `com.senior` / `payplay` / `1.0.0` | |
| `java.version` | `21` | compiler release |
| `project.build.sourceEncoding` | `UTF-8` | |
| dependencies | `spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test` (test) | Boot 4 starter names UNVERIFIED (C-01). No database, no Mockito, no AssertJ, no ArchUnit, no gRPC, no extra library; the lab `Cli` uses JDK classes only |
| `finalName` | `payplay` | the product is `target/payplay.jar` |
| `spring-boot-maven-plugin` | `mainClass com.senior.payplay.PayPlayApplication`, execution id `repackage` (same id as the parent's, so it merges instead of adding a second `default`) | explicit because `com.senior.payplay.lab.Cli` also has a `main` method |
| `maven-surefire-plugin` | `forkCount 1`, `reuseForks true` | one forked JVM, test classes one after another (the Spring tests share one in-memory gateway and reset it before each test; check C-18) |

Build products used by the scripts: `target/payplay.jar` (`java -jar`) and `target/classes` (`java -cp target/classes com.senior.payplay.lab.Cli`, no other class path entry). `build.sh` runs `mvn -q -Dmaven.test.skip=true package` ONCE; every script that needs an
artefact calls `ensure_built` before any timed window, so Maven never runs inside a measurement. `ensure_built` compares `src/main` and `pom.xml` times with the artefacts and deliberately ignores `src/test`.

---

## 9. Ports

| Port | Bound by | Protocol | When |
|---|---|---|---|
| 20501 | the PayPlay JVM (Tomcat, Spring MVC) | cleartext HTTP/1.1 on `127.0.0.1` | always; `/api/v1/**`, `/webhooks/{provider}`, `/actuator/health`, and `/lab/**` in lab mode |

There is exactly ONE port and ONE process. The simulated providers are in-process objects: there is no provider endpoint (the repository port table in [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) lists a PLANNED, UNVERIFIED port 20502 for a "simulated
provider endpoint" in Week 05; the code does not use it and this document is authoritative). The tests use port 0 (random), so they never collide with 20501. `start.sh` refuses to start when 20501 answers a TCP connect and no live `.run/app.pid` explains it.

---

## 10. Startup refusals (StartupChecks and the scripts)

`StartupChecks` is a `@Component implements InitializingBean`; the first violated rule throws `IllegalStateException` with a message that names the property and NEVER contains a secret or the offending value (the tests assert this for the secrets).

| Where | Condition | Message (property named) | Test |
|---|---|---|---|
| `StartupChecks` | a `payplay.*` block is missing | "the payplay.* settings are incomplete (see application.properties)" | none |
| `StartupChecks` | webhook secret blank | "payplay.webhook-secret must be set (environment PAYPLAY_WEBHOOK_SECRET)" | `aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt` |
| `StartupChecks` | webhook secret shorter than 16 characters | "payplay.webhook-secret must be at least 16 characters" | same |
| `StartupChecks` | admin token set but shorter than 16 | "payplay.admin-token must be at least 16 characters when it is set" (a blank token is allowed) | `aShortAdminTokenIsRefusedButABlankOneIsAllowed` |
| `StartupChecks` | engine neither `refactored` nor `legacy` | "payplay.engine must be refactored or legacy" | `theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused` |
| `StartupChecks` | `engine=legacy` and not `lab.enabled` | "payplay.engine=legacy is a lab-only option and requires payplay.lab.enabled=true" | same |
| `StartupChecks` | routing not one of the three modes | "payplay.routing must be BY_METHOD, FAILOVER or LOWEST_FEE" | `anUnknownRoutingValueIsRefused` |
| `StartupChecks` | provider list empty, an empty name, an unavailable name, a repeated name | "payplay.providers.enabled must list at least one provider" / "... must not contain an empty name" / "... contains a provider that is not available; available: [cardco, upinet, walletly, zenpay]" / "... must not list a provider twice" | `unknownEmptyOrRepeatedProvidersAreRefused` |
| `StartupChecks` | `provider.timeout-ms` outside 1..10000; `idempotency.wait-ms` outside 100..30000; `reconcile.min-age-ms` outside 0..3600000 | "payplay.provider.timeout-ms must be in 1..10000" and the two siblings | `valuesOutOfRangeAreRefused` |
| `StartupChecks` | `server.address` not loopback or absent | "server.address must be a loopback address (127.0.0.1): PayPlay is a local lab" | `aNonLoopbackServerAddressIsRefused` |
| `StartupChecks` | `server.port` outside 0..65535 | "server.port must be in 0..65535" | none |
| `start.sh` | `--engine legacy` without `--lab`; an unknown engine, routing or provider; a duplicate or empty provider; a bad heap; `--timeout-ms` or `--min-age-ms` out of range; `--port` | the script's own message, exit 1 | none: no shell test framework (`bash -n` in [02-SETUP.md](02-SETUP.md)) |
| `start.sh` | port 20501 in use by a process that is not ours | names the port, prints an `lsof` hint when `lsof` exists, exit 1 | none |

Secure defaults that need no refusal because the default IS the safe state: loopback binding; lab OFF (404 for the whole `/lab/**` family on every method); admin token blank means 503 `admin_disabled` (never an open endpoint) when started by hand without a token;
actuator `health` only with no details; error bodies without class names, stack traces, paths or the instrument; secrets masked in `PayPlayProperties.toString` and absent from `/lab/config` (it prints only the effective non-secret values).

---

## 11. Fixed values that are NOT keys

| Value | Where | Meaning |
|---|---|---|
| `MAX_BODY_BYTES` 4096 | `api/Limits` | request body cap for `POST` under `/api/v1/` and `/webhooks/`: 411 `length_required` without `Content-Length` (a body-less `POST /api/v1/admin/reconcile` without `Transfer-Encoding` is tolerated), 413 `payload_too_large` above, 400 `invalid_request` for a non-numeric or negative header. Decided from the header alone, BEFORE any token or JSON check |
| `MAX_WAIT_MS` 5000 | `api/Limits` | largest `waitMs` of `POST /api/v1/payments`; the value must match `^[0-9]{1,5}$` and be at most 5000, else 400 `invalid_wait` |
| `MAX_DELAY_MS` 5000, default SLOW delay 500 | `api/Limits`, `config/LabVendors` | `delayMs` of `POST /lab/vendors/{name}/mode`: only with `mode=SLOW`, regex `^[0-9]{1,5}$`, at most 5000; SLOW without `delayMs` uses 500 ms |
| idempotency key `^[A-Za-z0-9._-]{8,64}$` | `api/Limits`, `core/RequestValidation` | header `Idempotency-Key`; the same grammar for the webhook `eventId` |
| payment id `^PAY-[0-9]{6}$`, order id `^O[0-9]{1,6}$` | `api/Limits` | refund ids are `RFD-000001`..., receipts `RCT-000001`... |
| amounts 1..10000000 minor units, currency INR only | `core/RequestValidation`, `domain/OrderCatalog` | O1 99900, O2 250000, O3 4950; the amount must equal the order total (422 `amount_mismatch`) |
| refund reason 1..100 characters | `core/RequestValidation` | 400 `invalid_request` otherwise |
| `X-Request-Id` `[A-Za-z0-9_-]{1,64}` | `api/RequestIdFilter` | echoed, else replaced by a UUID |
| filter order | `@Order(HIGHEST_PRECEDENCE + 10)` request id, stats filter, `+ 30` body limit | the body limit answers before any controller |
| JSON mapper | `ServiceBeans#payPlayJsonMapper` | `FAIL_ON_UNKNOWN_PROPERTIES`, `FAIL_ON_TRAILING_TOKENS`, `STRICT_DUPLICATE_DETECTION` on; alphabetical property sorting off (record order); Boot's mapper backs off (check C-02) |
| webhook body | `core/StrictJson` | exactly three string properties `eventId`, `merchantRef`, `event`; `event` one of `payment.succeeded`, `payment.declined`, `payment.failed` |
| admin token compare | `api/AdminController` | SHA-256 of both sides, `MessageDigest.isEqual` |
| webhook signature | `core/WebhookSigner` | HmacSHA256, lower-case hex, constant-time compare; the in-process emitter signs with the same secret |
| guard executor | `ProviderFactory` | virtual-thread-per-task executor, no bulkhead (known defect 8); closed at shutdown |
| vendor timings | `provider/vendor/VendorSupport` | card or wallet `slow` 300 ms, `late` records then answers after 1500 ms, `timeout` sleeps 5000 ms and records nothing; UPI `ok`/`fail` confirm after 200 ms, `slow` after 1500 ms, `never` records but never emits |
| fees | `provider/fee` | `PercentFee(200)` cardco, `PercentFee(100)` walletly, `FlatFee(0)` upinet, `FlatFee(1000)` zenpay; integer arithmetic, rounded down; formatted with `Locale.ROOT` |
| event bus | `observer/PaymentEventBus` | synchronous, subscription order audit, receipt, counter, faulty; a listener exception is caught and counted, a slow listener slows the payment (known defect 11) |
| legacy UPI poll | `legacy/LegacyPaymentProcessor` | polls the vendor every 50 ms for at most 2500 ms on the request thread (the lesson, not a setting) |
| lab tool limits | `lab/*` | section 7 |
| stats | `config/ServiceStats` | counts `/api/v1/**` and `/webhooks/**` only; the request total is published last |

---

## 12. Effective values and log lines

### 12.1 `start.sh` (standard error, prefix `[payplay]`)

```text
[payplay] effective engine          = refactored
[payplay] effective routing         = BY_METHOD
[payplay] effective providers       = cardco,upinet,walletly
[payplay] effective lab endpoints   = true
[payplay] effective provider timeout = application default (800 ms)
[payplay] effective reconcile min age = application default (0 ms)
[payplay] effective heap            = 512m  (source: script default)
[payplay] effective port            = 20501 (127.0.0.1 only, cleartext HTTP)
[payplay] secrets                   = new webhook secret and admin token in .run/ (mode 600, never printed)
[payplay] ignored inherited variables: none
```

These lines are the PREDICTED text of `bash scripts/start.sh --lab` (verify on the Mac). With a flag the source changes (`flag --heap`, `.env (PAYPLAY_HEAP)`, `environment (PAYPLAY_HEAP)`, `... ms (flag --timeout-ms)`). When ambient variables were removed their NAMES (never the values)
follow "ignored inherited variables". The last lines are the pid line, which names `.run/logs/app.log` and the secret FILES (never the secrets), and the single `started ...` line on standard output.

### 12.2 The application

The application prints no "effective settings" line at start (there is no banner either). Use `GET /lab/config` (lab mode) to read the effective values:

```json
{"engine":"refactored","routing":"BY_METHOD","providersEnabled":["cardco","upinet","walletly"],"providersAvailable":["cardco","upinet","walletly","zenpay"],"providerTimeoutMs":800,"idempotencyWaitMs":3000,"minReconcileAgeMs":0,"faultyListener":false}
```

(PREDICTED for the default start; the order of `providersAvailable` is the factory's ascending name order.) No secret is in that document. Lines the application can write to `.run/logs/app.log`:

| Source | Line | When |
|---|---|---|
| `ApiExceptionHandler` (ERROR) | `unexpected error, request <requestId>` plus a stack trace | an unexpected exception; the client sees 500 `internal_error` with no detail |
| `ApiExceptionHandler` (ERROR) | `framework error <status>, request <requestId>` plus a stack trace | a framework 5xx |
| `InProcessWebhookEmitter` (WARN) | `in-process webhook of <provider> failed: <ExceptionSimpleName>` | the simulated callback could not be delivered |
| `InProcessWebhookEmitter` (DEBUG) | `in-process webhook of <provider> was not applied: <status> <code>` | invisible at the default level; under the legacy engine every UPI confirmation ends here (known defect 23: 404 `not_found`, counted in `webhooks.rejected`) |
| a startup refusal | the `IllegalStateException` message of section 10 | the JVM exits; `start.sh` prints the last 30 log lines |

The application never logs the webhook secret, the admin token, an instrument or a request body.

---

## 13. The .env file

`env.example` is the template (the generation tool refuses names starting with `.env`; on the Mac: `cp env.example .env`). `scripts/lib.sh` reads the ONE key `PAYPLAY_HEAP` from `.env` line by line and NEVER sources the file (it cannot execute code). A value may contain only
letters, digits, dot, underscore and dash; anything else is ignored with a log line. An exported variable always wins over the file, and a command-line flag wins over both. `.env` is git-ignored (`.gitignore` also lists `.run/`, `target/`, `*.hprof`, `*.jfr`, `*.log`).
It contains NO secret: the scripts ignore `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` if you put them there.

| Key | `env.example` value | Equals the default? |
|---|---|---|
| `PAYPLAY_HEAP` | `512m` | yes (script default) |

---

## 14. The .run folder (git-ignored, created with mode 700)

| Path | Written by | Content |
|---|---|---|
| `.run/app.pid` | `start.sh` | the pid of the subshell that becomes the JVM a moment later; checked against the command line (`payplay.jar`) before any signal |
| `.run/port`, `.run/lab`, `.run/engine`, `.run/routing`, `.run/providers` | `start.sh` (`routing` is also rewritten by `lab_reset` and `set_routing`) | `20501`, `true\|false`, `refactored\|legacy`, the routing mode, the provider list; removed by `stop.sh`; read by `lib.sh refresh_urls` |
| `.run/webhook-secret`, `.run/admin-token` | `start.sh` | 48 hex characters each, mode 600, regenerated at every start, never printed; left in place by `stop.sh` until `reset.sh --yes` |
| `.run/logs/app.log` | `start.sh` | standard output and error of the JVM (truncated at every start); no secret |
| `.run/results/` | scenarios, `run-scenario.sh`, `test.sh` | `test-<timestamp>.txt`, `<scenario>-<timestamp>.txt`, `last-<id>.txt`; no secret |

---

## 15. Secret handling

| Secret | Created | Stored | Reaches the JVM | Reaches a client | Exposure left (accepted for a local lab) |
|---|---|---|---|---|---|
| webhook secret | `start.sh`, 24 random bytes as 48 hex, every start | `.run/webhook-secret`, mode 600 | environment variable `PAYPLAY_WEBHOOK_SECRET`, set inside the subshell right before `exec java` | the lab `Cli` reads the FILE (`--secret-file`) and computes the HMAC itself; the in-process UPI emitter signs with the JVM's own copy | visible to the same OS user through `ps eww` and the file (known defect 14, check C-11); ONE shared secret for all providers, no timestamp, no rotation (defect 3) |
| admin token | `start.sh`, 48 hex, every start | `.run/admin-token`, mode 600 | `PAYPLAY_ADMIN_TOKEN` | curl through `-K -` on standard input (`admin_token_config`) | the same; one shared token, no rotation, no rate limit (defect 10) |

Rules: never write a real secret into a file of the repository, a document, a scenario, a test, a log or a command line; the placeholders in the properties file are empty by default; `PayPlayProperties` masks both fields in `toString`; the tests generate random secrets per JVM and never a literal.
If a secret is ever exposed, regenerate it: both change at every `bash scripts/start.sh`. Heap dumps and Java Flight Recorder files, if you take them, may contain the process environment and therefore both secrets: treat them like the `.run/` files.
For a hand-started JVM (not recommended; no scrub) give the secrets only through the environment of that one command, never as arguments, for example by reading them from the files inside a subshell:

```bash
# working directory: week-05 (hand start; every ambient SPRING_*, SERVER_*, PAYPLAY_* variable must be unset first)
( PAYPLAY_WEBHOOK_SECRET="$(cat .run/webhook-secret)" PAYPLAY_ADMIN_TOKEN="$(cat .run/admin-token)" exec java -jar target/payplay.jar --payplay.lab.enabled=true )
```

The two variables stay in that subshell's process environment (visible to `ps eww` for the same user, as with `start.sh`) and in no argument list. The files exist only after a `start.sh` run; without them, create your own values of at least 16 characters.

---

## 16. Restart matrix

| What you change | Needs | How |
|---|---|---|
| `--engine`, `--routing` (the start mode), `--providers`, `--lab`, `--timeout-ms`, `--min-age-ms`, `--heap` | a restart | `bash scripts/start.sh <flags>` (it stops the old instance first; state in memory is lost and the secrets change) |
| the routing mode while running (lab mode only) | nothing | `POST /lab/config?routing=FAILOVER` (a restart or `POST /lab/reset` goes back to the start mode / `BY_METHOD`) |
| a vendor's mode (UP, DOWN, SLOW) | nothing (lab mode only) | `POST /lab/vendors/{name}/mode?mode=DOWN`; `POST /lab/vendors/reset` or `POST /lab/reset` set every vendor UP |
| the faulty listener | nothing (lab mode only) | `POST /lab/listeners/faulty?enabled=true\|false`; `POST /lab/reset` switches it off |
| payments, keys, event ids, ledgers back to the fixture | nothing (lab mode) or a restart | `bash scripts/seed.sh` |
| a value in `application.properties` with no flag (`payplay.idempotency.wait-ms`, `server.*`, `management.*`) | a rebuild and a restart | edit the file, `bash scripts/build.sh` (or let `ensure_built` notice the newer source), then `bash scripts/start.sh ...` |
| a Java source or `pom.xml` | a rebuild and a restart | same |
| the webhook secret and the admin token | a restart | regenerated at every start |

---

## 17. Profiles and BLANK measurement tables

### 17.1 What each start command configures (configuration, not measurements)

| Command | Engine | Routing | Providers | Lab | Timeout | Notes |
|---|---|---|---|---|---|---|
| `bash scripts/start.sh` | refactored | BY_METHOD | cardco, upinet, walletly | off | 800 ms | the safe default; `/lab/**` is 404, `seed.sh` exits 2 |
| `bash scripts/start.sh --lab` | refactored | BY_METHOD | cardco, upinet, walletly | on | 800 ms | the default state of every scenario (`restore_default_runtime`) |
| `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay` | refactored | BY_METHOD | four | on | 800 ms | S05-01 second part; zenpay for FAILOVER and LOWEST_FEE |
| `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing FAILOVER` | refactored | FAILOVER | four | on | 800 ms | S05-04 part B shape (the scenario can also switch at run time) |
| `bash scripts/start.sh --lab --timeout-ms 300` | refactored | BY_METHOD | three | on | 300 ms | S05-05 |
| `bash scripts/start.sh --engine legacy --lab` | legacy | (not used) | the fixed three | on | 800 ms | S05-06 second part; refused without `--lab` |
| `bash scripts/start.sh --lab --min-age-ms 60000` | refactored | BY_METHOD | three | on | 800 ms | reconciliation examines only payments older than a minute (drill in [08-RUNBOOK.md](08-RUNBOOK.md)) |

### 17.2 BLANK measurement tables (fill on the Mac; never fill from a prediction)

S05-05 timeout behaviour (timeout 300 ms; REPORT ONLY except the generous bound asserted by the scenario):

| Case | HTTP status | `status` | elapsed_ms | vendor `charges` | after reconcile |
|---|---|---|---|---|---|
| `tok_card_late_001` on O1 | | | | | |
| `tok_card_timeout_001` on O2 | | | | | |

S05-07 confirmation modes (REPORT ONLY):

| Case | HTTP status | elapsed_ms (wall clock around the call) | final status | `timeline` elapsed_ms |
|---|---|---|---|---|
| card `ok` | | | | |
| UPI `slow001@payplay`, no wait | | | | |
| UPI `slow001@payplay`, `waitMs=3000` | | | | |
| UPI `ok001@payplay`, `waitMs=3000` | | | | |

S05-03 duplicates (`duplicates --count 20`):

| Mode | created_201 | accepted_202 | replay_200 | conflict_409 | other | distinct_payment_ids | vendor charges | elapsed_ms |
|---|---|---|---|---|---|---|---|---|
| same-key | | | | | | | | |
| different-keys | | | | | | | | |

---

## 18. Mistakes table

| Mistake | Symptom | Fix |
|---|---|---|
| Exporting `SERVER_PORT`, `SPRING_*` or `PAYPLAY_*` before `start.sh` | no effect; the names are listed under "ignored inherited variables" | use the script flags; for a hand-started JVM pass `--key=value` |
| `--engine legacy` without `--lab` | the script refuses; a hand-started JVM stops at startup | add `--lab` (lab only) |
| Expecting `/lab/stats` without `--lab` | 404 `not_found` | restart with `--lab` |
| A hand-started `java -jar` without the two variables | the JVM refuses to start ("payplay.webhook-secret must be set") | start through `start.sh`, or use the subshell of section 15 |
| A hand-started JVM with only the webhook secret | starts, but `POST /api/v1/admin/reconcile` answers 503 `admin_disabled` | set `PAYPLAY_ADMIN_TOKEN` too (at least 16 characters) |
| A secret shorter than 16 characters | startup refusal naming the property | use 16 or more characters (the scripts make 48) |
| Reading `.run/admin-token` from before a restart | 401 `unauthorized` | the token changes at every `start.sh`; read the file again (the helpers read it at call time) |
| Running a scenario that needs another configuration on the wrong runtime | exit 2, nothing asserted | the message names the command; `bash scripts/start.sh --lab` or `run-scenario.sh all` |
| Editing `application.properties` and not rebuilding | the old value is still in the jar | `bash scripts/build.sh` (or rely on `ensure_built`) |
| Setting `--timeout-ms` near the idempotency wait | duplicates of a slow request give up with 503 `request_in_progress` | keep `payplay.idempotency.wait-ms` well above the provider timeout |
| Choosing `FAILOVER` or `LOWEST_FEE` without `zenpay` | the same provider as `BY_METHOD` (one capable card provider) | add `--providers cardco,upinet,walletly,zenpay` |
| Expecting `POST /lab/reset` to change the provider list or the engine | no change | those are start settings (restart) |
| Treating a PREDICTED value in this document as a measurement | false confidence | the measurement tables are blank until a run fills them |

---

## 19. Verify on the Mac

| Item | Check | What to look at |
|---|---|---|
| Boot 4.0.0 resolves; starter names `spring-boot-starter-webmvc`, `-actuator`, `-test` exist; `spring.mvc.problemdetails.enabled` is a known key | C-01 | `bash scripts/build.sh` output |
| Jackson 3 strict mapper: duplicate keys, trailing tokens, unknown properties; property order | C-02 | `StrictJsonTest`, `InputHardeningTest`, `PaymentApiTest` |
| `@ConfigurationProperties` record binding (nested records, relaxed names, `${PAYPLAY_...:}` placeholders) | C-03 | `StartupChecksTest#validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade` |
| Relaxed binding of `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` | C-12 | start with `start.sh --lab`, then `GET /lab/config` shows `minReconcileAgeMs` etc. and `POST /api/v1/admin/reconcile` with the token answers 200 (not 503) |
| `@ConditionalOnProperty` engine switching and the lazy webhook emitter (no bean cycle) | C-17 | `StartupChecksTest`, S05-06 |
| one forked JVM, classes one after another | C-18 | `bash scripts/test.sh` |
| bash 3.2 and the macOS tools (`curl`, `od`, `lsof`, `ps`) | C-09, C-10 | every script |
| the secrets are visible through `ps eww` | C-11 | `ps eww -p <pid>` as the same user |
| timing tolerances of the scenarios | C-13 | S05-05, S05-07 |
