#!/usr/bin/env bash
# thread-dump.sh - captures a thread dump of the running PocketBank with the JDK's jcmd.
#
# Usage (from week-03):  bash scripts/thread-dump.sh [PID] [--json] [--any-pid]
#   default    jcmd PID Thread.print            -> .run/dumps/threads-<timestamp>.txt (platform threads only)
#   PID        an explicit PID is accepted ONLY when it is the PocketBank pid recorded under .run/ (and still a pocketbank.jar
#              process); anything else is refused unless --any-pid is given
#   --any-pid  OPT-IN, off by default: allow ANY PID of this user. A warning is printed: this dumps the threads of a process that may
#              have nothing to do with PocketBank, and a thread dump can expose that process's class names, thread names and
#              sometimes data in stack frames. --json is never allowed together with --any-pid for an unrecorded PID.
#   --json     also jcmd PID Thread.dump_to_file -format=json .run/dumps/threads-<timestamp>.json
#              (the JSON dump also lists VIRTUAL threads, which Thread.print does not; the relative path is resolved by the
#              target JVM, which scripts/start.sh launches with week-03 as its working directory, so --json is allowed ONLY for
#              the PocketBank pid recorded in .run/)
# Output keys: thread_dump_file=PATH, thread_dump_json_file=PATH (with --json), blocked_threads=N, runnable_threads=N,
#              waiting_threads=N.
# All arguments are validated BEFORE jcmd is run. Thread dumps contain thread names and stack traces only (no heap contents),
# but still treat them as internal data.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { sed -n '2,18p' "$0"; }
PID=""
JSON="false"
ANY_PID="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --json) JSON="true"; shift ;;
    --any-pid) ANY_PID="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    -*) usage >&2; die "unknown option: $1" ;;
    *)
      [ -z "$PID" ] || die "only one PID may be given"
      PID="$1"
      shift
      ;;
  esac
done
if [ -z "$PID" ]; then
  PID="$(app_pid || true)"
  [ -n "$PID" ] || die "PocketBank is not running and no PID was given"
fi
printf '%s' "$PID" | grep -Eq '^[0-9]{1,9}$' || die "PID must be a number"
kill -0 "$PID" 2>/dev/null || die "no process with pid $PID"
RECORDED_APP="$(app_pid || true)"
RECORDED="false"
if [ -n "$RECORDED_APP" ] && [ "$PID" = "$RECORDED_APP" ]; then
  RECORDED="true"
fi
if [ "$RECORDED" != "true" ]; then
  if [ "$ANY_PID" != "true" ]; then
    die "pid $PID is not the PocketBank process recorded under .run/. Refusing. Use --any-pid to dump an unrelated process (not recommended)."
  fi
  log "WARNING: --any-pid: dumping the threads of pid $PID, which is NOT the recorded PocketBank process. The dump may expose that process's internals and data."
  [ "$JSON" != "true" ] || die "--json is allowed only for the PocketBank process started by scripts/start.sh (the JVM writes the file relative to its own working directory)"
fi
need_cmd jcmd

mkdir -p "$RUN_DIR/dumps"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$RUN_DIR/dumps/threads-$STAMP.txt"
jcmd "$PID" Thread.print > "$OUT"
JSON_FILE=""
if [ "$JSON" = "true" ]; then
  if jcmd "$PID" Thread.dump_to_file -format=json ".run/dumps/threads-$STAMP.json" >/dev/null; then
    JSON_FILE=".run/dumps/threads-$STAMP.json"
  else
    log "JSON dump failed (needs Java 21 jcmd and the same working directory)"
  fi
fi

count() { grep -c "$1" "$OUT" || true; }
echo "thread_dump_file=.run/dumps/threads-$STAMP.txt"
if [ -n "$JSON_FILE" ]; then echo "thread_dump_json_file=$JSON_FILE"; fi
echo "blocked_threads=$(count 'java.lang.Thread.State: BLOCKED')"
echo "runnable_threads=$(count 'java.lang.Thread.State: RUNNABLE')"
echo "waiting_threads=$(count 'java.lang.Thread.State: .*WAITING')"
