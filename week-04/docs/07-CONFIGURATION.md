# 07 - Configuration (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Every default below was read from `backend/tracking-mvc/src/main/resources/application.properties`, `backend/tracking-reactive/src/main/resources/application.properties`, the
`pom.xml` files, `env.example` and the scripts in `scripts/`. Nothing was started, so every "effective value" line, every predicted output and every capacity number is PREDICTED, ILLUSTRATIVE or an ASSUMPTION; the profile
tables of section 15 are BLANK until measured. Anything that depends on macOS, the JDK output format, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour is marked
"verify on the Mac" and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).

Related: the code that reads each key is in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the procedures in [08-RUNBOOK.md](08-RUNBOOK.md), the timeout arithmetic in [05-NOTES.md](05-NOTES.md), the security reasoning in
[12-SECURITY.md](12-SECURITY.md), the capacity reasoning in [11-PERFORMANCE.md](11-PERFORMANCE.md) and the setup steps in [02-SETUP.md](02-SETUP.md). Foundation background:
[LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

Contents: 1 Layers and precedence, 2 application.properties key by key, 3 Relaxed binding, 4 Environment variables, 5 Script flags and the Spring arguments they pass, 6 Maven and pom properties, 7 Ports, 8 Secure-default startup refusals,
9 Fixed values that are not keys, 10 Effective-value log lines, 11 The .env file, 12 The .run folder, 13 Secret handling, 14 Restart matrix, 15 Profiles and BLANK measurement tables, 16 Mistakes table, 17 Verify on the Mac.

All commands below are run from `week-04` (the project root) unless stated otherwise. The path of the project contains a space on the generation machine: quote paths in your own shell.

---

## 1. Layers and precedence

Configuration reaches a JVM through these layers. Higher rows win. The two Spring runtimes and the courier simulator follow the same idea; the simulator has no Spring and only reads two command-line options.

| Rank | Layer | Who writes it | Notes |
|---|---|---|---|
| 1 | Command-line arguments of the JVM (`--key=value`) | `start.sh` (section 5.2) | non-secret flags only: the lab flag, the courier base URL, thread mode, Tomcat threads, gRPC on/off, TLS flag and keystore PATH, the unbounded flag |
| 2 | Operating-system environment of the JVM | `start.sh` (a subshell that unsets everything except `PATH HOME LANG TMPDIR`, then exports the secrets, then `exec java`) | `PB_COURIER_TOKEN` always, `PB_TLS_KEYSTORE_PASSWORD` only with `--tls`; relaxed binding (section 3) |
| 3 | `application.properties` inside the jar | the repository | the defaults; a change needs a rebuild (section 14) |
| 4 | Compiled-in values | `@Value("${spring.threads.virtual.enabled:false}")` and `@Value("${server.tomcat.threads.max:200}")` in `RuntimeInfo`; the `Limits` constants of `core` | only used when the key is absent from rank 3 (never the case here), or not configurable at all (section 9) |
| 5 | Script defaults | `start.sh` (`HEAP=512m`), `env.example`, `.env` | decide only what the scripts pass |

Spring Boot's own ordering (command line, then OS environment, then packaged `application.properties`) is what ranks 1-3 rely on: verify on the Mac (check C-19).

What `start.sh` does to the ambient environment, in this order:

1. It reads the two tunables `PARCELPATH_HEAP` and `PARCELPATH_TOMCAT_THREADS` (from the exported environment, else from `.env`, section 11).
2. It UNSETS every exported variable of THIS script whose name starts with `PARCELPATH_` (except the two tunables), `SPRING_`, `SERVER_`, `MANAGEMENT_` or `PB_`, plus `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS`, and remembers only the NAMES for the "ignored inherited variables" log line.
3. Inside the subshell that starts the JVM, `_scrub_environment` unsets EVERY other exported variable except `PATH`, `HOME`, `LANG` and `TMPDIR` (the effect of `env -i` without putting a secret on a command line). So the JVM never inherits `JAVA_HOME`, `JAVA_TOOL_OPTIONS`, a proxy variable or an ambient `SPRING_*`: `java` is found through `PATH`.
4. Only then does it export `PB_COURIER_TOKEN` (and `PB_TLS_KEYSTORE_PASSWORD`) and `exec java`.
5. `test.sh` does a smaller scrub (prefixes `PARCELPATH_`, `SPRING_`, `SERVER_`, `MANAGEMENT_`, `PB_`) before Maven; it does NOT scrub `JAVA_TOOL_OPTIONS` (Maven and corporate proxies may need it).

Consequence: a variable you export yourself (for example `SERVER_PORT=9999` or `PARCELPATH_LAB_ENABLED=true`) is IGNORED by `start.sh`. Use the flag instead (`--lab`). A hand-started `java -jar` is not scrubbed: run `env | grep -E '^(PARCELPATH_|SERVER_|SPRING_|MANAGEMENT_|PB_)'` first (it should print nothing).

---

## 2. application.properties key by key

Both files contain no secret: the courier token and the keystore password are `${...}` placeholders that read the environment and default to empty.

### 2.1 tracking-mvc (`backend/tracking-mvc/src/main/resources/application.properties`, 74 lines)

#### HTTP server

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `server.address` | `127.0.0.1` | bind to loopback: nothing outside this machine can connect; changing it exposes the unauthenticated lab and read endpoints (known defects 2 and 13) | `SecureDefaultsTest` (loopback in the running context and as the file default) |
| `server.port` | `20401` | REST (HTTP/1.1 and h2c). There is NO `--port` flag: the ports are fixed (section 7). Tests set `server.port=0` | `StartupChecks` (range 0..65535) |
| `server.http2.enabled` | `true` | offers cleartext HTTP/2 (h2c upgrade) next to HTTP/1.1 on the same port. UNVERIFIED (C-04) | `Http2CleartextTest`, S04-07 `h2c` |
| `server.tomcat.threads.max` | `200` | worker threads of the `mvc-platform` mode; `start.sh --tomcat-threads N` (1..500) overrides it (S04-10 uses 20). It is still reported in virtual mode (the `tomcatMaxThreads` of `/lab/stats`) although virtual threads do not use the pool. Little's law: 200 threads held 0.5 s each allow about 400 ETA requests per second (ILLUSTRATIVE) | `RuntimeInfo`, S04-10 |
| `server.tomcat.accept-count` | `100` | backlog of the listening socket once `max-connections` (2000) is reached; requests beyond the worker threads wait on already accepted connections (UNVERIFIED, C-14) | none (default kept) |
| `server.tomcat.max-connections` | `2000` | open sockets the connector accepts | none |
| `server.tomcat.keep-alive-timeout` | `5s` | an idle HTTP/1.1 connection is closed after 5 s. Boot 4 property name UNVERIFIED (C-14) | S04-07 (reuse), `ConnectionReuseTest` |
| `server.tomcat.max-keep-alive-requests` | `100` | an HTTP/1.1 connection serves at most 100 requests, then is retired: `connbench` sends 10 warm-up plus 100 measured requests, so keep-alive is PREDICTED to need 2 connections. UNVERIFIED (C-14) | S04-07 |
| `server.tomcat.connection-timeout` | `10s` | idle connection and request-start timeout | none |

Not set (Boot and Tomcat defaults apply): `server.max-http-request-header-size`, `server.tomcat.max-swallow-size`, the HTTP/2 stream and header limits (known defect 14), and `spring.web.resources.add-mappings` (so the resource handler exists and a POST to an unknown path under `/api/v1` is 405, not 404: 17 section 8 item 17).

#### Threads and JSON

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `spring.threads.virtual.enabled` | `false` | `false` = platform threads (`mvc-platform`). `start.sh` ALWAYS passes the value explicitly (`false` or `true` for `mvc-virtual`). It also decides the gRPC executor: virtual-thread-per-task when true, grpc-java's default cached pool when false. UNVERIFIED that it applies to Tomcat's executor (C-08) | `VirtualThreadModeTest`, S04-10 |
| `spring.jackson.deserialization.fail-on-unknown-properties` | `true` | strict request reader for framework-converted bodies; the event controller also parses strictly itself (`ParcelPathJsonMapper` bean, duplicate keys and trailing tokens rejected). Jackson 3 property name and effect UNVERIFIED (C-03) | `CourierEventApiTest` (unknown property), `ValidationTest` |

#### Actuator

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `management.endpoints.web.exposure.include` | `health,metrics` | `env`, `beans`, `heapdump`, `shutdown` answer 404. UNVERIFIED that `metrics` exists with the Boot 4 starter (C-01) | `SecureDefaultsTest` |
| `management.endpoint.health.show-details` | `never` | `/actuator/health` shows only `{"status":"UP"}` (the readiness check of the scripts matches `"status" *: *"UP"`) | `SecureDefaultsTest`, `RestApiTest` |

#### gRPC server (`parcelpath.grpc.*`)

| Key | Default | Range enforced by `StartupChecks` | Meaning and reason |
|---|---|---|---|
| `parcelpath.grpc.enabled` | `true` | boolean | `false` skips the gRPC server entirely (`start.sh --grpc-off`; S04-01, 02, 06, 09 then exit 2) |
| `parcelpath.grpc.port` | `20402` | 0..65535 (0 binds a free port, used by tests; `RuntimeInfo.grpcPort()` reports the real one) | listen port on 127.0.0.1 (plaintext) |
| `parcelpath.grpc.max-inbound-message-bytes` | `65536` | greater than 0 | largest accepted inbound message (64 KiB); larger fails with RESOURCE_EXHAUSTED from grpc-java (`GrpcApiTest`) |

#### TLS connector (`parcelpath.tls.*`)

| Key | Default | Range enforced | Meaning and reason |
|---|---|---|---|
| `parcelpath.tls.enabled` | `false` | boolean | `true` adds the extra Tomcat connector (TLS 1.3 and 1.2, ALPN `h2` and `http/1.1`) on `parcelpath.tls.port`. Only `start.sh --tls` sets it |
| `parcelpath.tls.port` | `20403` | 0..65535 (0 = ephemeral, tests) | listen port, 127.0.0.1 only |
| `parcelpath.tls.keystore-path` | empty | required and must be an existing regular file when enabled | the PKCS12 keystore; `start.sh --tls` passes the ABSOLUTE path `.run/tls/keystore.p12` (a path is not a secret) |
| `parcelpath.tls.keystore-password` | `${PB_TLS_KEYSTORE_PASSWORD:}` | required (non-empty) when enabled | never in the file: random per keystore (32 hex characters in `.run/tls/keystore.pass`, mode 600), handed to the JVM only through the environment; masked as `***` by `Tls.toString` |
| `parcelpath.tls.key-alias` | `parcelpath` | not blank when enabled | alias of the key entry that `scripts/tls-setup.sh` creates |

#### Courier client, deadline, token and lab

| Key | Default | Range enforced | Meaning and reason |
|---|---|---|---|
| `parcelpath.courier.base-url` | `http://127.0.0.1:20405` | http(s) URL with a host | the courier simulator; `start.sh` ALWAYS passes `--parcelpath.courier.base-url=http://127.0.0.1:20405` explicitly |
| `parcelpath.courier.connect-timeout-ms` | `200` | greater than 0 | connect timeout of the shared JDK `HttpClient` |
| `parcelpath.deadline.default-ms` | `1000` | at least 1 and at most `max-ms` | budget when `X-Deadline-Ms` is absent (and the gRPC budget without a client deadline) |
| `parcelpath.deadline.max-ms` | `5000` | not below `default-ms` | largest accepted `X-Deadline-Ms`; also the cap of a gRPC budget |
| `parcelpath.deadline.reserve-ms` | `50` | at least 0 and below `default-ms` | time kept back from the budget for answering: courier timeout = `max(1, remaining - reserve)` |
| `parcelpath.courier-token` | `${PB_COURIER_TOKEN:}` | none | empty = every `POST .../events` answers 503 `courier_updates_disabled` (fails closed); `start.sh` generates a random token per start; masked as `***` by `ParcelPathProperties.toString` |
| `parcelpath.lab.enabled` | `false` | boolean | `true` exposes `/lab/stats`, `/lab/stats/reset`, `/lab/reset`, `/lab/config` (loopback, no token); `false` = every method on `/lab/**` answers 404 `not_found` (`LabDisabledController`). `start.sh` ALWAYS passes it explicitly |
| `parcelpath.lab.unbounded-courier` | `false` | `true` is refused unless `parcelpath.lab.enabled=true` | flawed baseline: the ETA call has no timeout and no deadline (S04-05 part B). `start.sh --unbounded-courier` passes `true` and needs `--lab` |

### 2.2 tracking-reactive (`backend/tracking-reactive/src/main/resources/application.properties`, 35 lines)

| Key | Default | Meaning and reason |
|---|---|---|
| `spring.application.name` | `parcelpath-reactive` | label only |
| `spring.main.web-application-type` | `reactive` | selects WebFlux (the WebMVC classes are not on the class path anyway) |
| `server.address` | `127.0.0.1` | loopback only |
| `server.port` | `20404` | WebFlux REST (the MVC port 20401 is not used by this runtime) |
| `server.http2.enabled` | `true` | h2c next to HTTP/1.1 |
| `spring.web.resources.add-mappings` | `false` | no static resource handler: every unknown path, any method, is a plain 404 `not_found` (item 17: MVC answers 405 for a POST there) |
| `spring.jackson.deserialization.fail-on-unknown-properties` | `true` | strict request reader (the controller also parses strictly itself) |
| `management.endpoints.web.exposure.include` | `health,metrics` | as MVC |
| `management.endpoint.health.show-details` | `never` | as MVC |
| `parcelpath.courier.base-url` | `http://127.0.0.1:20405` | passed explicitly by `start.sh` |
| `parcelpath.courier.connect-timeout-ms` | `200` | Netty `CONNECT_TIMEOUT_MILLIS`; a connect timeout is reported as 504 like a read timeout (17 section 8 item 29) |
| `parcelpath.deadline.default-ms` / `max-ms` / `reserve-ms` | `1000` / `5000` / `50` | same budget arithmetic through `Mono.timeout` |
| `parcelpath.courier-token` | `${PB_COURIER_TOKEN:}` | empty = 503 `courier_updates_disabled` |
| `parcelpath.lab.enabled` / `unbounded-courier` | `false` / `false` | as MVC |

Keys the reactive runtime does NOT have: `server.tomcat.*`, `spring.threads.virtual.enabled`, `parcelpath.grpc.*`, `parcelpath.tls.*` (no gRPC, no TLS: known defect 4). `start.sh --tomcat-threads` is not passed to it (a note is printed); `--tls` and `--grpc-off` are refused with `--runtime reactive`. The event-loop thread count is Reactor Netty's default (about the CPU core count) and not a property of this project.

### 2.3 Differences between the two runtimes' validation (same keys, different checks)

| Rule | tracking-mvc `StartupChecks` | tracking-reactive `StartupChecks` |
|---|---|---|
| When it runs | `InitializingBean.afterPropertiesSet` | the constructor of a `@Configuration` (before the web server starts) |
| `unbounded-courier` without `lab.enabled` | `IllegalStateException` | `IllegalStateException` |
| Courier URL | http(s) with a host; not empty | http(s), absolute, with a host |
| Connect timeout | greater than 0 | 1..10000 |
| `default-ms` | at least 1 and not above `max-ms` | 1..`max-ms` |
| `max-ms` | (implied by the line above) | 1..60000 |
| `reserve-ms` | 0 .. below `default-ms` | 0 .. below `max-ms` |
| Ports, TLS, gRPC | checked | not applicable |
| Logs the effective settings | no | yes (one INFO line, section 10) |

With the shipped defaults both accept everything; the differences only matter for hand-edited values (for example `reserve-ms=900` with `default-ms=1000` passes MVC and reactive, while `reserve-ms=1000` fails MVC and passes the reactive check; `max-ms=100000` passes MVC and fails reactive). Treat it as an observation (O-61 in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)), not a contract.

