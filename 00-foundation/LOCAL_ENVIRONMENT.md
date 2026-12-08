# Local Environment Guide (Personal Machine)

Status of this file: GENERATED / NOT EXECUTED. Every command below is to be verified on the Mac before you rely on it. Where a fact depends on a tool version that has not been checked, it is marked UNVERIFIED.

Target machine for execution: personal Apple Silicon MacBook Air M1, 16 GB unified RAM, 256 GB internal SSD, macOS, optional external storage. The text and source files were generated on a different, restricted machine, so nothing here has been run.

Related files: [ROADMAP.md](ROADMAP.md), [PROGRESS.md](PROGRESS.md), [spec/Senior_Architect_Claude_Master_Prompt_v3.md](spec/Senior_Architect_Claude_Master_Prompt_v3.md).

Conventions used throughout:

- The repository root is `senior-architect/`. It contains only folders: `00-foundation/` and `week-01/` ... `week-24/`. Shell commands in this file are run from the repository root unless a block says otherwise.
- The parent folder is named `senior -architect` (with a space). Quote every path.
- Scripts are bash 3.2 compatible (the system bash on macOS) and are invoked as `bash scripts/<name>.sh` from inside a week folder.
- Java 21. Spring Boot 4.x, pinned per project, UNVERIFIED until checked on the Mac. Maven. No Maven wrapper is fabricated in the repository; you generate it on the Mac (see section 3).
- All services bind `127.0.0.1` only.
- Fictional and synthetic data only. No command in this repository asks for credentials, and none should be given any.

## 1. Principles

1. Reuse what is installed. You already have Java 21, Maven 3.9.x, Git and Homebrew. Do not reinstall a tool that works.
2. Verify versions first. Before any week, run the version checks in section 3 and compare against the week's `docs/02-SETUP.md`. If a version differs from a pin, stop and read the pin's compatibility note rather than upgrading blindly.
3. Install only when a week needs a new tool, and only that tool. Section 3 lists the first week each tool is needed. Week 01 needs nothing new.
4. Never use `sudo` for anything in this repository. If a step seems to need it, treat that as a defect in the instructions and stop.
5. Localhost only. Every service, container port and lab-only endpoint binds `127.0.0.1`. Container port mappings are written as `127.0.0.1:<host-port>:<container-port>`. Do not expose a lab endpoint to your network.
6. Secrets. Only dummy values appear in `.env.example` files. Copy to `.env` locally if a week asks for it; never commit `.env`; never put a real credential, token, or key into any lab file, log, or command.
7. One heavy lab at a time. Stop one week's stack before starting another. Use each week's lightweight profile when one exists.
8. Unique names. Each week uses its own Compose project name and its own ports, so stacks do not collide and cleanup never touches unrelated containers.
9. Honest status. Anything not run on this Mac is NOT EXECUTED. Predicted numbers are labelled PREDICTED. Estimates are labelled ESTIMATE. Never write a measured number you did not measure.
10. Initial downloads need internet (Maven Central, container registries, the npm registry). After that, see section 5 for offline use. No lab depends on a paid cloud service or an external runtime API.

## 2. Port table

Rule: main service port = 20000 + week x 100 + 1. Additional ports for the same week use +2, +3 and so on, within the week's block of 100 (for example Week 09 uses 20900-20999).

Why this range: it sits well away from the well-known default ports (5432, 6379, 9092 and so on) that a developer machine often already uses, and it is below the typical dynamic port range on macOS. Check the second claim on your machine with the command below (to be verified).

```bash
sysctl net.inet.ip.portrange.first net.inet.ip.portrange.last
```

Container-internal ports keep each product's normal default. Only the host side of a port mapping uses the lab range.

The main ports follow the rule and are fixed. The extra-port columns are PLANNED and UNVERIFIED: each week's `docs/07-CONFIGURATION.md` is authoritative for the final assignment, and this table must be updated if a week changes it.

