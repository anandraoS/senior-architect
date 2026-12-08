#!/usr/bin/env bash
# Scenario ID      : S01-07
# Title            : Search equivalence over HTTP - linear scan and inverted index must return identical results
# Business impact  : An optimisation that changes results is a bug, not an optimisation. Customers must see the same books
#                    in the same order whichever engine answers; the acceptance criteria require identical results.
# Prerequisites    : Java 21, nothing on port 20101. Needs lab mode for the ?engine= override.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-07   or   bash scenarios/S01-07.sh)
# Configuration key to change : the engine is selected per request (?engine=linear|indexed) and only in lab mode;
#                    scripts/start.sh --lab enables it (booknest.lab.enabled=true).
# Predicted symptoms (PREDICTED, not measured): for each of 14 queries (words, multi-word, case differences, no match,
#                    empty query, genre filter, paging) the total and the ordered list of ids are identical for both
#                    engines. Any difference is a defect in one engine or in the shared tokenizer/ordering.
# Diagnostic hypotheses: tokenizer divergence, ordering tie-break divergence, paging off-by-one. Evidence: the first
#                    differing query printed below; the unit test SearchEquivalenceTest covers the same rule offline.
# Fix              : keep one shared tokenizer (Tokens) and one ordering/paging rule (SearchOrdering).
# Rollback         : n/a.
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: shadow-compare old and new implementations on sampled production queries (dark launch) before
#                    switching, and alert on any mismatch.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-07)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-07 linear vs indexed: identical totals and ids for 14 queries =="
  bash scripts/start.sh --heap 512m --lab || { echo "start.sh failed"; exit 1; }

  ids_of() { { grep -o '"id":[0-9]*' <<<"$1" || true; } | tr '\n' ' '; }

  while IFS= read -r query; do
    LINEAR="$(api_get "$BASE_URL/books?$query&engine=linear")"
    INDEXED="$(api_get "$BASE_URL/books?$query&engine=indexed")"
    LT="$(json_num "$LINEAR" total)"
    IT="$(json_num "$INDEXED" total)"
    LI="$(ids_of "$LINEAR")"
    II="$(ids_of "$INDEXED")"
    echo "query [$query]: linear total=$LT indexed total=$IT first ids: ${LI:0:60}"
    assert_ge "linear total is numeric for [$query]" 0 "${LT:--1}"
    assert_ge "indexed total is numeric for [$query]" 0 "${IT:--1}"
    assert_eq "total equal for [$query]" "$LT" "$IT"
    assert_eq "ordered page ids equal for [$query]" "$LI" "$II"
  done <<'QUERIES'
q=garden
q=river
q=garden+river
q=of+the
q=silent+garden
q=ada+archer
q=the
q=BRIDGE
q=nonexistentword
q=
q=lantern&genre=FICTION
q=of+the+north&limit=5
q=garden&limit=5&offset=3
genre=cooking&limit=50
QUERIES

  bash scripts/stop.sh
  echo
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