### 2.4 Courier simulator (no properties file)

`CourierSimMain` takes two command-line options and nothing else: `--port N` (0..65535, default 20405; 0 = ephemeral, tests) and `--delay-ms N` (0..10000, default 0). `start.sh` and `courier.sh start` pass `--port 20405 --delay-ms <N>`. The delay can be changed while it runs: `POST /courier/config?delayMs=N` (`bash scripts/courier.sh delay N`); a per-request `delayMs` query parameter (0..10000) overrides it for one call. An invalid option prints a message on standard error and exits with status 2 (a bind failure exits 1).

---

## 3. Relaxed binding (check C-19: verify on the Mac)

Spring's relaxed binding lets an environment variable bind to a property: upper-case, dots and dashes become underscores or are dropped. The forms below are the ones that WOULD work for a hand-started JVM; `start.sh` never uses them for the project keys because it passes non-secret values as `--key=value` arguments and scrubs the ambient environment.

| Property | Environment form | Used by the scripts? | Comment |
|---|---|---|---|
| `parcelpath.lab.enabled` | `PARCELPATH_LAB_ENABLED` | no: `--parcelpath.lab.enabled=...` is passed | scrubbed if you export it |
| `parcelpath.lab.unbounded-courier` | `PARCELPATH_LAB_UNBOUNDEDCOURIER` | no: `--parcelpath.lab.unbounded-courier=true` is passed | the dash is DROPPED in the environment form |
| `parcelpath.courier.base-url` | `PARCELPATH_COURIER_BASEURL` | no: argument | dash dropped |
| `parcelpath.deadline.default-ms` | `PARCELPATH_DEADLINE_DEFAULTMS` | no | no script flag (edit the file and rebuild, or pass `--parcelpath.deadline.default-ms=...` to a hand-started JVM) |
| `parcelpath.grpc.enabled` | `PARCELPATH_GRPC_ENABLED` | no: `--parcelpath.grpc.enabled=false` for `--grpc-off` | |
| `parcelpath.tls.keystore-path` | `PARCELPATH_TLS_KEYSTOREPATH` | no: argument with the absolute path | |
| `spring.threads.virtual.enabled` | `SPRING_THREADS_VIRTUAL_ENABLED` | no: `--spring.threads.virtual.enabled=true|false` | |
| `server.tomcat.threads.max` | `SERVER_TOMCAT_THREADS_MAX` | no: `--server.tomcat.threads.max=N` | |
| `parcelpath.courier-token` | the placeholder `${PB_COURIER_TOKEN:}` in the file | YES: `PB_COURIER_TOKEN` is exported | NOT `PARCELPATH_COURIERTOKEN`: `PB_` is not a Spring prefix, so the file names it explicitly. A `PARCELPATH_COURIERTOKEN` variable would also bind and would override the placeholder (another reason the scripts scrub `PARCELPATH_*`) |
| `parcelpath.tls.keystore-password` | the placeholder `${PB_TLS_KEYSTORE_PASSWORD:}` | YES (only with `--tls`) | same reasoning |

