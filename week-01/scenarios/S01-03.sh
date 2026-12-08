#!/usr/bin/env bash
# Scenario ID      : S01-03
# Title            : GC comparison - G1 versus generational ZGC on the same bounded heap
# Business impact  : Collector choice trades throughput against pause time. Picking one from folklore instead of from a
#                    measurement on your workload risks either pause-sensitive latency spikes or wasted CPU/memory.
# Prerequisites    : Java 21 (the ZGC flags -XX:+UseZGC -XX:+ZGenerational are Java 21 flags), 512 MiB free heap.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-03   or   bash scenarios/S01-03.sh)
# Configuration key to change : scripts/gc-compare.sh --seconds N --heap 512m --live-mb N --threads N; for the service
#                    itself scripts/start.sh --gc g1|zgc.
# Predicted symptoms (PREDICTED, not measured): ZGC shows very short stop-the-world pauses but concurrent GC work that
#                    can cost throughput on a small heap; G1 shows pauses of a few milliseconds that grow with live set.
#                    NO winner is asserted: the result depends on cores, heap, live set and JDK build.
# Diagnostic hypotheses: pause-bound versus throughput-bound workload. Evidence: GC logs (.run/logs/gc-compare-*.log),
#                    ops per second, op-latency histogram bounds, pause counts.
# Fix              : not a defect: choose with evidence; re-run on production-like hardware and data.
# Rollback         : n/a (experiment only).
# Cleanup          : delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: compare under production-like heap and traffic, track pause p99 and allocation stalls, keep the
#                    JVM flags in version control, retest after JDK upgrades.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-03)"
status=0
{
  echo "== S01-03 G1 vs generational ZGC (10 s each, heap 512m, live set 128 MiB, 2 threads) =="
  GC_OUT="$(bash scripts/gc-compare.sh --seconds 10 --heap 512m --live-mb 128 --threads 2)"
  echo "$GC_OUT"
  echo
  echo "== Assertions (no collector is asserted to be faster) =="
  assert_ge "G1 run completed operations" 1 "$(kv "$GC_OUT" g1_ops)"
  assert_ge "ZGC run completed operations" 1 "$(kv "$GC_OUT" zgc_ops)"
  assert_eq "G1 GC log shows the G1 collector was used" "true" "$(kv "$GC_OUT" g1_log_ok)"
  assert_eq "ZGC GC log shows the Z collector was used" "true" "$(kv "$GC_OUT" zgc_log_ok)"
  echo "pause lines in logs: G1=$(kv "$GC_OUT" g1_pause_log_lines) ZGC=$(kv "$GC_OUT" zgc_pause_log_lines) (collector-specific meaning)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
