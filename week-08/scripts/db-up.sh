#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project (127.0.0.1:20805) and waits until it is healthy. Idempotent.
#
# Usage (from week-08):  bash scripts/db-up.sh
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-password (the application role coinledger_app) and .run/db-admin-password (the container superuser
#      coinledger_admin): 48 hex characters each (openssl rand -hex 24, else od on /dev/urandom), mode 600, ONLY when they do not
#      exist yet; they are reused until the files are deleted
#   3. hands both to Compose through the ENVIRONMENT only (CL_DB_PASSWORD, CL_DB_ADMIN_PASSWORD; never a command line, never printed)
#   4. docker compose -p coinledger-w08 -f compose.yaml up -d
#   5. waits at most 90 seconds for the container health check, then proves that the application role can log in with its password
#      and that the schema coinledger exists and is owned by it (psql INSIDE the container against the compose service name 'db', a
#      non-loopback address, so pg_hba asks for the password; the password is set inside the container from its own environment,
#      nothing secret is on any command line)
# It refuses to start when 127.0.0.1:20805 is already used by something that is not this project's container.
#
# SECURITY: the container environment (and therefore 'docker inspect coinledger-w08-db') shows both passwords to anyone who can run
# docker on this machine; treat .run/ as sensitive. That is acceptable for a local laboratory and wrong for production (known defect 17).
# The init script db/init/10-roles-and-schemas.sh only runs on the FIRST start with an empty volume: if you delete .run/ by hand but keep
# the volume, the new passwords will not match and the login check fails. Remedy: bash scripts/db-down.sh --volumes, then db-up again.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac
[ "$#" -le 1 ] || die "no arguments are accepted"

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"
mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true

ensure_secret_file "$DB_ADMIN_PASSWORD_FILE"
ensure_secret_file "$DB_PASSWORD_FILE"

if [ "$(db_container_running)" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d"
dc up -d >/dev/null || die "docker compose up failed (see the message above; is Docker running?)"

# wait_healthy <seconds>: returns when the container health check reports healthy; dies when it stops or never gets healthy.
wait_healthy() {
  local limit="$1" i=0 h=""
  while [ "$i" -lt "$limit" ]; do
    h="$(docker inspect --format '{{.State.Health.Status}}' "$DB_CONTAINER" 2>/dev/null || true)"
    if [ "$h" = "healthy" ]; then return 0; fi
    if [ "$(db_container_running)" = "false" ]; then
      docker logs --tail 20 "$DB_CONTAINER" >&2 || true
      die "the container $DB_CONTAINER stopped during start-up (log above)"
    fi
    i=$((i + 1))
    sleep 1
  done
  docker logs --tail 20 "$DB_CONTAINER" >&2 || true
  die "the container $DB_CONTAINER did not become healthy within $limit seconds (last status: ${h:-none})"
}
wait_healthy 90

# login_check: the application role logs in over a non-loopback address and sees its own schema. The SQL goes through standard
# input; PGPASSWORD is set inside the container from the container's own CL_DB_PASSWORD, for that one psql process only.
# Returns 0 only when exactly one schema named coinledger owned by coinledger_app exists.
login_check() {
  local n
  n="$(printf '%s\n' "SELECT count(*) FROM pg_namespace n JOIN pg_roles r ON r.oid = n.nspowner WHERE n.nspname = 'coinledger' AND r.rolname = 'coinledger_app';" \
    | dc exec -T db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h db -U coinledger_app -d coinledger -At -v ON_ERROR_STOP=1 -f -' 2>/dev/null)" || return 1
  [ "$n" = "1" ]
}
if ! bounded 30 login_check; then
  die "the database is healthy but the application role could not log in with .run/db-password, or the schema coinledger is missing, or the check timed out. Either db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/db-down.sh --volumes, then bash scripts/db-up.sh."
fi
log "database ready: 127.0.0.1:$DB_PORT database coinledger (container $DB_CONTAINER, role coinledger_app, schema coinledger; secrets in .run/, never printed)"
