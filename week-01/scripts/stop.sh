#!/usr/bin/env bash
# stop.sh - stops the BookNest process recorded in .run/booknest.pid. Idempotent.
#
# Usage (from week-01):  bash scripts/stop.sh
# Sends SIGTERM (graceful: lets a JFR recording finish dumping), waits up to 25 seconds, then SIGKILL, and only
# ever for the pid in the pid file after checking that the process really is booknest.jar (guards against pid reuse).
# It never uses pkill or killall.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

PIDFILE="$RUN_DIR/booknest.pid"
if [ ! -f "$PIDFILE" ]; then
  log "not running (no pid file)"
  exit 0
fi
PID="$(sed -n '1p' "$PIDFILE")"
case "$PID" in
  ''|*[!0-9]*) rm -f "$PIDFILE"; log "removed an invalid pid file"; exit 0 ;;
esac
if ! kill -0 "$PID" 2>/dev/null; then
  rm -f "$PIDFILE"
  log "not running (stale pid file removed)"
  exit 0
fi
COMMAND="$(ps -p "$PID" -o command= 2>/dev/null || true)"
case "$COMMAND" in
  *booknest.jar*) ;;
  *) rm -f "$PIDFILE"; log "pid $PID is not a booknest.jar process; refusing to signal it, pid file removed"; exit 0 ;;
esac

log "stopping pid $PID (SIGTERM)"
kill -TERM "$PID" 2>/dev/null || true
i=0
while [ "$i" -lt 25 ]; do
  kill -0 "$PID" 2>/dev/null || break
  i=$((i + 1))
  sleep 1
done
if kill -0 "$PID" 2>/dev/null; then
  log "still running after 25 s: SIGKILL"
  kill -KILL "$PID" 2>/dev/null || true
  j=0
  while [ "$j" -lt 5 ] && kill -0 "$PID" 2>/dev/null; do
    j=$((j + 1))
    sleep 1
  done
fi
rm -f "$PIDFILE"
log "stopped"