| Week | Main port (127.0.0.1) | Planned extra ports (PLANNED, UNVERIFIED) |
|---|---|---|
| 01 | 20101 | None planned. JFR, GC logs, `jcmd` and thread dumps are local to the JVM and need no extra port |
| 02 | 20201 | 20202 PostgreSQL; 20203 flawed baseline variant |
| 03 | 20301 | 20302 PostgreSQL; 20303 MongoDB replica-set variant |
| 04 | 20401 | 20402 gRPC; 20403 local TLS endpoint; 20404 WebFlux variant; 20405 slow courier service |
| 05 | 20501 | 20502 simulated provider endpoint |
| 06 | 20601 | Four variants: 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion; 20605 PostgreSQL |
| 07 | 20701 | 20702 extracted fulfilment service; 20703 PostgreSQL |
| 08 | 20801 | 20802 projection worker; 20803 PostgreSQL |
| 09 | 20901 | 20902-20905 catalogue, cart, inventory, order services; 20906 Angular dev server; 20907-20910 service-owned databases |
| 10 | 21001 | 21002-21004 hotel, shuttle, payment services; 21005-21007 service-owned databases |
| 11 | 21101 | 21102 Kafka; 21103 RabbitMQ AMQP; 21104 RabbitMQ management; 21105 Mailpit SMTP; 21106 Mailpit UI (Kafka and RabbitMQ run in separate profiles, not together) |
| 12 | 21201 | 21202 Toxiproxy control API; 21203-21205 restaurant, pricing, delivery estimate simulators |
| 13 | 21301 | 21302 second application replica; 21303 Nginx; 21304 Redis; 21305 PostgreSQL; 21306 MongoDB; 21307 optional OpenSearch |
| 14 | 21401 | 21402-21404 regional shard databases; 21405 read replica; 21406 optional Cassandra |
| 15 | 21501 | 21502 Angular queue UI; 21503 PostgreSQL; 21504 Redis; 21505 payment simulator |
| 16 | 21601 | 21602 PostgreSQL; 21603 Redis |
| 17 | 21701 | 21702 second replica (Compose fallback); 21703 ingress or router; 21704-21709 kind or k3d port mappings |
| 18 | 21801 | 21802 second deployment slot; 21803 local router; 21804 PostgreSQL |
| 19 | 21901 | 21902 Keycloak; 21903 PostgreSQL |
| 20 | 22001 | 22002 Prometheus; 22003 Grafana; 22004 OpenTelemetry collector; 22005 trace UI; 22006 PostgreSQL; 22007 restore-target PostgreSQL |
| 21 | 22101 | 22102 legacy order module; 22103 new order module; 22104 PostgreSQL; 22105 MongoDB (catalogue migration drill) |
| 22 | 22201 | 22202 PostgreSQL (shared and per-tenant variants use further ports in 22203-22209) |
| 23 | 22301 | 22302 corrected variant; 22303 PostgreSQL |
| 24 | 22401 | 22402-22430 reserved: catalogue, cart, inventory, order, payment simulator, notification, identity, Angular UI, databases, Redis, broker, telemetry |

Check that a port is free before starting a week (run from anywhere; replace the number):

```bash
lsof -nP -iTCP:20101 -sTCP:LISTEN
```

