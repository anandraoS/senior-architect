#!/usr/bin/env bash
# Scenario ID      : S01-09
# Title            : ArrayList scan versus HashMap lookup (and ArrayList by index) - choose by access pattern
# Business impact  : Looking up a book by SKU in a list is O(N); in a hash map it is expected O(1). At 10,000 books the
#                    difference is already large per lookup, and it multiplies with request rate.
# Prerequisites    : Java 21, nothing else (no server needed).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-09   or   bash scenarios/S01-09.sh)
# Configuration key to change : scripts/lookup-bench.sh --size N --lookups N --rounds N (defaults 10000 / 2000 / 5).
# Predicted symptoms (PREDICTED, not measured): hashmap_get is far faster per lookup than arraylist_scan for key lookup;
#                    arraylist_index (access by position) is also fast, which is why an ArrayList is still the right
#                    structure for iteration and positional access. The printed ratio is an indicative figure only.
# Diagnostic hypotheses: JIT warm-up, cache effects, dead-code elimination could distort a hand-written timer. Mitigations:
#                    warm-up round discarded, checksum printed, multiple rounds. For rigorous numbers use JMH (ADR-009).
# Fix              : index by key (HashMap) when lookups are by key; keep a list only where order or position matter.
# Rollback         : n/a (experiment only).
# Cleanup          : nothing to clean up.
# Production adaptation: pick structures from access patterns and sizes, measure with JMH on production-like hardware,
#                    and remember memory cost: a map costs more heap per entry than a list.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-09)"
status=0
{
  echo "== S01-09 ArrayList scan vs HashMap get (10,000 books) =="
  BENCH="$(bash scripts/lookup-bench.sh)"
  echo "$BENCH"
  SCAN="$(kv "$BENCH" arraylist_scan_ns_per_lookup_mean)"
  HASH="$(kv "$BENCH" hashmap_get_ns_per_lookup_mean)"
  INDEX="$(kv "$BENCH" arraylist_index_ns_per_lookup_mean)"
  RATIO="$(awk -v a="${SCAN:-0}" -v b="${HASH:-0}" 'BEGIN { if (b + 0 <= 0) { print "n/a (hashmap mean rounds to 0 ns)" } else { printf "%.1f", a / b } }')"
  echo
  echo "mean ns per lookup: arraylist_scan=$SCAN hashmap_get=$HASH arraylist_index=$INDEX"
  echo "scan/hash ratio (INDICATIVE, hand-written harness): $RATIO"
  echo
  echo "== Assertions =="
  assert_lt "HashMap lookup is faster than an ArrayList scan (PREDICTED)" "${SCAN:-0}" "${HASH:-999999999}"
  assert_lt "indexed ArrayList access is faster than a scan (PREDICTED)" "${SCAN:-0}" "${INDEX:-999999999}"
  assert_contains "the harness printed a checksum (anti dead-code check)" "$BENCH" 'checksum=[0-9]+'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
