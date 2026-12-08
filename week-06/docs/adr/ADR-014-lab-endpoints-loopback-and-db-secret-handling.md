# ADR-014: Lab endpoints behind a flag, loopback only, and a database secret that exists only in the environment

## Status

- Decision status: ACCEPTED for Week 06 (safest default taken; the residual risks below are accepted for a loopback lab and are not acceptable anywhere else).
- Evidence status: GENERATED / NOT EXECUTED. The tests named below are PREDICTED to pass, not run. Compose, the psql 15+ features of the init script (`\getenv`, `\if`), the volume and stdin behaviour and the container login check are unexecuted (check C-10); the password never appearing in argv, URLs or logs is check C-18 (UNVERIFIED); verify on the Mac. Limits: 17 section 8 items 5, 9 and 21 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md).

## Context

### Business context

To teach rollback the lab needs endpoints that are dangerous on purpose: `POST /lab/reset` wipes the ledger and `POST /lab/failure` makes every transfer fail. To teach the persistence swap it needs a real database with a real credential. Both are exactly the things that must never leak into a real environment. The lab therefore has to show the habit of a safe default (off unless asked, local only, no literal secret) even though nobody can attack a laptop port through this demo in any serious way.

### Functional requirements

- `/lab/**` answers 404 `not_found` unless `pocketbank.lab.enabled=true`; the property defaults to `false` in every `application.properties`; `scripts/start.sh` sets it only with `--lab`.
- The application listens on loopback only (`server.address=127.0.0.1`, and a startup check that refuses any non-loopback address, also a missing one).
- The database password is generated per lab, is never written in a source file, a URL, a command line, `env.example`, a document or a log, and reaches an application only through the environment variable `PB_DB_PASSWORD`.
- Startup refuses an unknown `pocketbank.persistence`, layered with `memory`, and `jdbc` with a blank password, with a message that names the property or the variable and never a value.
- The application role is not a superuser and owns only the four variant schemas; the container superuser is used by the image and the init script only.
- Tests need no secret: they use the memory adapter; database tests are skipped without `PB_DB_PASSWORD`.

### Non-functional requirements

- Secure defaults over convenience: when a choice trades safety against speed, the lab takes safety and says what it costs.
- Reproducible: `bash scripts/db-up.sh` is idempotent.

### Constraints

- No authentication exists anywhere in the API (17 section 8 item 5): nobody who can reach 127.0.0.1 is stopped from moving money between the two fixture accounts.
- One PostgreSQL instance hosts four schemas, not four databases (item 9): a mistake in one variant's SQL or `currentSchema` could touch another's data.
- Docker, PostgreSQL and the Mac scripts were not run by the generator (17 section 8 item 21).

## Options considered

### Lab endpoints

| Option | Viable? | Assessment |
|---|---|---|
| A. Property flag (`pocketbank.lab.enabled`, default false), controller present only when true, a guard controller that answers 404 for the whole `/lab` family when false, loopback bind (chosen) | Yes | Safe default, one switch, the 404 does not reveal that the family exists. No authentication when it is on. |
| B. A Spring profile `lab` | Yes | Equivalent in effect; a profile is a coarser switch and easier to leave on by accident in a shared environment. |
| C. A bearer token on `/lab/**` | Yes | Stronger, and the right hardening if the lab is ever shared. Needs a secret to generate, store and send, and the rest of the API has no authentication to be consistent with. Not adopted (item 5). |
| D. A separate management port bound to loopback | Yes | Keeps lab traffic off the API port. One more port to explain and test; the application already binds loopback only. |
| E. No lab endpoints (SQL scripts and restarts instead) | Yes | Safest, and it makes `AFTER_DEBIT` rollback impossible to demonstrate on a running jar (ADR-011). |

### Database secret

