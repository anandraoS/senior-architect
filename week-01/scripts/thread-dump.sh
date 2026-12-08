#!/usr/bin/env bash
# thread-dump.sh - captures a thread dump of the running BookNest (or of PID) with the JDK's jcmd.
#
# Usage (from week-01):  bash scripts/thread-dump.sh [PID] [--json]
#   default  jcmd PID Thread.print            -> .run/dumps/threads-<timestamp>.txt (platform threads)
#   --json   also jcmd PID Thread.dump_to_file -format=json .run/dumps/threads-<timestamp>.json
#            (the JSON dump also lists VIRTUAL threads, which Thread.print does not; the relative path is resolved by
#            the target JVM, which scripts/start.sh launches with week-01 as its working directory)
# Output keys: thread_dump_file=PATH, blocked_threads=N, runnable_threads=N, waiting_threads=N.
# Thread dumps contain thread names and stack traces only (no heap contents), but still treat them as internal data.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

PID=""
JSON="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --json) JSON="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) PID="$1"; shift ;;
  esac
done
if [ -z "$PID" ]; then
  PID="$(app_pid || true)"
  [ -n "$PID" ] || die "BookNest is not running and no PID was given"
fi
printf '%s' "$PID" | grep -Eq '^[0-9]{1,9}$' || die "PID must be a number"
need_cmd jcmd
kill -0 "$PID" 2>/dev/null || die "no process with pid $PID"

mkdir -p "$RUN_DIR/dumps"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$RUN_DIR/dumps/threads-$STAMP.txt"
jcmd "$PID" Thread.print > "$OUT"
if [ "$JSON" = "true" ]; then
  [ "$PID" = "$(app_pid || true)" ] || die "--json is allowed only for the BookNest process started by scripts/start.sh (the JVM writes the file relative to its own working directory)"
  jcmd "$PID" Thread.dump_to_file -format=json ".run/dumps/threads-$STAMP.json" || log "JSON dump failed (needs Java 21 jcmd and the same working directory)"
fi

count() { grep -c "$1" "$OUT" || true; }
echo "thread_dump_file=.run/dumps/threads-$STAMP.txt"
echo "blocked_threads=$(count 'java.lang.Thread.State: BLOCKED')"
echo "runnable_threads=$(count 'java.lang.Thread.State: RUNNABLE')"
echo "waiting_threads=$(count 'java.lang.Thread.State: .*WAITING')"
