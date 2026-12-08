#!/usr/bin/env bash
# gc-compare.sh - runs the same allocation workload under G1 and under generational ZGC with an identical bounded heap.
#
# Usage (from week-01):
#   bash scripts/gc-compare.sh [--seconds 5..300] [--heap 512m] [--live-mb N] [--threads 1..8]
#
# Each run writes its own GC log (.run/logs/gc-compare-g1.log, .run/logs/gc-compare-zgc.log) and result file
# (.run/results/gc-compare-<collector>.out). The summary table and the key=value lines at the end are meant for
# scripts; nothing here claims one collector is better: results depend on heap, live set, cores and JDK build.
# ZGC flags used: -XX:+UseZGC -XX:+ZGenerational (valid on Java 21; the script requires Java 21).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SECONDS_RUN=20
HEAP="512m"
LIVE_MB=128
THREADS=2
while [ $# -gt 0 ]; do
  case "$1" in
    --seconds) SECONDS_RUN="${2:?--seconds needs a value}"; shift 2 ;;
    --heap) HEAP="${2:?--heap needs a value}"; shift 2 ;;
    --live-mb) LIVE_MB="${2:?--live-mb needs a value}"; shift 2 ;;
    --threads) THREADS="${2:?--threads needs a value}"; shift 2 ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) die "unknown option: $1" ;;
  esac
done
printf '%s' "$SECONDS_RUN" | grep -Eq '^[0-9]{1,3}$' || die "--seconds must be an integer from 5 to 300"
if [ "$SECONDS_RUN" -lt 5 ] || [ "$SECONDS_RUN" -gt 300 ]; then die "--seconds must be an integer from 5 to 300"; fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,4}[mMgG]$' || die "--heap must look like 512m or 1g"
printf '%s' "$LIVE_MB" | grep -Eq '^[0-9]{1,4}$' || die "--live-mb must be an integer from 0 to 2048"
if [ "$LIVE_MB" -gt 2048 ]; then die "--live-mb must be an integer from 0 to 2048"; fi
printf '%s' "$THREADS" | grep -Eq '^[1-8]$' || die "--threads must be 1..8"

require_java21
ensure_classes
cd "$PROJECT_DIR"
mkdir -p .run/logs .run/results

run_one() { # name, then JVM collector flags
  local name="$1"
  shift
  log "running the workload under $name for ${SECONDS_RUN}s (heap $HEAP, live set ${LIVE_MB} MiB, $THREADS threads)"
  java "-Xms$HEAP" "-Xmx$HEAP" "$@" "-Xlog:gc*:file=.run/logs/gc-compare-$name.log:time,uptime,level,tags" \
    -cp target/classes com.senior.booknest.lab.GcWorkload \
    --seconds "$SECONDS_RUN" --live-mb "$LIVE_MB" --threads "$THREADS" > ".run/results/gc-compare-$name.out"
}

run_one g1 -XX:+UseG1GC
run_one zgc -XX:+UseZGC -XX:+ZGenerational

G1_OUT="$(cat .run/results/gc-compare-g1.out)"
ZGC_OUT="$(cat .run/results/gc-compare-zgc.out)"
echo
echo "=== G1 result ==="
echo "$G1_OUT"
echo
echo "=== Generational ZGC result ==="
echo "$ZGC_OUT"

pause_lines() { # log file: completed pause lines (collector-specific meaning, compare with care)
  if [ -f "$1" ]; then grep -Ec 'Pause.*[0-9]ms *$' "$1" || true; else echo 0; fi
}
G1_PAUSES="$(pause_lines .run/logs/gc-compare-g1.log)"
ZGC_PAUSES="$(pause_lines .run/logs/gc-compare-zgc.log)"
G1_LOG_OK="false"
ZGC_LOG_OK="false"
if grep -Eq 'Using G1' .run/logs/gc-compare-g1.log 2>/dev/null; then G1_LOG_OK="true"; fi
if grep -Eq 'Using (The )?Z' .run/logs/gc-compare-zgc.log 2>/dev/null; then ZGC_LOG_OK="true"; fi

echo
printf '%-34s %-16s %-16s\n' "metric" "G1" "generational ZGC"
for key in ops ops_per_sec op_latency_p99_upper_bound_us op_latency_max_upper_bound_us gc_pause_count gc_pause_total_ms; do
  printf '%-34s %-16s %-16s\n' "$key" "$(kv "$G1_OUT" "$key")" "$(kv "$ZGC_OUT" "$key")"
done
printf '%-34s %-16s %-16s\n' "pause lines in the GC log" "$G1_PAUSES" "$ZGC_PAUSES"
echo
echo "note: bean-derived and log-derived pause counts are collector-specific; the GC logs are the authoritative record."
echo "g1_ops=$(kv "$G1_OUT" ops)"
echo "zgc_ops=$(kv "$ZGC_OUT" ops)"
echo "g1_pause_log_lines=$G1_PAUSES"
echo "zgc_pause_log_lines=$ZGC_PAUSES"
echo "g1_log_ok=$G1_LOG_OK"
echo "zgc_log_ok=$ZGC_LOG_OK"