| Option | Safety | Assessment |
|---|---|---|
| A. Random password per lab, stored in `.run/db-password` (mode 600, directory 700, git-ignored), handed to Compose and to the JVM through the ENVIRONMENT only (chosen; fixed by the brief) | Good for a local lab | No literal in any committed file; never on a command line. The environment of a container and of a process is not secret storage: `docker inspect` on this machine shows it, and same-user tooling can read a process environment. |
| B. A secret file mounted into the container (Docker secrets or `*_FILE` variables) and read with Spring configtree | Better than A on the `docker inspect` axis | Not adopted here: more Compose and Boot configuration that the generator could not verify (Boot 4 configtree behaviour UNVERIFIED), and an application change in four variants. The recommended hardening for anything shared. |
| C. A secret manager (Vault, a cloud service) | Best | Out of scope for a laptop lab (see the cloud mapping document). |
| D. A password in `application.properties` or `.env` committed to git | Poor | Rejected: a secret in a repository stays there. |
| E. The password as a command-line argument (`--spring.datasource.password=...`) | Poor | Rejected: visible in the process list and shell history. |
| F. `POSTGRES_HOST_AUTH_METHOD=trust` (no password) | Poor | Rejected: it removes the security control to make the demo easier. |

Safest default among the options that were verifiable and fit the brief: A, with B documented as the next step.

## Decision

Lab endpoints, option A; database secret, option A.

### Lab gating and bind address

- `LabController` (`@RequestMapping("/lab")`, `@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")`) exists only in lab mode: `POST /lab/reset` (restores `ACC-A` and `ACC-B` to 100000, deletes transfers, ledger entries and stored keys, restarts the sequence at 1, disarms the failure point), `POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT` (400 `invalid_request` for another value, leaving the point unchanged), `GET /lab/info` (`variant`, `persistence`, `transactionPlacement`, `failureAt`, `labEnabled`).
- Layered, hexagonal and onion also have a `LabDisabledController` (`@ConditionalOnProperty(havingValue = "false", matchIfMissing = true)`, `@RequestMapping("/lab/**")`, any method) that throws `not_found`, so the answer is 404 and never 405 and does not depend on how Spring resolves an unmapped method on a path family. Clean has no guard class: with lab mode off nothing is mapped under `/lab` and the framework's own 404 is turned into the contract body by `ApiExceptionHandler`. That is a small implementation difference with the same intended result; scenario S06-11 checks the result for clean, hexagonal and onion (not for layered, which cannot start without a database).
- `server.address=127.0.0.1` is in every `application.properties` and `scripts/start.sh` also passes `--server.address=127.0.0.1`. `StartupChecks` refuses a non-loopback or missing address (accepted: `127.x.x.x`, `localhost`, `::1`).
- Where the lab code lives is itself a finding: layered in `web`, clean in `framework.config`, hexagonal in `bootstrap` (a driving adapter in the composition root), onion in `infrastructure.web` with `application.LabApplicationService` and `LabInfo` in the application ring. The placement text of `/lab/info` is part of the contract (ADR-007, ADR-010).

### Startup refusals (`StartupChecks`)

| Variant | Class | Refuses |
|---|---|---|
| layered | `service.StartupChecks` (static `check(UnaryOperator<String>)`, runs once before the schema initializer) | missing or unknown `pocketbank.persistence`; `memory` (the declarative `@Transactional` layer is tied to the JDBC transaction manager, ADR-003); a blank `spring.datasource.password`; a non-loopback `server.address` |
| clean | `framework.config.StartupChecks.check(persistence, password, address)` | a value other than `memory` or `jdbc`; `jdbc` without a password; a non-loopback address |
| hexagonal | `bootstrap.StartupChecks` | the same three as clean |
| onion | `infrastructure.config.StartupChecks` (ordered before bean creation with `@DependsOn`, review fix, 17 section 8 item 24) | the same three as clean |

Messages name `pocketbank.persistence` or `PB_DB_PASSWORD` and never a value (`aRefusalMessageNeverContainsTheConfiguredPassword`, `theRefusalMessageNeverContainsThePassword`).

### The secret, step by step

