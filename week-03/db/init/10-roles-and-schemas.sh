#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (packaged in /docker-entrypoint-initdb.d by the Dockerfile).
#
# It creates the application role and the two schemas:
#   role   pocketbank_app   LOGIN, NOSUPERUSER, password from the environment variable PB_DB_PASSWORD
#   schema pocketbank        application schema                    (owner pocketbank_app)
#   schema pocketbank_test   schema used by the automated tests    (owner pocketbank_app)
# The superuser role pocketbank_admin and the database pocketbank are created by the image itself (POSTGRES_USER, POSTGRES_DB).
# No extension is created here: the server runs WITHOUT shared_preload_libraries, so pg_stat_statements is not available and
# nothing in this project refers to it.
#
# No password literal exists in this file. The password is read with psql's \getenv (psql 15 and later; the postgres:16
# image ships psql 16), so it never appears on a command line, not even inside the container. It is bound with :'name',
# which psql quotes as an SQL literal.
#
# The image's entrypoint SOURCES *.sh files that are not executable (a ZIP or a Windows checkout loses the exec bit), so the
# whole body runs in a subshell: 'set -eu' here must not leak into the entrypoint's own shell. A failing psql makes the
# subshell fail, which makes the entrypoint (set -e) abort the first start loudly instead of continuing half-initialised.
(
  set -eu

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'EOSQL'
\getenv app_password PB_DB_PASSWORD
\if :{?app_password}
\else
  \echo 'PB_DB_PASSWORD is not set in the container environment: refusing to create the application role'
  -- a deliberate error: with ON_ERROR_STOP psql exits non-zero, so the first start fails loudly
  SELECT 1 / 0;
\endif

-- The statement below carries the CLEARTEXT password in its text (psql substitutes :'app_password' on the client side before
-- sending it). Unless the logging below is switched off for this session, that text can be written to the server log
-- (log_statement, log_min_duration_statement, log_min_error_statement when the statement fails). This session runs as the
-- superuser (POSTGRES_USER), so it is allowed to change these settings; they only affect this one psql session, nothing is
-- changed permanently.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';

CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';
-- (no RESET statements: the settings die with this psql session)

CREATE SCHEMA pocketbank AUTHORIZATION pocketbank_app;
CREATE SCHEMA pocketbank_test AUTHORIZATION pocketbank_app;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE pocketbank FROM PUBLIC;
GRANT CONNECT ON DATABASE pocketbank TO pocketbank_app;

-- Least-privilege trade-off: pg_monitor lets scripts/db.sh (which connects as pocketbank_app, not as the superuser) read the
-- query text and wait events of OTHER sessions in pg_stat_activity and pg_locks. The cost is that the application role can
-- then see every session's SQL text on this database. Acceptable for a local laboratory; in production give the monitoring
-- tool its own role and keep the application role without pg_monitor.
GRANT pg_monitor TO pocketbank_app;
EOSQL
)
