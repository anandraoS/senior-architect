#!/usr/bin/env bash
# 10-roles-and-schemas.sh - runs INSIDE the postgres container, once, on the first start with an empty data volume
# (packaged in /docker-entrypoint-initdb.d by the Dockerfile).
#
# It creates the application role and the four schemas, one per architecture variant:
#   role   pocketbank_app   LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE, password from the environment variable PB_DB_PASSWORD
#   schema pb_layered, pb_clean, pb_hexagonal, pb_onion     each owned by pocketbank_app
# The superuser role pocketbank_admin and the database pocketbank are created by the image itself (POSTGRES_USER, POSTGRES_DB).
# The variants create their TABLES themselves at startup (db/schema.sql through their own SchemaInitializer), inside the schema
# selected by the JDBC URL parameter currentSchema; this script only makes the schemas and the role.
#
# No password literal exists in this file. The password is read with psql's \getenv (psql 15 and later; the postgres:16 image ships
# psql 16), so it never appears on a command line, not even inside the container. It is bound with :'name', which psql quotes as an
# SQL literal. The statement that carries it is protected from statement logging (see below).
#
# The image's entrypoint SOURCES *.sh files that are not executable (a ZIP or a Windows checkout loses the exec bit), so the whole
# body runs in a subshell: 'set -eu' here must not leak into the entrypoint's own shell. A failing psql makes the subshell fail, which
# makes the entrypoint (set -e) abort the first start loudly instead of continuing half-initialised.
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
-- superuser (POSTGRES_USER), so it is allowed to change these settings; they only affect this one psql session.
SET log_statement = 'none';
SET log_min_duration_statement = -1;
SET log_min_error_statement = 'panic';

-- Not a superuser, cannot create databases or roles: the application can only work inside what it owns.
CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';

-- One schema per variant, owned by the application role (the owner may create the variant's tables in it).
CREATE SCHEMA pb_layered AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_clean AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_hexagonal AUTHORIZATION pocketbank_app;
CREATE SCHEMA pb_onion AUTHORIZATION pocketbank_app;

-- Nobody but the application role (and the superuser) may even connect to the database.
REVOKE ALL ON DATABASE pocketbank FROM PUBLIC;
GRANT CONNECT ON DATABASE pocketbank TO pocketbank_app;
EOSQL
)
