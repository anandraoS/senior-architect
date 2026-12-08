#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project (and, with --mongo, the MongoDB 7 replica-set container) and
# waits until it is healthy. Idempotent.
#
# Usage (from week-03):  bash scripts/db-up.sh [--mongo]
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-admin-password and .run/db-app-password (32 random letters and digits, mode 600) ONLY when they
#      do not exist yet; they are reused until 'bash scripts/reset.sh --yes'
#   3. exports PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD for compose (environment only, never a command line)
#   4. docker compose -p pocketbank-w03 -f compose.yaml up -d db
#   5. waits at most 90 seconds for the container health check, then proves the application role can log in with its password
#      (psql to the compose service name 'db' inside the container: a non-loopback address, so pg_hba does not trust it)
#   --mongo (UNVERIFIED, checks C-13 and C-14): additionally
#   6. generates .run/mongo-root-password (32 letters and digits) and .run/mongo-keyfile-content (random base64, 64 characters),
#      both mode 600 and only when missing, and exports PB_MONGO_ROOT_PASSWORD and PB_MONGO_KEYFILE_CONTENT
#   7. docker compose -p pocketbank-w03 -f compose.yaml --profile mongo up -d
#   8. waits at most 150 seconds until the replica set rs0 reports PRIMARY (the helper db/mongo/init-replset.sh, run inside the
#      container, initiates the set once and exits 0 only for PRIMARY)
# It fails clearly when port 20302 (20303 with --mongo) is already used by something that is not this project's container.
#
# SECURITY: the container environment (and therefore 'docker inspect pocketbank-w03-db' and '-mongo') shows the passwords and the
# keyfile content to anyone who can run docker on this machine. Treat .run/ as sensitive. The init scripts only run on the FIRST
# start with an empty volume: if you delete .run/ by hand but keep the volume, the new passwords will not match and the login
# check fails - use reset.sh --yes instead.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

# usage: prints the whole header block (line 2 up to the line before 'set -euo pipefail'), SECURITY paragraph included.
usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

WITH_MONGO="false"
case "${1:-}" in
  '') ;;
  --mongo) WITH_MONGO="true" ;;
  -h|--help) usage; exit 0 ;;
  *) usage >&2; die "unknown option: $1" ;;
esac
[ $# -le 1 ] || die "at most one option is accepted"

need_docker
mkdir -p "$RUN_DIR"

# random_secret: 32 letters and digits. 'head' closes the pipe early, which kills 'tr' with SIGPIPE; under 'pipefail' that
# would abort the script, so the pipeline runs in a subshell with pipefail switched off.
random_secret() {
  ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 32 )
}

# random_keyfile: 64 base64 characters (openssl rand -base64 48 gives exactly 64 plus a newline, removed here). Without openssl,
# 64 random letters and digits (a subset of the base64 alphabet, which is all mongod's keyfile format asks for, 6..1024 chars).
random_keyfile() {
  local s=""
  if command -v openssl >/dev/null 2>&1; then
    s="$(openssl rand -base64 48 | tr -d '\n\r ')"
  fi
  if [ "${#s}" -lt 32 ]; then
    s="$( ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 64 ) )"
  fi
  printf '%s' "$s"
}

ensure_secret_file() { # file kind(password|keyfile)
  local f="$1" kind="$2" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  if [ "$kind" = "keyfile" ]; then
    s="$(random_keyfile)"
    [ "${#s}" -ge 32 ] || die "could not generate a random keyfile (got ${#s} characters)"
  else
    s="$(random_secret)"
    [ "${#s}" -eq 32 ] || die "could not generate a random password (got ${#s} characters)"
  fi
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}