1. `bash scripts/db-up.sh` (umask 077) creates `.run/` (mode 700) and, only if absent, `.run/db-password` (application role `pocketbank_app`) and `.run/db-admin-password` (container superuser `pocketbank_admin`): 48 hexadecimal characters each, from `openssl rand -hex 24` or else `od` on `/dev/urandom`, mode 600. `.run/` and `.env` are in `.gitignore`.
2. The script exports `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` into its own environment and starts Compose. `compose.yaml` uses the required form `${PB_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}`, so Compose refuses to start without a generated value and no default literal can ever be committed. The database port is published as `127.0.0.1:20605` only.
3. `db/init/10-roles-and-schemas.sh` runs once on an empty volume inside the container. It reads the application password with psql's `\getenv` (never on a command line), binds it with `:'app_password'`, and switches statement logging off for that session (`log_statement`, `log_min_duration_statement`, `log_min_error_statement`) before `CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD ...`. It creates `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion` owned by that role, runs `REVOKE ALL ON DATABASE pocketbank FROM PUBLIC` and grants `CONNECT` to the role only. The body runs in a subshell so that a failing psql aborts the first start loudly.
4. The readiness check proves the application role can log in over a non-loopback container address (so `pg_hba` asks for the password) and sees four schemas; it runs `sh -c` INSIDE the container and sets `PGPASSWORD` there from the container's own variable, so no password is on a host command line.
5. `bash scripts/start.sh --variant V --persistence jdbc` reads `.run/db-password`, checks its format (`^[A-Za-z0-9._-]{16,128}$`), and exports `PB_DB_PASSWORD` only inside the subshell that `exec`s the JVM. The application reads it as `spring.datasource.password=${PB_DB_PASSWORD:}`; the URL (`jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_<variant>`) and the user (`pocketbank_app`) are not secrets. A blank value is refused at startup.
6. `env.example` contains `PB_HEAP` only, and the scripts ignore `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` if someone adds them to a `.env` file.

### Worked examples

1. Lab off by default. `bash scripts/start.sh --variant clean` then `POST /lab/reset` answers 404 `{"status":404,"error":"not_found",...}`; the API and `/actuator/health` work. With `--lab` the same call answers 200 `{"status":"reset","accounts":2}`. Scenario S06-11 asserts the first half for clean, hexagonal and onion.
2. A refused start. `--pocketbank.persistence=jdbc` without `PB_DB_PASSWORD` stops the JVM with "pocketbank.persistence=jdbc needs the database password in the environment variable PB_DB_PASSWORD" (clean wording); the output names the variable, not a value. Layered with `--persistence memory` stops with a message that cites ADR-003 (S06-06 and S06-11, check C-16).
3. A lost volume. Deleting `.run/` by hand but keeping the Compose volume leaves the old role password in the database and generates a new one on the next `db-up.sh`; the login check fails with a message that tells the remedy: `bash scripts/db-down.sh --volumes`, then `bash scripts/db-up.sh`.

## Rejected alternatives and reasons

- Lab: B coarser, C needs a token and an auth story the lab does not have, D one more port, E removes the rollback demonstration.
- Secret: B is the better hardening but unverified here; C is out of scope; D, E and F weaken a control to make the lab easier and are not taken.

## Consequences

### Positive

- A real credential flows through the same path as in production-like setups (generated, environment, least-privilege role) without a single literal in the repository.
- The failure modes of misconfiguration are loud and early, and are exercised by plain tests (`StartupChecksPlainTest` in layered, clean and hexagonal, `StartupChecksTest` in onion) without a Spring context.
- The role owns only four schemas and cannot create roles or databases; `PUBLIC` cannot connect.

### Negative

- Anyone who can run `docker inspect pocketbank-w06-db` on the machine can read both passwords; a process environment is readable by same-user tools. Acceptable for a laptop lab, wrong for production (use B or C).
- With lab mode on, there is no token: anyone who can send a request to the loopback port can wipe the ledger or arm a failure (17 section 8 item 5). `POST /lab/reset` is a browser "simple request" (no body, no custom header), so a web page that the developer opens could send it blindly to `http://127.0.0.1:<port>/lab/reset`; `POST /transfers` is protected from that by its JSON content type and custom `Idempotency-Key` header, which force a preflight that this application does not answer. DNS rebinding is not defended either (the Host header is not checked). UNVERIFIED browser behaviour; reported as a risk, not fixed.
- One database, four schemas (item 9): the isolation between variants is by `currentSchema` and by ownership, not by separate databases.
- `postgres:16` is a tag, not a digest; pin the digest on the Mac after verifying the image (comment in `compose.yaml`).
- The init script relies on psql 15+ features and runs only on a first start (item 21).
- `docker compose` command lines never carry the password, but `docker compose config` would print the substituted environment: do not run it with the variables exported and paste the output.

