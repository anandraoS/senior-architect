#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project and waits until it is healthy. Idempotent.
#
# Usage (from week-02):  bash scripts/db-up.sh
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-admin-password and .run/db-app-password (32 random letters and digits, mode 600) ONLY when they
#      do not exist yet; they are reused until 'bash scripts/reset.sh --yes'
#   3. exports PHONERUSH_DB_ADMIN_PASSWORD and PHONERUSH_DB_PASSWORD for compose (environment only, never a command line)
#   4. docker compose -p phonerush-w02 -f compose.yaml up -d db
#   5. waits at most 90 seconds for the container health check, then proves the application role can log in over TCP
# It fails clearly when port 20202 is already used by something that is not this project's database container.
#
# SECURITY: the container environment (and therefore 'docker inspect phonerush-w02-db') shows both passwords to anyone who can run
# docker on this machine. Treat .run/ as sensitive. The init script only runs on the FIRST start with an empty volume: if you
# delete .run/ by hand but keep the volume, the new passwords will not match and step 5 fails - use reset.sh --yes instead.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,16p' "$0"; exit 0 ;;
  *) sed -n '2,16p' "$0" >&2; die "unknown option: $1" ;;
esac

need_docker
mkdir -p "$RUN_DIR"

# random_secret: 32 letters and digits. 'head' closes the pipe early, which kills 'tr' with SIGPIPE; under 'pipefail' that
# would abort the script, so the pipeline runs in a subshell with pipefail switched off.
random_secret() {
  ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 32 )
}

ensure_secret_file() { # file
  local f="$1" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  s="$(random_secret)"
  [ "${#s}" -eq 32 ] || die "could not generate a random password (got ${#s} characters)"
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}
ensure_secret_file "$RUN_DIR/db-admin-password"
ensure_secret_file "$RUN_DIR/db-app-password"
load_db_passwords

RUNNING="$(db_container_running)"
if [ "$RUNNING" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d db"
dc up -d db >/dev/null || die "docker compose up failed (see the message above; is Docker Desktop running?)"

i=0
HEALTH=""
while [ "$i" -lt 90 ]; do
  HEALTH="$(docker inspect --format '{{.State.Health.Status}}' "$DB_CONTAINER" 2>/dev/null || true)"
  if [ "$HEALTH" = "healthy" ]; then break; fi
  if [ "$(db_container_running)" = "false" ]; then
    docker logs --tail 20 "$DB_CONTAINER" >&2 || true
    die "the database container stopped during start-up (log above)"
  fi
  i=$((i + 1))
  sleep 1
done
if [ "$HEALTH" != "healthy" ]; then
  docker logs --tail 20 "$DB_CONTAINER" >&2 || true
  die "the database did not become healthy within 90 seconds (last status: ${HEALTH:-none})"
fi

# Login check over TCP (-h 127.0.0.1 inside the container): the image's default pg_hba trusts the unix socket, but TCP uses SCRAM.
# It runs in the background and is abandoned after 30 seconds, so a hung 'docker compose exec' cannot block this script for ever.
# (The password is set inside the container by the sh -c wrapper in lib.sh; nothing secret is on a command line.)
login_check() {
  local pid i=0
  ( dc_exec_psql -q -At -c 'SELECT 1' >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge 30 ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}
if ! login_check; then
  die "the database is healthy but the application role could not log in with .run/db-app-password (or the check timed out). Either the init script db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/reset.sh --yes, then start again."
fi
log "database ready: 127.0.0.1:$DB_PORT database phonerush (container $DB_CONTAINER, schemas phonerush, baseline, phonerush_test)"