Keys with NO script flag (change them by editing `application.properties` and rebuilding, or by passing a `--key=value` argument to a hand-started JVM): `server.tomcat.accept-count`, `max-connections`, `keep-alive-timeout`, `max-keep-alive-requests`, `connection-timeout`, `parcelpath.deadline.*`, `parcelpath.courier.connect-timeout-ms`, `parcelpath.grpc.port`, `parcelpath.grpc.max-inbound-message-bytes`, `parcelpath.tls.port`, `parcelpath.tls.key-alias`, `management.*`. Exporting `SERVER_TOMCAT_*` variables for them is pointless because `start.sh` scrubs them.

---

## 4. Environment variables

### 4.1 Read by the scripts (host side)

| Variable | Default | Read by | Meaning |
|---|---|---|---|
| `PARCELPATH_HEAP` | `512m` (script default) | `start.sh` (also from `.env`) | the `-Xmx` of the tracking JVM; must match `^[0-9]{1,5}[mMgG]$`; flag `--heap` wins |
| `PARCELPATH_TOMCAT_THREADS` | unset (the file's 200) | `start.sh` (also from `.env`) | Tomcat worker threads 1..500 for the MVC runtimes; flag `--tomcat-threads` wins; ignored by `reactive` |

No other variable is read from the environment or from `.env`: the scripts never read `PB_COURIER_TOKEN` or `PB_TLS_KEYSTORE_PASSWORD` from the caller (they generate them), and they never read or change `JAVA_HOME` (the Java and Maven on `PATH` are used; the project requires Java 21, checked by `require_java21`).

### 4.2 Exported BY `start.sh` to the application JVM

| Variable | Value | When | Never |
|---|---|---|---|
| `PB_COURIER_TOKEN` | 48 hex characters from `/dev/urandom` (a NEW one at every start), also written to `.run/courier-token` (mode 600) | always | on a command line, in a log, in this document |
| `PB_TLS_KEYSTORE_PASSWORD` | the content of `.run/tls/keystore.pass` (32 hex characters, created by `tls-setup.sh`) | only with `--tls` | on a command line, printed |
| inherited | `PATH`, `HOME`, `LANG`, `TMPDIR` | always | everything else is unset |

The courier simulator is started the same way but receives no secret at all.

### 4.3 Exported by `test.sh` to Maven and the tests

None. `test.sh` only REMOVES ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` so a leftover value cannot change what the tests expect. The Spring tests start their OWN servers on ephemeral ports (`server.port=0`, gRPC port 0, TLS port 0) with a fake courier on an ephemeral port, and a self-signed test keystore generated by the test itself, so they need neither a running lab nor the files under `.run/`. Surefire passes one system property: `parcelpath.contracts.dir` = `${project.basedir}/../../contracts`.

### 4.4 Variables that exist only in tests and docs

`PB_COURIER_TOKEN` and `PB_TLS_KEYSTORE_PASSWORD` are the only secret-carrying names in the project. A test never uses a real value: the tests configure the token and keystore password as properties of the test application context. Do not put a token in a document, a shell history or a ticket.

---

## 5. Script flags and the Spring arguments they pass

### 5.1 start.sh flags

`bash scripts/start.sh [--runtime mvc-platform|mvc-virtual|reactive] [--tomcat-threads N] [--lab] [--tls] [--unbounded-courier] [--courier-delay-ms N] [--no-courier] [--grpc-off] [--heap 512m]`

| Flag | Default | Range or values | Effect | Refusal |
|---|---|---|---|---|
| `--runtime X` | `mvc-platform` | the three names | picks the jar (`tracking-mvc-1.0.0.jar` or `tracking-reactive-1.0.0.jar`), the REST port (20401 or 20404) and the thread mode | any other value: `die` (exit 1) |
| `--tomcat-threads N` | env/`.env`, else the file's 200 | 1..500 | `--server.tomcat.threads.max=N` | outside the range: `die`; with `reactive`: note, not passed |
| `--lab` | off | flag | `--parcelpath.lab.enabled=true` (otherwise `=false`, ALWAYS passed) | |
| `--tls` | off | flag | `--parcelpath.tls.enabled=true --parcelpath.tls.keystore-path=<abs>/.run/tls/keystore.p12` and `PB_TLS_KEYSTORE_PASSWORD` | with `reactive`: `die`; keystore, password file or PEM missing: prints "run `bash scripts/tls-setup.sh`" and exits 1 |
| `--unbounded-courier` | off | flag | `--parcelpath.lab.unbounded-courier=true` | without `--lab`: `die` |
| `--courier-delay-ms N` | `0` | 0..10000 | the simulator's default delay (`--delay-ms N`, or set through `/courier/config` when a healthy simulator is reused) | outside the range: `die`; with `--no-courier`: note, ignored |
| `--no-courier` | off | flag | do not start the simulator (a healthy one that already runs is left alone) | |
| `--grpc-off` | off | flag | `--parcelpath.grpc.enabled=false` (MVC only) | with `reactive`: `die` |
| `--heap SIZE` | `512m` | `^[0-9]{1,5}[mMgG]$` | `-Xmx` | any other value: `die` |
| `--port` | not offered | | the ports are fixed | `die` with an explanation |

Order of work: validate, require Java 21 and curl, `ensure_built` (builds only when an artefact is missing or older than a source or `pom.xml`), scrub, `stop.sh --keep-courier`, refuse when a needed port is held by a process that is not ours, start (or reuse) the courier, generate the token, start the JVM, wait at most 60 s for REST (`GET /actuator/health` UP), gRPC (TCP connect), TLS (GET with the pinned certificate) and the courier. On success one line is printed on standard output:

```
started runtime=<mode> rest=<url> grpc=<host:port|off> tls=<url|off> courier=<url|off> lab=<true|false>
```

and `.run/` records `tracking.pid`, `mode`, `port` (20401 or 20404), `lab`, `tls-enabled`, `grpc`, `courier.pid`. On failure the last 30 log lines are printed, what the call started is stopped, and the exit status is 1.

### 5.2 The exact JVM command (secrets excluded)

```
java -Xmx<HEAP> -jar backend/tracking-mvc/target/tracking-mvc-1.0.0.jar \
     --parcelpath.lab.enabled=<true|false> --parcelpath.courier.base-url=http://127.0.0.1:20405 \
     --spring.threads.virtual.enabled=<true|false> [--server.tomcat.threads.max=N] [--parcelpath.grpc.enabled=false] \
     [--parcelpath.tls.enabled=true --parcelpath.tls.keystore-path=<abs path>] [--parcelpath.lab.unbounded-courier=true]
```

For `--runtime reactive` the jar is `tracking-reactive-1.0.0.jar` and only `--parcelpath.lab.enabled`, `--parcelpath.courier.base-url` and `--parcelpath.lab.unbounded-courier` are passed. The JVM is started with `nohup` and its output appended to `.run/logs/tracking.log`; the working directory is the project root.

### 5.3 The other scripts

| Script | Arguments | Effect and exit status |
|---|---|---|
| `build.sh` | none | `mvn -q -Dmaven.test.skip=true package` in the project root (tests are neither compiled nor run), then checks the four artefacts and the lab-tools `target/lib/*.jar`; 0 built, 1 failed or an artefact missing |
| `stop.sh` | `--keep-courier` | SIGTERM, a 10 s wait, then SIGKILL of that pid tree, only for a pid whose command line contains the jar name or `CourierSimMain`; removes the pid and state files (never `.run/tls/`); always 0 |
| `health.sh` | none | prints `runtime=`, `rest=`, `grpc=`, `courier=`, `tls=` then `HEALTHY`; 0 healthy, 1 something that runs is DOWN, 2 nothing started. gRPC is checked by a TCP connect only (item 19) |
| `seed.sh` | none | `POST /lab/reset` (needs lab mode); prints the JSON; 0 done, 1 failed, 2 nothing to do |
| `test.sh` | `--module core|grpc-contract|tracking-mvc|tracking-reactive|courier-sim|lab-tools` | `mvn -q test` (or `-pl backend/NAME -am test`), output saved under `.run/results/`, a Surefire summary; the exit status is Maven's |
| `run-scenario.sh` | `list` (default), `S04-NN`, `all` | runs scenarios; `all` prepares each with `start.sh --lab` and prints a PASS/FAIL/SKIPPED table; cannot pass `--with-tests` to S04-11 (item 20) |
| `tls-setup.sh` | `--force` | creates `.run/tls/keystore.p12`, `keystore.pass`, `parcelpath-localhost.pem`; refuses to overwrite without `--force`; 0 created, 1 refused or failed |
| `courier.sh` | `start [--delay-ms N]`, `stop`, `delay N`, `stats`, `reset`, `status` | controls the simulator on 20405; `status` exits 1 when DOWN |
| `grpc.sh` | passed through to `grpc-call` (`--method`, `--parcel`, `--limit`, `--cursor`, `--deadline-ms`, `--cancel-after-ms`) | always `--target 127.0.0.1:20402`; the exit status is the tool's |
| `reset.sh` | `--yes` (required) | stops everything and deletes only `.run/` after real-path checks; 0 done, 1 refused |

### 5.4 Lab tool options (all through `Cli`)

`java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli <command> [options]` (the class path separator is `;` under Git Bash on Windows; the scripts' `run_lab` handles both). Every `--base`, `--rest`, `--target` and `--grpc` must be `127.0.0.1` or `localhost` (exit 2 otherwise). Output is `key=value` lines and a final `result=done`; the exit status is 0 for a completed run (even `parity_ok=false`), 2 for a usage error, 3 for an unexpected error.

| Command | Options (range; default) |
|---|---|
| `parity` | `--rest URL --grpc HOST:PORT [--parcels N]` (default 100) |
| `connbench` | `--mode h1-new|h1-keepalive|h2c|tls-h1-new|tls-h1|tls-h2 --base URL [--requests 1..100000; 200] [--cacert PEM] [--parcel PP-nnnnnn; PP-000001]`; TLS modes need an `https://` base and `--cacert`; plain modes need `http://` |
| `grpcbench` | `--target HOST:PORT --mode reuse|new-channel [--requests 1..100000; 200]` |
| `serbench` | `[--events 1..1000; 20] [--iterations 1..5000000; 20000]` |
| `slowload` | `--base URL --requests 1..100000 [100] --concurrency 1..2000 [10] [--deadline-ms 0..3600000] [--parcel PP-000050] [--client-timeout-ms 1..600000; 8000]` |
| `abort` | `--base URL --requests 1..2000 [1] --abort-after-ms 0..60000 [200] [--deadline-ms 1..3600000] [--parcel PP-000050]` |
| `contract` | `--base URL --contracts DIR [--mutate]` (the courier-event checks are skipped: no token is passed to the tool) |
| `grpc-call` | `--target HOST:PORT --method GetTracking|ListHistory|GetEta --parcel ID [--limit 0..1000] [--cursor C] [--deadline-ms 1..3600000; 30000 safety] [--cancel-after-ms 1..600000]`; `--parcel` accepts any identifier-shaped value (1..64 of `A-Za-z0-9._-`) so that S04-02 can send `PP-12`; the other tools keep the strict `PP-nnnnnn` check |

---

## 6. Maven and pom properties

Parent `pom.xml` (packaging `pom`, parent `spring-boot-starter-parent:4.0.0`, UNVERIFIED, check C-01):

| Property | Value | Meaning |
|---|---|---|
| `java.version` | `21` | compiler release |
| `project.build.sourceEncoding` | `UTF-8` | |
| `grpc.version` | `1.71.0` | imported through `grpc-bom`; UNVERIFIED (C-02) |
| `protobuf.version` | `3.25.5` | `protobuf-java` and `protocVersion`; must match the grpc-java line; UNVERIFIED (C-02) |
| `protobuf.maven.plugin.version` | `3.3.0` | `io.github.ascopes:protobuf-maven-plugin`; version and macOS arm64 resolution of `protoc` and `protoc-gen-grpc-java` UNVERIFIED (C-02); the documented fallback is `org.xolstice.maven.plugins:protobuf-maven-plugin` with `os-maven-plugin` |

Surefire (parent): `forkCount 1`, `reuseForks true` (one forked JVM per module, classes one after another), `systemPropertyVariables`: `parcelpath.contracts.dir` = `${project.basedir}/../../contracts`.

| Module | artifactId | Notable build settings |
|---|---|---|
| `backend/core` | `parcelpath-core` | depends only on `tools.jackson.core:jackson-databind` (BOM managed); no Spring |
| `backend/grpc-contract` | `parcelpath-grpc-contract` | `protobuf-maven-plugin` `generate`; `binaryMavenPlugin` `io.grpc:protoc-gen-grpc-java` `${grpc.version}` with `options=@generated=omit`; the proto is `src/main/proto/parcelpath/v1/parcel_tracking.proto` |
| `backend/tracking-mvc` | `tracking-mvc` | `spring-boot-starter-webmvc`, `-actuator`, `grpc-netty-shaded`, `grpc-stub`, `grpc-protobuf`; `finalName tracking-mvc-${project.version}`; `spring-boot-maven-plugin` `mainClass com.senior.parcelpath.mvc.ParcelPathMvcApplication`, goal `repackage` |
| `backend/tracking-reactive` | `tracking-reactive` | `spring-boot-starter-webflux`, `-actuator`; `finalName tracking-reactive-${project.version}`; `mainClass com.senior.parcelpath.reactive.ParcelPathReactiveApplication` |
| `backend/courier-sim` | `courier-sim` | no dependency except JUnit for tests; run with `java -cp backend/courier-sim/target/classes com.senior.parcelpath.courier.CourierSimMain` |
| `backend/lab-tools` | `lab-tools` | `maven-dependency-plugin` `copy-dependencies` in `package`, `includeScope runtime`, to `target/lib`; run with `-cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*"` |

`build.sh` runs `mvn -q -Dmaven.test.skip=true package` ONCE; every script that needs an artefact calls `ensure_built` before any timed window, so Maven never runs inside a measurement. Spring Boot starters named `spring-boot-starter-webmvc` and `spring-boot-starter-webflux` are the Boot 4 names (UNVERIFIED, C-01).

---

## 7. Ports

| Port | Bound by | Protocols | When |
|---|---|---|---|
| 20401 | tracking-mvc (Tomcat) | HTTP/1.1 and h2c | `mvc-platform`, `mvc-virtual` |
| 20402 | tracking-mvc (grpc-java Netty server) | gRPC, plaintext | MVC runtimes unless `--grpc-off` |
| 20403 | tracking-mvc (second Tomcat connector) | HTTPS (TLS 1.3 and 1.2; ALPN `h2` and `http/1.1`) | only with `--tls` |
| 20404 | tracking-reactive | HTTP/1.1 and h2c | `reactive` |
| 20405 | courier-sim (JDK `HttpServer`) | HTTP/1.1 | with every start unless `--no-courier` |

All bind 127.0.0.1 only (`InetAddress.getLoopbackAddress()` for the simulator). Exactly one tracking runtime runs at a time, plus the simulator; `start.sh` stops a running runtime first and refuses to start when a needed port is held by a process that has no matching pid file. The tests use port 0 (an ephemeral port) for REST, gRPC, TLS and the fake courier, so they never collide with 20401-20405.

---

## 8. Secure-default startup refusals

| Where | Condition | Message (property named, never a secret value) | Test |
|---|---|---|---|
| `start.sh` | `--unbounded-courier` without `--lab` | "...refused without --lab" | script validation |
| `start.sh` | `--tls` with `--runtime reactive` | "--tls is supported by the mvc runtimes only..." | |
| `start.sh` | `--grpc-off` with `--runtime reactive` | "--grpc-off is only meaningful for the mvc runtimes" | |
| `start.sh` | `--tls` and keystore, password file or PEM missing | asks you to run `bash scripts/tls-setup.sh`; exit 1 | |
| `start.sh` | a needed port in use by a foreign process | names the port; exit 1 | |
| tracking-mvc `StartupChecks` | `unbounded-courier=true` and not `lab.enabled` | "parcelpath.lab.unbounded-courier=true is a lab-only option and requires parcelpath.lab.enabled=true" | `UnboundedBaselineTest` |
| tracking-mvc `StartupChecks` | `tls.enabled=true` and no `keystore-path`, no password, a missing file or a blank alias | "...requires parcelpath.tls.keystore-path" / "...keystore-password (environment PB_TLS_KEYSTORE_PASSWORD)" / "...does not point to an existing file (run scripts/tls-setup.sh)" | `TlsTest` (positive case) |
| tracking-mvc `StartupChecks` | a port outside 0..65535, `grpc.max-inbound-message-bytes` not positive, a bad courier URL, a non-positive connect timeout, `default-ms` below 1 or above `max-ms`, `reserve-ms` negative or not below `default-ms` | the key name and the rule | |
| tracking-reactive `StartupChecks` | `unbounded-courier=true` and not `lab.enabled`; a bad courier URL; connect timeout outside 1..10000; `max-ms` outside 1..60000; `default-ms` outside 1..`max-ms`; `reserve-ms` outside 0..`max-ms`-1 | the key name and the value | `ReactiveSecureDefaultsTest` |
| `GrpcServerLifecycle` | the gRPC port cannot be bound | "gRPC server could not bind 127.0.0.1:<port>: ..." | |
| `TrackingService`, `ParcelPathJsonMapper` | none at startup | | |

Secure defaults that need no refusal because the default IS the safe state: loopback binding; lab OFF (404 for the whole `/lab/**` family on every method); courier token EMPTY (503 for every POST, never an open endpoint); TLS OFF; gRPC plaintext on loopback only; actuator `health,metrics` only with no details; error bodies without class names, stack traces or paths; secrets masked in `toString` and absent from `/lab/config` (only a boolean `updatesEnabled`).

---

## 9. Fixed values that are NOT keys

| Value | Where | Meaning |
|---|---|---|
| `DEFAULT_LIMIT` 20, `MAX_LIMIT` 100 | `core` `Limits` | page size default and cap (gRPC `limit` 0 = default) |
| `MAX_BODY_BYTES` 16384 | `core` `Limits` | request body cap (413 above; 411 without `Content-Length`); also the read cap in both controllers |
| `DEFAULT_DEADLINE_MS` 1000, `MAX_DEADLINE_MS` 5000, `RESERVE_MS` 50 | `core` `Limits` | the compiled defaults behind the `parcelpath.deadline.*` keys |
| `SAFETY_MS` 25 | `CourierClient` | extra wait of the caller beyond the HTTP request timeout |
| courier request connect timeout | `parcelpath.courier.connect-timeout-ms` (key) | 200 ms |
| `GRACE_SECONDS` 2 | `GrpcServerLifecycle` | graceful stop of the gRPC server |
| gRPC lifecycle phase | `Integer.MAX_VALUE - 10` | starts just before the web server, stops after it |
| `SET_CAP` 100000 | `ServiceStats` | cap of each distinct-value set (ports, thread names) |
| reactive pool 512 connections, 1024 pending, 10 s acquire, 10 s idle | `CourierWebClient` | dedicated pool so 60 ETA calls do not queue |
| event id regex `[A-Za-z0-9._-]{8,64}` | `TrackingService` | idempotency key format |
| location regex `[A-Za-z0-9 .,'-]{1,60}` | `TrackingService` | location field |
| note | `TrackingService` | at most 200 characters, no ISO control characters, null stored as empty |
| parcel id regex `PP-[0-9]{6}` (used with `matches()`) | `ParcelId` | a trailing newline does not match |
| `X-Request-Id` regex `[A-Za-z0-9_-]{1,64}` | both runtimes | echoed or replaced by a UUID |
| cursor length at most 128 characters; digits `[0-9]{1,9}` | `Cursor` | opaque cursor limits |
| simulator `MAX_DELAY_MS` 10000, `delayMs` regex `[0-9]{1,5}` | `CourierHandlers` | upper bound of every delay |
| simulator ETA | `15 + (parcelIndex x 7) % 165` | deterministic ETA minutes |
| `grpc-call` safety deadline 30 s, wait 10 s, READY wait 3 s | `GrpcCallCommand`, `GrpcSupport` | the tool never hangs |
| `connbench` / `grpcbench` warm-up 10 requests; connect 2 s, read 5 s | lab tools | not measured |
| the REST contract suite fixture assumption | `HttpContractSuite` | PP-000050 has 45 events (item 22) |
| Tomcat HTTP/2 limits | Tomcat defaults | known defect 14 |

---

## 10. Effective-value log lines

### 10.1 `start.sh` (standard error, prefix `[parcelpath]`)

```
effective runtime         = mvc-platform
effective lab endpoints   = true
effective heap            = 512m  (source: script default)
effective tomcat threads  = application default (200)
effective grpc / tls      = on / off
effective unbounded ETA   = false
effective courier delay   = 0 ms
ignored inherited variables: none
```

(The lines show the DEFAULT start `--lab`; PREDICTED text, verify on the Mac.) With a flag the source changes (`flag --tomcat-threads`, `.env (PARCELPATH_HEAP)`, `environment (PARCELPATH_HEAP)`). When ambient variables were removed, their NAMES (never the values) are printed after "ignored inherited variables". The last lines are the pid line, which names `.run/logs/tracking.log` and the token FILE (never the token), and the single `started runtime=...` line on standard output.

### 10.2 The applications

| Source | Line | When |
|---|---|---|
| tracking-reactive `StartupChecks` (INFO) | `effective settings: runtime=reactive lab=<b> unboundedCourier=<b> courierBaseUrl=<url> connectTimeoutMs=<n> deadlineDefaultMs=<n> deadlineMaxMs=<n> reserveMs=<n> courierTokenConfigured=<b>` | at start (only a boolean for the token) |
| tracking-mvc `GrpcServerLifecycle` | `gRPC server listening on 127.0.0.1:<port> (handlers on virtual threads|grpc default executor)` | at start, or `gRPC server disabled (parcelpath.grpc.enabled=false)` |
| tracking-mvc `ApiExceptionHandler` | `unexpected error, request <requestId>` plus the stack trace | server log only, never in a response |
| tracking-reactive `CourierWebClient` | `courier call failed: <ExceptionSimpleName>` | a courier failure (no message, no body) |
| `GET /lab/config` (lab mode) | a JSON object of the effective settings; no token, no password | on request |

The MVC runtime has no "effective settings" line; use `GET /lab/config` (lab mode) to read the effective values and the REAL bound ports.

---

## 11. The .env file

`env.example` is the template (the generation tool refuses dotted names; on the Mac: `cp env.example .env`). `scripts/lib.sh` reads the two keys `PARCELPATH_HEAP` and `PARCELPATH_TOMCAT_THREADS` from `.env` line by line and NEVER sources the file (it cannot execute code). A value may contain only letters, digits, dot, underscore and dash; anything else is ignored with a log line. An exported variable always wins over the file, and a command-line flag wins over both. `.env` is git-ignored. It contains NO secret: the scripts ignore `PB_COURIER_TOKEN` and `PB_TLS_KEYSTORE_PASSWORD` if you put them there.

| Key | `env.example` value | Equals the default? |
|---|---|---|
| `PARCELPATH_HEAP` | `512m` | yes (script default) |
| `PARCELPATH_TOMCAT_THREADS` | `200` | yes (file default) |

---

## 12. The .run folder (git-ignored, created with mode 700)

| Path | Written by | Content |
|---|---|---|
| `.run/tracking.pid`, `.run/courier.pid` | `start.sh`, `courier.sh` | the pid of the subshell that becomes the JVM; checked against the command line (jar name or `CourierSimMain`) before any signal |
| `.run/mode`, `.run/port`, `.run/lab`, `.run/grpc` | `start.sh` | `mvc-platform|mvc-virtual|reactive`, `20401|20404`, `true|false`, `true|false` |
| `.run/tls-enabled` | `start.sh` | `true|false`: the TLS flag file (NOT `.run/tls`, which is the keystore directory: 17 section 8 item 24) |
| `.run/courier-token` | `start.sh` | 48 hex characters, mode 600, regenerated at every start, never printed |
| `.run/tls/keystore.p12`, `keystore.pass`, `parcelpath-localhost.pem` | `tls-setup.sh` | PKCS12 keystore (alias `parcelpath`, RSA 2048, CN=localhost, SAN `DNS:localhost,IP:127.0.0.1`, 30 days), password file (32 hex, mode 600), the PEM trust anchor |
| `.run/logs/tracking.log`, `.run/logs/courier.log` | `start.sh` | JVM output (no token, no password) |
| `.run/results/<id>-<timestamp>.txt`, `last-<id>.txt`, `test-<timestamp>.txt` | scenarios, `run-scenario.sh`, `test.sh` | captured output; no secret |

`stop.sh` removes the pid and state files but keeps the token file and `.run/tls/`; `bash scripts/reset.sh --yes` deletes `.run/` entirely (only after `pwd -P` real-path checks).

---

## 13. Secret handling

| Secret | Created | Stored | Reaches the JVM | Reaches a client | Exposure left (accepted for a local lab) |
|---|---|---|---|---|---|
| courier token | `start.sh`, 24 random bytes as 48 hex, every start | `.run/courier-token`, mode 600 | environment variable `PB_COURIER_TOKEN` set inside the subshell right before `exec java` | curl through `-K -` on standard input (`courier_token_config`) | visible to the same OS user through `ps eww` and the file (known defect 11, check C-17); one shared token, no rotation or expiry (defect 3) |
| TLS keystore password | `tls-setup.sh`, 32 hex characters | `.run/tls/keystore.pass`, mode 600 | `PB_TLS_KEYSTORE_PASSWORD` (only with `--tls`) | never | same as above; `keytool` reads it with `-storepass:file` and `-keypass:file`, never on a command line |
| TLS private key | `keytool -genkeypair` | inside `keystore.p12`, mode 600 | read by Tomcat from the keystore | never | self-signed, 30 days, trusted only through the explicit PEM (defect 6) |

Rules: never write a real token or password into a file of the repository, a document, a scenario, a test, a log or a command line; the placeholders in the properties files are empty by default; `ParcelPathProperties` and `Tls` mask the secret fields in `toString`; the lab tools never receive the token (`contract` passes `null`, so the courier-event checks of the contract suite are skipped there and covered by the Spring tests). If a secret is ever exposed, regenerate it: the token changes at every `start.sh`, the keystore with `bash scripts/tls-setup.sh --force`.

---

## 14. Restart matrix

| What you change | Needs | How |
|---|---|---|
| `--lab`, `--runtime`, `--tomcat-threads`, `--courier-delay-ms`, `--tls`, `--grpc-off`, `--unbounded-courier`, `--heap` | a restart of the tracking runtime | `bash scripts/start.sh <flags>` (it stops the old one first; the simulator is kept when healthy) |
| the simulator's default delay | nothing | `bash scripts/courier.sh delay N` or `POST /courier/config?delayMs=N` |
| a per-request deadline | nothing | the `X-Deadline-Ms` header |
| a value in `application.properties` with no flag (keep-alive, accept-count, `parcelpath.deadline.*`, ...) | a rebuild and a restart | edit the file, `bash scripts/build.sh` (or let `ensure_built` notice the newer source), then `bash scripts/start.sh ...` |
| a Java source or a `pom.xml` | a rebuild and a restart | same |
| the proto file | a rebuild of `grpc-contract` and everything that depends on it | `bash scripts/build.sh` |
| the fixture back to the original state | `POST /lab/reset` (lab mode) or a restart | `bash scripts/seed.sh` |
| the TLS certificate | `tls-setup.sh --force` and a restart with `--tls` | the old PEM no longer matches |
| the courier token | a restart | it is regenerated at every start |

---

## 15. Profiles and BLANK measurement tables

### 15.1 What each start command configures (configuration, not measurements)

| Command | Runtime | Lab | Threads | Courier delay | Notes |
|---|---|---|---|---|---|
| `bash scripts/start.sh` | `mvc-platform` | off | Tomcat 200 | 0 | the safe default; `/lab/**` is 404 |
| `bash scripts/start.sh --lab` | `mvc-platform` | on | 200 | 0 | the default state of every scenario (`restore_default_runtime`) |
| `bash scripts/start.sh --lab --runtime mvc-virtual` | `mvc-virtual` | on | virtual (Tomcat and gRPC) | 0 | S04-10 |
| `bash scripts/start.sh --lab --runtime reactive` | `reactive` on 20404 | on | event loops | 0 | no gRPC, no TLS |
| `bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500` | `mvc-platform` | on | 20 | 500 ms | S04-10 first run |
| `bash scripts/start.sh --lab --courier-delay-ms 3000` | `mvc-platform` | on | 200 | 3000 ms | S04-05 part A |
| `bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000` | `mvc-platform` | on | 200 | 3000 ms | S04-05 part B, the flawed baseline |
| `bash scripts/tls-setup.sh` then `bash scripts/start.sh --lab --tls` | `mvc-platform` | on | 200 | 0 | S04-08, REST also on 20403 |
| `bash scripts/start.sh --lab --grpc-off` | `mvc-platform` | on | 200 | 0 | S04-01, 02, 06, 09 exit 2 |
| `bash scripts/start.sh --no-courier` and `bash scripts/courier.sh stop` | | | | | S04-12 outage |

The nesting rule of the timeouts (the inner must be shorter than the outer) and the budget arithmetic are in [05-NOTES.md](05-NOTES.md) section "Timeouts, deadlines and cancellation as one system".

### 15.2 BLANK measurement tables (fill on the Mac with the output of the lab tools; never fill from a prediction)

S04-07 connection reuse (REPORT ONLY; 100 measured requests plus 10 warm-up, loopback):

| Mode | ok | errors | distinctRemotePorts | elapsed_ms | p50_ms | p95_ms | p99_ms | throughput_per_s | http_version_seen |
|---|---|---|---|---|---|---|---|---|---|
| `h1-new` | | | | | | | | | |
| `h1-keepalive` | | | | | | | | | |
| `h2c` | | | | | | | | | |

S04-08 local TLS (REPORT ONLY):

| Mode | ok | errors | elapsed_ms | p50_ms | p95_ms | p99_ms | throughput_per_s | http_version_seen |
|---|---|---|---|---|---|---|---|---|
| `h1-new` (cleartext reference) | | | | | | | | |
| `tls-h1-new` | | | | | | | | |
| `tls-h1` | | | | | | | | |
| `tls-h2` | | | | | | | | |

S04-09 REST versus gRPC (REPORT ONLY; `serbench` is not JMH):

| Measure | Value |
|---|---|
| `json_bytes` / `protobuf_bytes` (20 events) | |
| `json_gzip_bytes` / `protobuf_gzip_bytes` | |
| `json_ns_per_op` / `protobuf_ns_per_op` | |
| `grpcbench reuse`: p50 / p95 / p99 / throughput | |
| `grpcbench new-channel`: p50 / p95 / p99 / throughput | |
| `connbench h1-keepalive`: p50 / p95 / p99 / throughput | |

S04-10 thread models (60 requests, concurrency 60, deadline 2000 ms, courier delay 500 ms; REPORT ONLY):

| Runtime | ok_200 | errors | elapsed_ms | p50_ms | p95_ms | p99_ms | max_ms | maxInFlight | distinctHandlerThreads | virtualHandlerThreads |
|---|---|---|---|---|---|---|---|---|---|---|
| `mvc-platform` (20 threads) | | | | | | | | | | |
| `mvc-virtual` | | | | | | | | | | |
| `reactive` | | | | | | | | | | |

S04-05 and S04-06 timings (REPORT ONLY): ETA time at `X-Deadline-Ms: 500` bounded: ____ ms; unbounded baseline: ____ ms; gRPC deadline 300 ms: `grpc_status` ____; gRPC cancel after 200 ms: `courier.cancelled` ____, simulator `aborted` ____; REST abort on MVC: `aborted` ____.

---

## 16. Mistakes table

| Mistake | Symptom | Fix |
|---|---|---|
| Exporting `SERVER_PORT`, `SPRING_*` or `PARCELPATH_*` before `start.sh` | no effect; the names are listed under "ignored inherited variables" | use the script flags; for a hand-started JVM pass `--key=value` |
| Starting with `--unbounded-courier` and no `--lab` | the script refuses; a hand-started JVM stops at startup | add `--lab` (lab only) |
| Expecting `/lab/stats` without `--lab` | 404 `not_found` | restart with `--lab` |
| Posting an event right after a hand-started `java -jar` | 503 `courier_updates_disabled` (no `PB_COURIER_TOKEN`) | start with `start.sh`, or export the variable yourself in the same shell for that JVM only |
| Using the stale `.run/tls/parcelpath-localhost.pem` after `--force` | curl exit 60, `certificate verify failed` | pass the NEW PEM; regenerate means regenerate both |
| Passing a relative keystore path to a hand-started JVM | the TLS connector resolves it against Tomcat's base directory; `StartupChecks` checks the path against the working directory | use an absolute path (`start.sh` does) |
| Running a scenario with a different runtime than it needs | exit 2, nothing asserted | the message names the command; `bash scripts/start.sh --lab` |
| Reading `distinctRemotePorts` as an exact connection count | off by port reuse, IPv6 or NAT (defect 8) | treat it as a proxy |
| `--tomcat-threads` with `reactive` | note printed, no effect | the event loops are not configured through it |
| Editing `application.properties` and not rebuilding | the old value is still in the jar | `bash scripts/build.sh` (or rely on `ensure_built`) |
| Expecting `grpc.sh` to reach 20404 | gRPC exists only in the MVC runtimes | use `--runtime mvc-platform` |
| `keytool` rejects `-storepass:file` | usage text, partial files removed | check C-06 on the macOS JDK 21 |
| Setting `reserve-ms` at or above `default-ms` | MVC refuses to start; reactive may accept it (O-61) | keep 0 <= reserve < default |
| Treating a PREDICTED value in this document as a measurement | false confidence | the measurement tables are blank until a run fills them |

---

## 17. Verify on the Mac

| Item | Check | What to look at |
|---|---|---|
| Boot 4.0.0 resolves; starter names `spring-boot-starter-webmvc`, `-webflux`, `-actuator` exist | C-01 | `bash scripts/build.sh` output |
| grpc-java 1.71.0, protobuf 3.25.5, the `ascopes` plugin resolve `protoc` and the gRPC plugin for macOS arm64 | C-02 | `bash scripts/build.sh` output |
| Jackson 3 property name for strict unknown-property rejection; record serialisation; `null` inclusion | C-03 | `CourierEventApiTest`, `RestApiTest` |
| `server.http2.enabled=true` gives h2c; the JDK `HttpClient` upgrade works | C-04 | `Http2CleartextTest`, S04-07 `http_version_seen` |
| the programmatic TLS connector offers ALPN `h2` | C-05 | `TlsTest`, S04-08 |
| `keytool` options `-storepass:file`, `-ext SAN`, `-exportcert -rfc` | C-06 | `bash scripts/tls-setup.sh` |
| macOS curl `--cacert`, `--http2`, `-w '%{http_version}'` | C-07 | S04-08 |
| `spring.threads.virtual.enabled` applies to Tomcat's executor | C-08 | `VirtualThreadModeTest`, S04-10 `virtualHandlerThreads` |
| Tomcat keep-alive property names in Boot 4 | C-14 | S04-07 reuse counts |
| Spring relaxed binding of environment names | C-19 | a hand-started JVM with `PARCELPATH_LAB_ENABLED=true` |
| timing tolerances (504 within budget + 150 ms; thread-model durations) on an M1 Mac | C-20 | S04-05, S04-10 |
| bash 3.2 and the macOS tools (`lsof`, `nc`, `curl`) | C-16 | every script |
| the token is visible through `ps eww` | C-17 | `ps eww -p <pid>` as the same user |