## Risks and failure modes

- Lab mode left on and the port exposed by a tunnel or a changed `server.address`: `StartupChecks` refuses a non-loopback address, but a port forward on the developer's machine bypasses it.
- A password in a log: Boot does not log `spring.datasource.password`; `/actuator/health` shows no details (`show-details=never`); an exception that carries a JDBC URL would show the URL, which has no password. UNVERIFIED (C-18).
- `.run/` committed by mistake: it is in `.gitignore`; `git status` is the check.
- The guard controller is missing from clean, so a future Spring version that answers 405 for an unmapped method on a mapped family would not apply (nothing is mapped under `/lab` when the flag is off); the behaviour is checked by S06-11.
- A leftover armed failure after a lab session: `POST /lab/reset` and the contract suite's `@AfterEach` disarm it.

## Operational burden

Start the database before the layered variant and the jdbc scenarios (`bash scripts/db-up.sh`), stop it with `bash scripts/db-down.sh` (add `--volumes` to drop all lab data). Keep `.run/` private. Rotate by `db-down.sh --volumes`, deleting `.run/db-password` and `.run/db-admin-password`, and `db-up.sh` again. No other operation.

## Reversibility

HIGH for the lab endpoints (delete the controllers and the flag; the contract suite then loses its reset and rollback tests). MEDIUM for the secret path: moving to mounted secret files changes `compose.yaml`, `start.sh` and the property source in four variants.

## Evidence and verification

- Tests (PREDICTED to pass, not run): layered `StartupChecksPlainTest` (`memoryPersistenceIsRefusedWithAClearMessage`, `aBlankOrMissingPasswordIsRefusedAndTheMessageNamesTheEnvironmentVariable`, `aRefusalMessageNeverContainsTheConfiguredPassword`, `nonLoopbackOrMissingAddressesAreRefused`), `PocketBankPropertiesPlainTest`; clean `StartupChecksPlainTest` (`jdbcPersistenceWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue`, `onlyLoopbackAddressesAreAccepted`); hexagonal `StartupChecksPlainTest` (`theRefusalMessageNeverContainsThePassword`); onion `StartupChecksTest` (`jdbcWithoutAPasswordIsRefusedAndTheMessageNamesTheVariableNotAValue`); contract suite `labInfoDescribesTheVariantAndFollowsTheFailureSetting`, `labResetRestoresFixtureAndRestartsTheSequence`, `failureEndpointRejectsAnUnknownValue`.
- Scenarios: S06-11 (40 assertions: startup refusal, lab gating for clean, hexagonal and onion, loopback listener), S06-06 (layered refuses `memory`).
- Checks: C-10 (PostgreSQL 16 via Compose, role and four schemas), C-16 (layered refuses `memory`), C-18 (the password only in the environment and `.run/db-password`, never in argv, URLs or logs).

## Migration trigger

Reconsider if: the lab is ever shared, run in CI or reachable from another host (add a token on `/lab/**` or remove the endpoints, and move the secret to mounted files or a secret manager); an image digest is verified (pin it); the init script fails on a psql older than 15 (use a plain SQL file with a role created by the entrypoint); a real authentication scheme is added to the API (reuse it for the lab).

## Links

- [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../02-SETUP.md](../02-SETUP.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Source: [compose.yaml](../../compose.yaml), [db init script](../../db/init/10-roles-and-schemas.sh), [db-up.sh](../../scripts/db-up.sh), [start.sh](../../scripts/start.sh), [env.example](../../env.example), [layered LabController](../../variants/layered/src/main/java/com/senior/pocketbank/web/LabController.java), [layered LabDisabledController](../../variants/layered/src/main/java/com/senior/pocketbank/web/LabDisabledController.java), [layered StartupChecks](../../variants/layered/src/main/java/com/senior/pocketbank/service/StartupChecks.java), [clean StartupChecks](../../variants/clean/src/main/java/com/senior/pocketbank/framework/config/StartupChecks.java), [scenario S06-11](../../scenarios/S06-11.sh)
- Known limitations: [17 section 8 item 5](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md)