# bounded <seconds> <command...>: runs the command in the background and abandons it after <seconds>, so a hung
# 'docker compose exec' can never block this script for ever. Output is discarded. Returns the command's status, or 1 on timeout.
bounded() {
  local limit="$1" pid i=0
  shift
  ( "$@" >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge "$limit" ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}

wait_healthy() { # container seconds -> returns 0 when healthy
  local c="$1" limit="$2" i=0 h=""
  while [ "$i" -lt "$limit" ]; do
    h="$(docker inspect --format '{{.State.Health.Status}}' "$c" 2>/dev/null || true)"
    if [ "$h" = "healthy" ]; then return 0; fi
    if [ "$(docker inspect --format '{{.State.Running}}' "$c" 2>/dev/null || true)" = "false" ]; then
      docker logs --tail 20 "$c" >&2 || true
      die "the container $c stopped during start-up (log above)"
    fi
    i=$((i + 1))
    sleep 1
  done
  docker logs --tail 20 "$c" >&2 || true
  die "the container $c did not become healthy within $limit seconds (last status: ${h:-none})"
}

ensure_secret_file "$RUN_DIR/db-admin-password" password
ensure_secret_file "$RUN_DIR/db-app-password" password
load_db_passwords

if [ "$WITH_MONGO" = "true" ]; then
  ensure_secret_file "$RUN_DIR/mongo-root-password" password
  ensure_secret_file "$RUN_DIR/mongo-keyfile-content" keyfile
  PB_MONGO_ROOT_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  PB_MONGO_KEYFILE_CONTENT="$(cat "$RUN_DIR/mongo-keyfile-content")"
  [ -n "$PB_MONGO_ROOT_PASSWORD" ] && [ -n "$PB_MONGO_KEYFILE_CONTENT" ] || die "empty mongo secret file in .run/"
  export PB_MONGO_ROOT_PASSWORD PB_MONGO_KEYFILE_CONTENT
fi

if [ "$(db_container_running)" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi
if [ "$WITH_MONGO" = "true" ] && [ "$(mongo_container_running)" != "true" ]; then
  if port_in_use "$MONGO_PORT"; then
    die "port $MONGO_PORT on 127.0.0.1 is already in use by something that is not the $MONGO_CONTAINER container. Free it and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d db"
dc up -d db >/dev/null || die "docker compose up failed (see the message above; is Docker Desktop running?)"
wait_healthy "$DB_CONTAINER" 90

# Password-verifying login check: dc_exec_psql connects to the compose service name (-h db), which inside the container resolves to
# the container's own non-loopback address. The image's default pg_hba trusts the unix socket AND 127.0.0.1, so a loopback login would
# succeed with any password and could not detect a stale volume; any other address uses SCRAM, so a wrong password fails here.
# (The password is set inside the container by the sh -c wrapper in lib.sh; nothing secret is on a command line.)
if ! bounded 30 dc_exec_psql -q -At -c 'SELECT 1'; then
  die "the database is healthy but the application role could not log in with .run/db-app-password (or the check timed out). Either the init script db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/reset.sh --yes, then start again."
fi
log "database ready: 127.0.0.1:$DB_PORT database pocketbank (container $DB_CONTAINER, schemas pocketbank, pocketbank_test)"

if [ "$WITH_MONGO" = "true" ]; then
  log "starting MongoDB 7 as a single-node replica set rs0 (docker compose --profile mongo up -d); first start can take a minute"
  dc --profile mongo up -d >/dev/null || die "docker compose --profile mongo up failed (see the message above)"
  # The helper db/mongo/init-replset.sh initiates the set when needed and exits 0 only for PRIMARY, so polling it IS the wait.
  i=0
  ok="false"
  while [ "$i" -lt 150 ]; do
    if [ "$(mongo_container_running)" = "false" ]; then
      docker logs --tail 20 "$MONGO_CONTAINER" >&2 || true
      die "the mongo container stopped during start-up (log above)"
    fi
    if [ "$(mongo_container_running)" = "true" ] && bounded 20 dc --profile mongo exec -T mongo sh /pb-mongo/init-replset.sh; then
      ok="true"
      break
    fi
    i=$((i + 5))
    sleep 5
  done
  if [ "$ok" != "true" ]; then
    docker logs --tail 30 "$MONGO_CONTAINER" >&2 || true
    die "the replica set rs0 did not report PRIMARY within 150 seconds (UNVERIFIED path; see the log above and docs/17-VERIFICATION.md check C-13)"
  fi
  log "replica set rs0 reports PRIMARY: 127.0.0.1:$MONGO_PORT (container $MONGO_CONTAINER, user pb_mongo_admin, secrets in .run/)"
fi
