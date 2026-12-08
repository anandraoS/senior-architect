#!/usr/bin/env bash
# Scenario ID      : S01-01
# Title            : Bounded memory leak - unbounded cache versus bounded LRU cache
# Business impact  : Recommendations are cached per customer AND per client "session" label. An unbounded cache keyed
#                    like that grows with every new session, the heap fills, GC gets slower and the service eventually
#                    dies with OutOfMemoryError: the classic "works for a week, then falls over" outage.
# Prerequisites    : Java 21 on PATH, built classes/jar (scripts build them once), nothing listening on port 20101.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-01   or   bash scenarios/S01-01.sh)
# Configuration key to change : src/main/resources/application.properties key booknest.cache.mode (bounded|leaky);
#                    scripts/start.sh --leaky sets it (and needs --lab). Bound: booknest.cache.max-entries (default 500).
#                    Entry size: booknest.cache.padding-bytes (default 65536).
# Predicted symptoms (PREDICTED, not measured): leaky cache holds about one entry per distinct session (about 3000)
#                    and retains roughly 3000 x 64 KiB = about 190 MiB after a forced GC; the bounded cache holds at
#                    most 500 entries (about 32 MiB). Thresholds below are predictions, not measurements.
# Diagnostic hypotheses: (1) cache keys include a client-controlled value so cardinality is unbounded; (2) a real leak
#                    elsewhere. Evidence: /cache/stats size and evictions, heap after GC, and a class histogram
#                    (jcmd PID GC.class_histogram) showing byte[] and CachedRecommendation counts.
# Fix              : BoundedRecommendationCache (LRU, hard maximum). Also remove client-controlled values from keys.
# Rollback         : restart without --leaky (bounded is the default).
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: bound every cache by count AND bytes, expose size/evictions as metrics, alert on heap-after-GC
#                    trend, never put unbounded client input into a key, add TTLs.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-01)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-01 leaky vs bounded cache (3000 unique sessions, 4 users, heap 512m) =="
  echo "All thresholds are PREDICTIONS; the measured values below are what this run produced."

  run_phase() { # label, extra start flags
    local label="$1"
    shift
    echo
    echo "-- phase: $label --"
    bash scripts/start.sh --heap 512m "$@" || { echo "start.sh failed"; exit 1; }
    local load
    load="$(bash scripts/load.sh --url "$BASE_URL/recommendations?customerId={c}&session=${label}-{n}" \
      --users 4 --requests 3000 --duration 120 --timeout-ms 10000)"
    echo "$load"
    PHASE_ERRORS="$(kv "$load" errors)"
    local stats
    stats="$(api_get "$BASE_URL/cache/stats")"
    echo "cache stats: $stats"
    PHASE_SIZE="$(json_num "$stats" size)"
    PHASE_EVICTIONS="$(json_num "$stats" evictions)"
    PHASE_HEAP="$(heap_used_mib)"
    echo "$label: cache size=$PHASE_SIZE evictions=$PHASE_EVICTIONS heap_after_gc_mib=${PHASE_HEAP:-unknown}"
    bash scripts/stop.sh
  }

  run_phase leaky --lab --leaky
  LEAKY_SIZE="$PHASE_SIZE"; LEAKY_HEAP="$PHASE_HEAP"; LEAKY_ERRORS="$PHASE_ERRORS"
  run_phase bounded
  BOUNDED_SIZE="$PHASE_SIZE"; BOUNDED_HEAP="$PHASE_HEAP"; BOUNDED_ERRORS="$PHASE_ERRORS"; BOUNDED_EVICTIONS="$PHASE_EVICTIONS"

  echo
  echo "== Assertions =="
  assert_eq "leaky phase: no failed requests" "0" "$LEAKY_ERRORS"
  assert_eq "bounded phase: no failed requests" "0" "$BOUNDED_ERRORS"
  assert_ge "leaky cache keeps (almost) every session (PREDICTED >= 2900)" 2900 "$LEAKY_SIZE"
  assert_le "bounded cache never exceeds its maximum of 500" 500 "$BOUNDED_SIZE"
  assert_ge "bounded cache evicted entries (PREDICTED >= 2400)" 2400 "$BOUNDED_EVICTIONS"
  if is_int "${LEAKY_HEAP:-}" && is_int "${BOUNDED_HEAP:-}"; then
    assert_ge "leaky retains at least 50 MiB more heap than bounded (PREDICTED)" 50 "$((LEAKY_HEAP - BOUNDED_HEAP))"
  else
    fail "heap measurements were not available (is the actuator metrics endpoint reachable?)"
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
