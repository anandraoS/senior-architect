# ADR-015: Randomly generated credentials kept in `.run/` and passed only through the environment

## Status

- Decision status: ACCEPTED for Week 03 as a local-laboratory control. The safest option (file-based container secrets) is described below and is the recommended next step; the exposure through `docker inspect` and `ps eww` is a documented, accepted residual risk (17 section 8 item 62, OPEN).
- Evidence status: GENERATED / NOT EXECUTED. The scripts, the init script (`psql \getenv`), the Mongo keyfile start-up and the exposure on macOS were never run (checks C-03, C-09, C-13, C-17, C-19; items 7, 39, 43, 61).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md), [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md), [ADR-014](ADR-014-loopback-token-admin-and-lab-endpoints.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

A bank laboratory with a hard-coded database password in a repository teaches the wrong habit, and a student who copies the project to a laptop with other services should not leave a guessable administrator password on a database port. The project needs credentials that exist only on the machine that runs it, are different for every installation, and never appear in a file that can be committed, in a log, or on a command line.

### Functional requirements

- Credentials to create: PostgreSQL superuser `pocketbank_admin` (password `PB_DB_ADMIN_PASSWORD`), application role `pocketbank_app` (`PB_DB_PASSWORD`), MongoDB root user `pb_mongo_admin` (`PB_MONGO_ROOT_PASSWORD`), the replica-set keyfile content (`PB_MONGO_KEYFILE_CONTENT`) and the admin token (`PB_ADMIN_TOKEN`).
- Generation: `scripts/db-up.sh` writes `.run/db-admin-password`, `.run/db-app-password` (32 random letters and digits from `/dev/urandom`) and, with `--mongo`, `.run/mongo-root-password` (32) and `.run/mongo-keyfile-content` (64 base64 characters from `openssl rand -base64 48`, or 64 letters and digits without openssl), each mode 600 (`umask 077`), only when missing. `scripts/start.sh` writes a NEW `.run/admin-token` (48 hex characters) on every start.
- Transport: environment variables only. `compose.yaml` refuses to start without them (the `:?` form), so no literal default can be committed. The application reads `${PB_DB_PASSWORD:}`, `${PB_ADMIN_TOKEN:}` and `PB_MONGO_ROOT_PASSWORD`; `curl` receives the admin token through `-K -` standard input.
- No secret in `env.example` (the scripts ignore secret variables found in `.env`), in logs, in error messages or in `PocketBankProperties.toString`.

### Non-functional requirements

- The application role is a non-superuser that owns the two schemas; nobody else may connect to the database (`REVOKE ALL ON DATABASE pocketbank FROM PUBLIC`).
- No password on any command line, host or container: the init script reads the password with `psql`'s `\getenv`, and `dc_exec_psql` runs `sh -c` INSIDE the container and sets `PGPASSWORD` from the container's own variable for that one process.
- Statement logging is switched off for the session that runs `CREATE ROLE ... PASSWORD` (`log_statement`, `log_min_duration_statement`, `log_min_error_statement`) so the cleartext is not written to the server log (17 section 8 item 7).

### Constraints

- Passwords persist across starts and are removed only by `bash scripts/reset.sh --yes`; the PostgreSQL volume was initialised with them, so deleting `.run/` by hand while keeping the volume makes the login check in `db-up.sh` fail. The brief's phrase "per run" therefore means "per installation of `.run/`" for the database and Mongo secrets and "per application start" for the admin token.
- The image's default `pg_hba.conf` trusts the unix socket and loopback inside the container, so a login check must go through the Compose service name (`-h db`) to verify the password (17 section 8 item 39, FIXED by reading, UNVERIFIED).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Random secrets in `.run/` (mode 600), exported as environment variables to Compose and the JVM (chosen) | Yes | Simple, portable to the Mac, never in git, no secret on a command line. The container and process environments expose the values to the same OS user (`docker inspect`, `ps eww`). |
| B. File-based secrets: Compose `secrets:` and the images' `*_FILE` variables (`POSTGRES_PASSWORD_FILE`, `MONGO_INITDB_ROOT_PASSWORD_FILE`), the JVM reading a file | Yes | The SAFEST of the practical options: secrets are mounted as files under `/run/secrets` and do not appear in `docker inspect` environment output; heap dumps of the JVM no longer carry them in environment variables if the app reads a file. More plumbing: the init script, `dc_exec_psql`, Spring property sources and the Mongo keyfile start-up must all change; UNVERIFIED on the Mac. |
| C. A fixed development password in a committed file | No | Violates the no-secrets rule; every installation shares one password. |
| D. `trust` authentication or no password on loopback | No | Anything on the machine, including a browser-originated request path to a database port, could connect; removes the control instead of managing it. |
| E. A secret manager (Vault, a cloud secret store) | Yes | The production answer; outside a laptop lab (CLOUD_EQUIVALENCE, secrets entry). |
| F. Prompt for the password at start | Yes | Interactive; breaks scripted scenarios and tests. |

Selection criteria, in order: (1) no secret in a committed file or on a command line, (2) works unchanged on the Mac with the tools already needed, (3) different on every installation, (4) honesty about the residual exposure. If the strongest available protection were required, option B is the safest default and should be adopted before this lab is ever used for anything but local learning; it is not adopted here because it changes the init script, the helper, the application's property sources and the Mongo start-up at once, and none of that could be verified in this generation environment.

## Decision

Option A, with the exposure stated. `scripts/lib.sh` provides `load_db_passwords` (exports `PB_DB_ADMIN_PASSWORD` and `PB_DB_PASSWORD` for Compose; never exports `PGPASSWORD` on the host), `dc` (every Compose call is scoped with `-p pocketbank-w03`; it supplies a non-secret placeholder for the two Mongo variables when no real value exists because Compose interpolates inactive profiles, item 61), and `dc_exec_psql` (see above). [db/init/10-roles-and-schemas.sh](../../db/init/10-roles-and-schemas.sh) refuses to create the role when `PB_DB_PASSWORD` is empty (a deliberate `SELECT 1 / 0` with `ON_ERROR_STOP`), disables statement logging for its session, creates `pocketbank_app` (`LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE`), the two schemas, revokes public connect and grants `pg_monitor` to the application role (so `scripts/db.sh` can read other sessions' statements; the cost is that the application role can see every session's SQL on this database, acceptable for a lab). The Mongo container writes the keyfile content to `/tmp/keyfile` inside the container, `chmod 400`, `chown mongodb:mongodb`; the health check authenticates from JavaScript with `process.env.MONGO_INITDB_ROOT_PASSWORD` (UNVERIFIED that mongosh exposes `process.env`, item 43). `MongoConfig` builds the credential from the user in the URI and the password from `PB_MONGO_ROOT_PASSWORD`, so the URI never carries a password. `.gitignore` excludes `.run/`, `.env`, `*.hprof`, `*.jfr` and `*.log`. `start.sh` scrubs inherited `POCKETBANK_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` variables before applying flags and prints only their names.

## Rejected alternatives and reasons

- C, D: unacceptable.
- E: out of scope for a laptop, mapped in [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md).
- F: breaks automation.
- B: not rejected on merit; it is the recommended hardening (see Migration trigger) and is deferred only because it cannot be verified here.

## Consequences

### Positive

- No credential exists in the repository, in `env.example`, or in the Compose file; every installation has its own.
- No password or token on any command line (host or container), none in `PocketBankProperties.toString`, none in an error body (`AdminApiTest.theWrongTokenIsNeverEchoedInTheErrorBody`).
- A new admin token for every start limits the lifetime of a leaked token.

### Negative

- Exposure on the same machine (item 62, OPEN): anyone who can run `docker inspect pocketbank-w03-db` or `-mongo` reads the container environment (the database passwords, the Mongo password, the keyfile content); anyone who can read the JVM's environment (`ps eww` on macOS, a heap dump, a JFR recording with environment events) reads `PB_DB_PASSWORD`, `PB_ADMIN_TOKEN` and `PB_MONGO_ROOT_PASSWORD`. `start.sh --jfr` switches the `jdk.InitialEnvironmentVariable` event off (UNVERIFIED syntax) but heap dumps and `ps eww` still show it. The 32-character alphanumeric passwords (about 190 bits) are not the weakness; the environment is.
- `.run/` is sensitive: mode 600 protects against other OS users, not against the same user or a backup tool that copies the folder.
- A stale `.run/` and a surviving volume fail the login check (remedy `reset.sh --yes`, which refuses to delete `.run/` if `docker compose down -v` fails, item 8); a failed first start leaves a half-initialised volume.
- `pg_monitor` for the application role and root credentials for the Mongo application user (item 17) are least-privilege shortcuts.
- Persistent database passwords (until reset) mean a leaked password stays valid across starts; only the admin token rotates per start.

## Risks and failure modes

- `docker compose config` or a support request that prints the resolved Compose model shows the interpolated secrets: never paste it.
- A script that echoes a variable with `set -x` would print a secret; the scripts do not enable it, and the review rule is that no script prints a secret value.
- The placeholder used for inactive Mongo variables is non-secret by construction but must never be used to start the mongo profile (`db-up.sh --mongo` generates real values first).
- `mongosh` or `psql` helper changes on the Mac that move a password back onto a command line: review `lib.sh` and `db/mongo/` first.

## Operational burden

Low: nothing to remember (files in `.run/`, never printed). Rotation is `bash scripts/reset.sh --yes` followed by a start; it destroys the data, which is acceptable for a lab.

## Reversibility

HIGH. Moving to option B changes the transport of the same five values, not the roles or the schemas.

## Evidence

- Tests: [AdminApiTest](../../src/test/java/com/senior/pocketbank/AdminApiTest.java) `theWrongTokenIsNeverEchoedInTheErrorBody`; [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java) `errorBodiesNeverContainDatabaseOrJavaInternals`; [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) `theApplicationRoleIsNotASuperuser`; `AbstractPocketBankTest.TOKEN` is generated per JVM and never written; `DbTestSupport` takes the password from `PB_DB_PASSWORD` and never prints it. PREDICTED to pass, not run.
- Scripts: `db-up.sh` (`ensure_secret_file`, mode 600, login check), `start.sh` (token generation, environment assembled in a subshell that `exec`s java), `reset.sh --yes` (explicit and destructive).
- Pending checks: C-03 (init script), C-09 (`docker compose exec` psql from the container environment), C-13, C-17 (exposure through `ps eww` and `docker inspect` on macOS), C-19 (relaxed binding).

## Migration trigger

Adopt option B (Compose `secrets:`, `POSTGRES_PASSWORD_FILE`, `MONGO_INITDB_ROOT_PASSWORD_FILE`, an application property source that reads a file) when: the lab runs on a shared or managed machine; a heap dump or recording may leave the machine; or check C-17 shows the exposure on the Mac is wider than assumed. Adopt a secret manager (option E) for any shared or production deployment, with a separate migration role and a monitoring role instead of `pg_monitor` on the application role.

## Links

- [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (secrets entry), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-22)
- [../02-SETUP.md](../02-SETUP.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 7](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 39](../17-VERIFICATION.md), [item 43](../17-VERIFICATION.md), [item 61](../17-VERIFICATION.md), [item 62](../17-VERIFICATION.md)
