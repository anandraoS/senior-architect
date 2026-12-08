#!/usr/bin/env bash
# stop.sh - stops the PhoneRush instances recorded in .run/ (normal and baseline). Idempotent. The database keeps running.
#
# Usage (from week-02):
#   bash scripts/stop.sh                  stop both application instances, leave the database container running
#   bash scripts/stop.sh --only app       stop only the normal instance   (or: --only baseline)
#   bash scripts/stop.sh --with-db        also stop the database container (docker compose -p phonerush-w02 stop; data is kept)
#
# Each instance gets SIGTERM (graceful: lets a JFR recording finish dumping), a bounded wait of 25 seconds, then SIGKILL, and only
# for the pid in its pid file after checking that the process really is phonerush.jar (guards against pid reuse). It never uses pkill
# or killall, and docker is only ever addressed with -p phonerush-w02 (never prune, never another container).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ONLY=""
WITH_DB="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --only)
      [ $# -ge 2 ] || die "--only needs app or baseline"
      ONLY="$2"
      shift 2
      ;;
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$ONLY" in ''|app|baseline) ;; *) die "--only must be app or baseline" ;; esac

clear_files() { rm -f "$(pid_file "$1")" "$(port_file "$1")" "$(mode_file "$1")"; }

stop_one() { # kind
  local kind="$1" pf pid cmd i j
  pf="$(pid_file "$kind")"
  if [ ! -f "$pf" ]; then
    log "$kind: not running (no pid file)"
    clear_files "$kind"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  case "$pid" in
    ''|*[!0-9]*) clear_files "$kind"; log "$kind: removed an invalid pid file"; return 0 ;;
  esac
  if ! kill -0 "$pid" 2>/dev/null; then
    clear_files "$kind"
    log "$kind: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *phonerush.jar*) ;;
    *) clear_files "$kind"; log "$kind: pid $pid is not a phonerush.jar process; refusing to signal it, files removed"; return 0 ;;
  esac
  log "$kind: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  i=0
  while [ "$i" -lt 25 ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 1
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$kind: still running after 25 s: SIGKILL"
    kill -KILL "$pid" 2>/dev/null || true
    j=0
    while [ "$j" -lt 5 ] && kill -0 "$pid" 2>/dev/null; do
      j=$((j + 1))
      sleep 1
    done
  fi
  clear_files "$kind"
  log "$kind: stopped"
}

if [ -z "$ONLY" ] || [ "$ONLY" = "app" ]; then stop_one app; fi
if [ -z "$ONLY" ] || [ "$ONLY" = "baseline" ]; then stop_one baseline; fi

if [ "$WITH_DB" = "true" ]; then
  if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
    log "docker compose is not available: the database container was not touched"
  elif [ -z "$(db_container_running)" ]; then
    log "database container $DB_CONTAINER does not exist: nothing to stop"
  else
    load_db_passwords_for_teardown
    log "stopping the database container (docker compose -p $COMPOSE_PROJECT stop; the volume and its data are kept)"
    dc stop || log "docker compose stop failed (see above)"
  fi
fi