No output means nothing is listening on that port. Run it for every port a week uses (listed in that week's `docs/02-SETUP.md`).

DNS and hostnames: where a lab needs a name other than `localhost`, prefer `curl --resolve` or container DNS over editing `/etc/hosts`, because editing `/etc/hosts` needs administrator rights and this repository never asks for that.

## 3. Tools by week

Week 01 needs no container runtime, no database. Week 01 uses only the JDK, Maven, Git, curl, bash and the JDK's own diagnostic tools (`jcmd`, `jfr`). Docker, Compose and a database first appear in Week 02.

### 3.1 Tool reference

Each tool lists its purpose, the first week it is needed, and a verification command. All verification commands are to be verified on your Mac.

| Tool | Purpose | First needed | Verification command |
|---|---|---|---|
| Java 21 JDK | Build and run every project; includes `javac`, `jcmd`, `jfr`, `keytool` | Week 01 | `java -version` and `javac -version` (both should report 21.x) |
| Maven 3.9.x | Build, test, dependency resolution | Week 01 | `mvn -v` (shows the Maven version and the Java it will use) |
| Git | Version control, local pipeline exercises | Week 01 | `git --version` |
| curl | Sample requests and scripted assertions | Week 01 | `curl --version` |
| bash 3.2 (system) | Runs all `scripts/*.sh`; scripts avoid bash 4 features | Week 01 | `bash --version` |
| jcmd | Thread dumps, heap and flag inspection of a running JVM | Week 01 | `jcmd -h` |
| jfr | Inspect Java Flight Recorder recordings | Week 01 | `jfr help` |
| Container runtime with Compose support | Runs databases and infrastructure containers; Docker Desktop, or a Compose-compatible runtime you already use | Week 02 | `docker version` and `docker compose version` |
| PostgreSQL (as a container) | Real relational database for locking, isolation, plans | Week 02 | `docker compose -p <project> ps` from the week folder (the exact project name is in that week's `.env.example`) |
| psql (optional host client) | Query the database from the host; optional because `docker compose exec` can run psql inside the container | Week 02 | `psql --version` |
| MongoDB (as a container, replica set) | Document-database comparison variants | Week 03 | `docker compose -p <project> ps` and the health check defined in the week's `compose.yaml` |
| openssl and `keytool` | Generate local self-signed test certificates for the TLS lab | Week 04 | `openssl version` and `keytool -help` |
| grpcurl (optional) | Call the gRPC endpoint from the command line | Week 04 | `grpcurl -version` |
| ArchUnit, Spring Modulith, Testcontainers | Maven test dependencies, not host tools; downloaded by Maven. Testcontainers needs the container runtime | Weeks 06, 07, 03 onward | Resolved by `mvn test` in the week folder |
| Node.js and npm | Run the Angular toolchain | Week 09 | `node -v` and `npm -v` |
| Angular CLI | Build and serve the Angular UIs (also used in Weeks 15 and 24). Required Node version depends on the Angular version, UNVERIFIED until checked against the project's pinned Angular | Week 09 | `npx ng version` from the Angular folder after `npm ci` (to be verified) |
| Kafka (container, KRaft single node) | Event streaming | Week 11 | Container health check in the week's `compose.yaml` |
| RabbitMQ (container) | Queue and exchange messaging | Week 11 | `docker compose -p <project> exec rabbitmq rabbitmq-diagnostics ping` (to be verified) |
| Mailpit (container) | Local email sink so no email leaves the machine | Week 11 | Open the Mailpit UI port from section 2 in a browser |
| Toxiproxy (container) | Inject latency and faults between services | Week 12 | Its control API port from section 2; exact check in the week's runbook |
| Redis (container) | Cache, locks, hit-rate evidence | Week 13 | `docker compose -p <project> exec redis redis-cli ping` (to be verified) |
| Nginx (container) | Reverse proxy, load balancing, HTTP cache | Week 13 | Container health check in the week's `compose.yaml` |
| OpenSearch (optional container) | Search comparison; heavy, optional sequential profile | Week 13 | Defined in the week's optional profile, preflight included |
| Cassandra (optional container) | Regional stock event history variant; heavy, optional sequential profile | Week 14 | Defined in the week's optional profile, preflight included |
| k6 | Bounded, scripted load generation (JMeter is an alternative where a week says so) | Week 15 | `k6 version` |
| kind or k3d, and kubectl | Lightweight local Kubernetes on top of the container runtime | Week 17 | `kind version` or `k3d version`, and `kubectl version --client` |
| Secret scanning (local script; optional dedicated scanner) | Detect dummy secrets in the pipeline exercise | Week 18 | The pipeline script in `week-18`; if you choose an optional scanner, run its own version command |
| Keycloak (container) | OIDC identity provider for the secure platform | Week 19 | Container health check and the realm import described in `week-19/docs/02-SETUP.md` |
| Prometheus, Grafana, OpenTelemetry collector, trace UI (containers) | Metrics, dashboards, traces | Week 20 | Prometheus `curl -s http://127.0.0.1:22002/-/ready` and Grafana `curl -s http://127.0.0.1:22003/api/health` (planned ports, to be verified) |

### 3.2 Tools introduced each week

Cumulative: each row lists only what is new that week.

| Week | New tools needed |
|---|---|
| 01 | None beyond the baseline (JDK, Maven, Git, curl, bash, `jcmd`, `jfr`). No container runtime, no database |
| 02 | Container runtime with Compose, PostgreSQL container |
| 03 | MongoDB replica-set container (comparison variant) |
| 04 | openssl and `keytool` for local TLS; optional grpcurl |
| 05 | None new |
| 06 | None new (ArchUnit is a Maven dependency) |
| 07 | None new (Spring Modulith is a Maven dependency, where compatible) |
| 08 | None new |
| 09 | Node.js, npm, Angular CLI |
| 10 | None new |
| 11 | Kafka and RabbitMQ containers (one at a time), Mailpit |
| 12 | Toxiproxy |
| 13 | Redis, Nginx, optional OpenSearch |
| 14 | Optional Cassandra |
| 15 | k6 |
| 16 | None new |
| 17 | kind or k3d, kubectl |
| 18 | Local pipeline scripts; optional secret scanner; GitHub Actions definition is optional and needs no hosted execution |
| 19 | Keycloak |
| 20 | Prometheus, Grafana, OpenTelemetry collector, trace UI |
| 21 | None new |
| 22 | None new |
| 23 | None new |
| 24 | Combination of earlier tools, run through lightweight profiles |

### 3.3 Maven wrapper

No wrapper scripts or wrapper binaries are fabricated in the repository. Each week folder is built with your installed Maven until you generate the wrapper on the Mac. First check Maven, then generate the wrapper inside the week folder (to be verified):

```bash
mvn -v
```

```bash
cd "week-01"
mvn -N wrapper:wrapper
```

After that, the week's docs show both the `mvn` form and the wrapper form of each command. Run the wrapper generation only once per week folder, and only if the week's setup document asks for it.

## 4. Resource budget

Hard limits for this machine: 16 GB unified memory shared by macOS, the container runtime's virtual machine, your editor, your browser, and every JVM; and a 256 GB SSD.

### 4.1 Memory

Rules:

1. Total container memory: 6-8 GB at most across everything running at once. Prefer less.
2. Run only one heavy lab at a time. Heavy labs are Week 11 (a broker stack), Week 13 (optional OpenSearch), Week 14 (optional Cassandra), Week 17 (kind or k3d), Week 19 (Keycloak), Week 20 (observability stack) and Week 24 (capstone).
3. Leave headroom for macOS. Do not size the container runtime's VM so that macOS itself starts swapping. If macOS reports memory pressure in Activity Monitor, stop the lab.
4. Close the IDE's heavy indexing, extra browser tabs and other applications before a heavy lab.
5. Application JVMs inside labs use explicit heap limits (for example `-Xmx`) set in each week's configuration. Containers use explicit memory limits in `compose.yaml`.
6. Where a week has a lightweight profile, use it first. Week 24 must be run only through its lightweight profile, and its profile's total must be checked against the 8 GB ceiling before starting.

PLANNED per-container memory limits (ESTIMATE). These are caps to configure as Compose limits, not measurements. Actual usage is UNMEASURED until you run `docker stats --no-stream`, and the week's `docs/07-CONFIGURATION.md` is authoritative.

| Component | Planned limit (ESTIMATE) |
|---|---|
| Application JVM (per instance) | 256-512 MB heap plus overhead, as set by the week |
| PostgreSQL | 512 MB |
| MongoDB | 1 GB |
| Redis | 128 MB |
| Nginx | 64 MB |
| Toxiproxy, Mailpit | 64 MB each |
| RabbitMQ | 512 MB |
| Kafka (single node) | 1 GB |
| Keycloak | 1 GB |
| Prometheus | 512 MB |
| Grafana | 256 MB |
| OpenTelemetry collector, trace UI | 128-256 MB each |
| OpenSearch (optional) | 1.5-2 GB |
| Cassandra (optional) | 2 GB |
| kind or k3d node set | 2-3 GB |

Illustrative arithmetic (ESTIMATE, built from the planned limits above, not a measurement): a Week 20 stack of one application, two PostgreSQL instances, Prometheus, Grafana, collector and trace UI adds up to roughly 3 GB of limits, which is inside the 6-8 GB ceiling. A Week 11 stack uses one broker at a time, never Kafka and RabbitMQ together.

To see actual usage once a lab is running (to be verified):

```bash
docker stats --no-stream
```

Do not promise production throughput on this machine. Results from a fanless laptop inform design reasoning; they cannot prove production capacity.

### 4.2 Disk

All figures below are ESTIMATE and are planning allowances only. Measure with the commands shown and adjust.

| Item | Allowance (ESTIMATE) |
|---|---|
| Maven local repository (`~/.m2`) across the programme | A few GB |
| Container images across all weeks if kept | Tens of GB if you keep every image; fewer if you remove images of finished weeks |
| Container volumes (database data) | Small for the synthetic datasets; larger if you choose the optional 100k or 1m record sizes |
| Angular `node_modules` per Angular project (Weeks 09, 15, 24) | Hundreds of MB each |
| JFR recordings, GC logs, heap dumps (Week 01 onward) | A heap dump is on the order of the heap size at the time; delete after analysis |
| Recommended free space on the SSD | Keep a comfortable margin, for example 30 GB or more, before starting a heavy week |

Commands to measure (to be verified):

```bash
df -h "$HOME"
```

```bash
docker system df
```

```bash
du -sh "$HOME/.m2"
```

Optional external storage can hold container images and recordings. Moving the container runtime's storage location depends on which runtime you use; follow that runtime's documentation, and do not move storage in the middle of a lab.

Cleanup rule: remove only what a week created. Use that week's `scripts/stop.sh`, and its guarded `scripts/reset.sh` only when you intend to delete that week's data. Do not use a global prune command, because it can delete containers, images and volumes belonging to unrelated projects.

## 5. Offline-after-download guidance

Everything is designed to run without internet once the initial downloads are done. Be honest about the first run: Maven Central, container registries and the npm registry are needed once.

Planned workflow per week, while online (all commands to be verified):

1. Read the week's `docs/02-SETUP.md` for the exact image list and versions.
2. Resolve Maven dependencies while online, from the week folder:

```bash
cd "week-01"
mvn dependency:go-offline
```

This goal does not always fetch every plugin and test dependency (UNVERIFIED for these projects). The reliable check is a full build that succeeds offline, so also do:

```bash
mvn -o test
```

3. Pull container images while online, using the image names from the week's `compose.yaml` (the exact commands are in `docs/02-SETUP.md`):

```bash
docker compose pull
```

4. For Angular weeks (09, 15, 24), install JavaScript dependencies while online from the Angular folder named in that week's setup document:

```bash
npm ci
```

5. Confirm images are present locally:

```bash
docker image ls
```

6. Later, when offline, use `mvn -o ...` and start the stack without pulling, using the week's `scripts/start.sh`. If a container tries to pull, treat it as a missing pre-download, not as something to work around by changing security settings.

Disclosure of unavoidable external dependencies: initial downloads only. No lab calls an external API at runtime. All payments, emails and SMS are simulated locally (Mailpit or a local sink). Keycloak realm data, certificates and seed data are generated locally and are fictional.

Lock down versions: if the registry changes an image or a dependency between your download and a later week, results may differ. Image tags and dependency versions are pinned in each week and are UNVERIFIED until you confirm them on the Mac. Prefer pinned tags and, if you want stronger reproducibility, record the image digests you actually used in that week's verification results.

## 6. Personal-machine verification order

Generated code is never assumed to work. You verify in the order below, one week at a time. Each week has its own `docs/17-VERIFICATION.md` (commands and a results template). Initial status for every week is GENERATED / NOT EXECUTED until you supply execution evidence.

Order and rules:

1. Week 01 - `docs/17-VERIFICATION.md` in `week-01`: baseline tool check, `bash scripts/test.sh`, then scenarios. Run from the week folder:

```bash
cd "week-01"
bash scripts/test.sh
```

   The tool check covers Java 21, Maven, Git, curl, bash and the JDK diagnostic tools (section 3). Week 01 needs no container runtime and no database. Run the scenarios listed in `docs/17-VERIFICATION.md` only after the tests pass. Record each result in that file's results template.

2. Week 02 - `docs/17-VERIFICATION.md` in `week-02`: first confirm the container runtime and Compose (`docker version`, `docker compose version`), check the planned ports are free, then the baseline checks, tests, scenarios.

3. Continue week by week in numerical order, each time starting with that week's new-tool gate from the table below, then `bash scripts/test.sh`, then the scenarios.

4. Create the marker file `week-NN/.executed` only after every scenario you intend to claim has passed. For Week 01, from the repository root:

```bash
touch "week-01/.executed"
```

   The marker records execution on your machine. It does not mean you have learned the material; use [PROGRESS.md](PROGRESS.md) for that. Do not create the marker for a week where scenarios were skipped, failed, or not run. If you pass only some scenarios, record which ones in `docs/17-VERIFICATION.md` and leave the marker absent.

5. If a week fails, stop at that week, copy the exact error output into your next request for diagnosis, and fix it before moving on. Because weeks have no runtime dependency on each other, you may still choose to continue to a later week, but then record the failed week as NOT EXECUTED.

6. Run only one heavy week's stack at a time; stop each week's stack before starting the next.

New-tool gate per week (the check to run before that week's own verification):

| Order | Week | Verification document | Gate before starting |
|---|---|---|---|
| 1 | 01 | `week-01/docs/17-VERIFICATION.md` | Baseline tools; no containers needed |
| 2 | 02 | `week-02/docs/17-VERIFICATION.md` | Container runtime and Compose; PostgreSQL container starts and reports healthy |
| 3 | 03 | `week-03/docs/17-VERIFICATION.md` | MongoDB replica-set profile starts (only for the comparison variant) |
| 4 | 04 | `week-04/docs/17-VERIFICATION.md` | openssl and `keytool`; optional grpcurl |
| 5 | 05 | `week-05/docs/17-VERIFICATION.md` | Baseline tools only |
| 6 | 06 | `week-06/docs/17-VERIFICATION.md` | Baseline tools; each of the four variants has its own build and run path |
| 7 | 07 | `week-07/docs/17-VERIFICATION.md` | Baseline tools; module-boundary tests |
| 8 | 08 | `week-08/docs/17-VERIFICATION.md` | Container runtime for PostgreSQL |
| 9 | 09 | `week-09/docs/17-VERIFICATION.md` | Node.js, npm, Angular CLI; several service containers, check memory first |
| 10 | 10 | `week-10/docs/17-VERIFICATION.md` | Container runtime; service-owned databases |
| 11 | 11 | `week-11/docs/17-VERIFICATION.md` | Heavy: Kafka profile first, then stop it, then RabbitMQ profile |
| 12 | 12 | `week-12/docs/17-VERIFICATION.md` | Toxiproxy container |
| 13 | 13 | `week-13/docs/17-VERIFICATION.md` | Redis, Nginx, MongoDB; optional OpenSearch only after a memory preflight |
| 14 | 14 | `week-14/docs/17-VERIFICATION.md` | Multiple PostgreSQL nodes; optional Cassandra only after a memory preflight |
| 15 | 15 | `week-15/docs/17-VERIFICATION.md` | k6; Angular toolchain; start with 10, 50, 100 virtual users only |
| 16 | 16 | `week-16/docs/17-VERIFICATION.md` | PostgreSQL and Redis containers |
| 17 | 17 | `week-17/docs/17-VERIFICATION.md` | Heavy: kind or k3d and kubectl; Compose fallback if the laptop cannot run it |
| 18 | 18 | `week-18/docs/17-VERIFICATION.md` | Local pipeline scripts; PostgreSQL migration fixtures |
| 19 | 19 | `week-19/docs/17-VERIFICATION.md` | Heavy: Keycloak container and realm import |
| 20 | 20 | `week-20/docs/17-VERIFICATION.md` | Heavy: Prometheus, Grafana, collector, trace UI; second PostgreSQL for restore |
| 21 | 21 | `week-21/docs/17-VERIFICATION.md` | PostgreSQL; MongoDB for the catalogue migration drill |
| 22 | 22 | `week-22/docs/17-VERIFICATION.md` | PostgreSQL; shared, schema-per-tenant and database-per-tenant variants |
| 23 | 23 | `week-23/docs/17-VERIFICATION.md` | PostgreSQL; flawed and corrected variants |
| 24 | 24 | `week-24/docs/17-VERIFICATION.md` | Heavy: lightweight profile only; check the 8 GB ceiling before starting |

The verification documents for weeks 02-24 exist only after those weeks are generated.

## 7. Troubleshooting basics

All commands in this section are to be verified on your Mac. They are read-only diagnostics or affect only the current shell, unless stated otherwise. None needs `sudo`.

### 7.1 JAVA_HOME confusion

Symptom: `mvn -v` reports a Java version other than 21, or `java -version` and `mvn -v` disagree.

Check what each tool uses:

```bash
java -version
```

```bash
mvn -v
```

```bash
echo "$JAVA_HOME"
```

List installed JDKs and locate the Java 21 home (macOS utility):

```bash
/usr/libexec/java_home -V
```

```bash
/usr/libexec/java_home -v 21
```

To use Java 21 for one command only, without changing your shell profile:

```bash
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn -v
```

Maven prefers `JAVA_HOME` when it is set, which is why a stale value in your shell profile can silently select the wrong JDK. Prefer fixing or unsetting a wrong `JAVA_HOME` over adding more overrides. Do not change system-wide configuration for this.

### 7.2 Port conflicts

Symptom: a service fails to start with "address already in use", or a health check answers from the wrong process.

Find the process that holds a port (replace the number with the conflicting port from section 2):

```bash
lsof -nP -iTCP:20201 -sTCP:LISTEN
```

If the process is a leftover from a previous lab, stop it with that week's `bash scripts/stop.sh`. Only stop processes you started. If another application of yours owns the port, change the port in the week's `.env` (copied from `.env.example`) and update the matching client configuration, as described in the week's `docs/07-CONFIGURATION.md`. Do not kill unknown system processes.

List containers belonging to a Compose project, to find a stray stack (replace the project name):

```bash
docker compose -p <project> ps
```

### 7.3 macOS file-descriptor limits

Symptom: "Too many open files" under connection-heavy or file-heavy labs (Weeks 11, 13, 15), or in load tests.

Inspect the current shell's limit and the system limits:

```bash
ulimit -n
```

```bash
launchctl limit maxfiles
```

Raising the soft limit for the current shell only (it affects only processes started from that shell and is capped by the hard limit; behaviour is UNVERIFIED on your macOS version):

```bash
ulimit -n 10240
```

Start the lab from that same shell. Do not edit system launch daemon configuration for this; if the cap prevents a scenario, reduce the scenario's concurrency instead, and record that choice in the week's verification results.

### 7.4 Thermal throttling and sustained load

The MacBook Air M1 has no fan, so sustained CPU load can reduce clock speed and distort latency and throughput results. Treat all numbers from long runs with that in mind.

Practical steps:

- Run on mains power, on a hard flat surface, not on bedding.
- Let the machine cool between repeated runs. Compare repeated runs rather than trusting one.
- Do not run two heavy labs at once. Close other CPU-heavy applications.
- Keep the Mac awake during a long run (this affects only the command you wrap):

```bash
caffeinate -i bash scripts/test.sh
```

- Check the thermal state and power source (read-only, to be verified):

```bash
pmset -g therm
```

```bash
pmset -g batt
```

If results vary widely between identical runs, record the variation in the week's results template, note possible throttling as a hypothesis (not a conclusion), and rerun after a cooling pause. Never present a laptop number as production capacity.

### 7.5 Container runtime problems

Check that the runtime is up, how much it is using, and how much disk it holds (to be verified):

```bash
docker info
```

```bash
docker stats --no-stream
```

```bash
docker system df
```

Check an image's CPU architecture (labs expect ARM64-compatible images; availability is UNVERIFIED per image until you check):

```bash
docker image inspect --format '{{.Architecture}}' <image>
```

If a container is killed unexpectedly, suspect its memory limit or the runtime VM's total memory. Check recent state:

```bash
docker compose -p <project> ps -a
```

Stop and clean only the week's own project with that week's scripts. Do not run global prune commands, which can remove unrelated containers, images and volumes.

### 7.6 When something fails

1. Re-run the section 3 version checks to rule out a tool mismatch.
2. Read the week's `docs/08-RUNBOOK.md` troubleshooting decision tree.
3. Capture the exact command, working directory and complete error output.
4. Send those, with the week number, as your next request. Do not paste credentials or any non-fictional data.
