#!/usr/bin/env bash
# Scenario ID      : S01-08
# Title            : Controlled OutOfMemoryError in a disposable 64 MiB JVM, and the guard that prevents it
# Business impact  : An uncontrolled OutOfMemoryError kills a request path, can leave the process half-alive and, with
#                    heap dumps enabled, writes a large sensitive file. Knowing exactly what happens (and rehearsing it
#                    safely) shortens the real incident.
# Prerequisites    : Java 21, about 200 MiB free disk for the heap dump under .run/oom-drill, no other JVM needed.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-08   or   bash scenarios/S01-08.sh)
# Configuration key to change : the drill JVM flags in scripts/oom-drill.sh (-Xmx64m, -XX:+HeapDumpOnOutOfMemoryError,
#                    -XX:HeapDumpPath=.run/oom-drill); the drill's own safety stop is --limit-mib (default 4096).
# Predicted symptoms (PREDICTED, not measured): the drill retains 256 KiB blocks (below half of the 1 MiB G1 region, so they
#                    are ordinary objects and not humongous allocations) until OutOfMemoryError (caught), reporting
#                    oom_caught=true, a retained figure below the 64 MiB heap limit, and a .hprof file. Young-generation
#                    sizing and region layout still move the exact figure, so the assertion band 10..63 MiB is
#                    deliberately wide. The --guard run stops at a quarter of the heap without ever throwing.
# Diagnostic hypotheses: leak (retained set grows without bound) vs spike (one large allocation). Evidence: the heap dump
#                    opened in a heap analyser, dominators, and GC logs showing back-to-back full collections before OOM.
# Fix              : budget memory before allocating (the --guard variant), bound caches and queues, cap request sizes.
# Rollback         : n/a (disposable JVM).
# Cleanup          : delete the heap dump: rm -f .run/oom-drill/*.hprof  (or bash scripts/reset.sh --yes). HEAP DUMPS ARE
#                    SENSITIVE; this one holds only empty byte arrays, but the habit matters.
# Production adaptation: -XX:+HeapDumpOnOutOfMemoryError to a protected volume, -XX:+ExitOnOutOfMemoryError so an
#                    orchestrator restarts a broken process, alerts on heap-after-GC trend, admission control by memory.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-08)"
status=0
{
  echo "== S01-08 controlled OutOfMemoryError (-Xmx64m) =="
  DRILL_RC=0
  DRILL="$(bash scripts/oom-drill.sh)" || DRILL_RC=$?
  echo "$DRILL"
  echo
  echo "== Assertions =="
  assert_eq "default drill: OutOfMemoryError was thrown and caught" "true" "$(kv "$DRILL" oom_caught)"
  RETAINED="$(kv "$DRILL" retained_mib)"
  assert_ge "retained at least 10 MiB before the OOM (PREDICTED)" 10 "$RETAINED"
  assert_le "retained less than the 64 MiB heap (PREDICTED band 10..63)" 63 "$RETAINED"
  assert_eq "drill JVM exited normally" "0" "$(kv "$DRILL" jvm_exit_status)"
  DUMP="$(sed -n 's/^heap_dump=\([^ ]*\).*/\1/p' <<<"$DRILL" | sed -n '1p')"
  if [ -n "$DUMP" ] && [ "$DUMP" != "none" ] && [ -f "$DUMP" ]; then pass "a heap dump was written ($DUMP)"; else fail "no heap dump was written"; fi
  assert_eq "guarded run: no OutOfMemoryError" "false" "$(kv "$DRILL" guard_oom_caught)"
  assert_eq "guarded run: stopped itself at its budget" "true" "$(kv "$DRILL" guard_stopped)"
  assert_eq "oom-drill.sh own checks" "PASS" "$(kv "$DRILL" drill_checks)"
  echo "reminder: delete the heap dump when finished: rm -f .run/oom-drill/*.hprof"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
