#!/usr/bin/env bash
# stop.sh - stops the PocketBank application recorded in .run/. Idempotent. The database containers keep running.
#
# Usage (from week-03):
#   bash scripts/stop.sh                  stop the application, leave the database containers running
#   bash scripts/stop.sh --with-db        also stop the PostgreSQL and (when it exists) the MongoDB container
#                                         (docker compose -p pocketbank-w03 --profile mongo stop; the data volumes are kept)
#
# The application gets SIGTERM (graceful: lets a JFR recording finish dumping), a bounded wait of 25 seconds, then SIGKILL, and only
# for the pid in its pid file after checking that the process really is pocketbank.jar (guards against pid reuse). It never uses pkill
# or killall, and docker is only ever addressed with -p pocketbank-w03 (never prune, never another container).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

WITH_DB="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done

clear_files() { rm -f "$(pid_file)" "$(port_file)" "$(mode_file)"; }

pf="$(pid_file)"
if [ ! -f "$pf" ]; then
  log "application: not running (no pid file)"
  clear_files
else
  pid="$(sed -n '1p' "$pf")"
  case "$pid" in
    ''|*[!0-9]*) clear_files; log "application: removed an invalid pid file"; pid="" ;;
  esac
  if [ -n "$pid" ]; then
    if ! kill -0 "$pid" 2>/dev/null; then
      clear_files
      log "application: not running (stale pid file removed)"
    else
      cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
      case "$cmd" in
        *pocketbank.jar*)
          log "application: stopping pid $pid (SIGTERM)"
          kill -TERM "$pid" 2>/dev/null || true
          i=0
          while [ "$i" -lt 25 ]; do
            kill -0 "$pid" 2>/dev/null || break
            i=$((i + 1))
            sleep 1
          done
          if kill -0 "$pid" 2>/dev/null; then
            log "application: still running after 25 s: SIGKILL"
            kill -KILL "$pid" 2>/dev/null || true
            j=0
            while [ "$j" -lt 5 ] && kill -0 "$pid" 2>/dev/null; do
              j=$((j + 1))
              sleep 1
            done
          fi
          clear_files
          log "application: stopped"
          ;;
        *)
          clear_files
          log "application: pid $pid is not a pocketbank.jar process; refusing to signal it, files removed"
          ;;
      esac
    fi
  fi
fi

if [ "$WITH_DB" = "true" ]; then
  if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
    log "docker compose is not available: the database containers were not touched"
  elif [ -z "$(db_container_running)" ] && [ -z "$(mongo_container_running)" ]; then
    log "database containers $DB_CONTAINER and $MONGO_CONTAINER do not exist: nothing to stop"
  else
    load_db_passwords_for_teardown
    log "stopping the database containers (docker compose -p $COMPOSE_PROJECT --profile mongo stop; the volumes and their data are kept)"
    dc --profile mongo stop || log "docker compose stop failed (see above)"
  fi
fi
