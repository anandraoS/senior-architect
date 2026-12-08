#!/usr/bin/env bash
# oom-drill.sh - controlled OutOfMemoryError in a DISPOSABLE 64 MiB JVM, then the guarded variant that avoids it.
#
# Usage (from week-01):  bash scripts/oom-drill.sh [--no-guard-check]
#
# The drill JVM is started with -Xms64m -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill.
# That directory is the only place a heap dump is written. HEAP DUMPS ARE SENSITIVE (they contain every object that
# was on the heap): the drill's heap holds only empty byte arrays, but delete the dump anyway when finished:
#   rm -f .run/oom-drill/*.hprof
# The drill itself stops at --limit-mib 4096 so a mistaken large -Xmx can never exhaust the host.
# Output keys: max_heap_mib, oom_caught, retained_mib, jvm_alive_after_oom, jvm_exit_status, heap_dump,
# guard_budget_mib, guard_oom_caught, guard_stopped, drill_checks.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

GUARD_CHECK="true"
while [ $# -gt 0 ]; do
  case "$1" in
    --no-guard-check) GUARD_CHECK="false"; shift ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) die "unknown option: $1" ;;
  esac
done

require_java21
ensure_classes
cd "$PROJECT_DIR"
DIR=".run/oom-drill"
mkdir -p "$DIR"
rm -f "$DIR"/*.hprof

log "running the drill with -Xmx64m (heap dump on OOM into $DIR)"
DRILL_STATUS=0
OUTPUT="$(java -Xms64m -Xmx64m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError "-XX:HeapDumpPath=$DIR" \
  -cp target/classes com.senior.booknest.lab.OomDrill 2>&1)" || DRILL_STATUS=$?
printf '%s\n' "$OUTPUT"
echo "jvm_exit_status=$DRILL_STATUS"

DUMP="$(ls "$DIR"/*.hprof 2>/dev/null | head -n 1 || true)"
if [ -n "$DUMP" ]; then
  echo "heap_dump=$DUMP size_bytes=$(wc -c < "$DUMP" | tr -d ' ')"
else
  echo "heap_dump=none"
fi

STATUS=0
case "$OUTPUT" in *oom_caught=true*) ;; *) STATUS=1 ;; esac
[ -n "$DUMP" ] || STATUS=1
[ "$DRILL_STATUS" -eq 0 ] || STATUS=1

if [ "$GUARD_CHECK" = "true" ]; then
  log "running the guarded variant (--guard)"
  GUARD_STATUS=0
  GUARD_OUT="$(java -Xms64m -Xmx64m -XX:+UseG1GC -cp target/classes com.senior.booknest.lab.OomDrill --guard 2>&1)" || GUARD_STATUS=$?
  printf '%s\n' "$GUARD_OUT" | sed -e '/^guard_/!s/^/guard_/'
  echo "guard_jvm_exit_status=$GUARD_STATUS"
  case "$GUARD_OUT" in *oom_caught=false*) ;; *) STATUS=1 ;; esac
  case "$GUARD_OUT" in *guard_stopped=true*) ;; *) STATUS=1 ;; esac
  [ "$GUARD_STATUS" -eq 0 ] || STATUS=1
fi

if [ "$STATUS" -eq 0 ]; then echo "drill_checks=PASS"; else echo "drill_checks=FAIL"; fi
echo "reminder: delete the heap dump when finished: rm -f .run/oom-drill/*.hprof"
exit "$STATUS"
