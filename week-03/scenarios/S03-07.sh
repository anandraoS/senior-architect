#!/usr/bin/env bash
# Scenario ID      : S03-07
# Title            : Locking strategies under low and high contention - CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC
# Business impact  : "Which locking style should the transfer use?" has no answer without the workload. Many customers paying many
#                    different accounts (low contention) hardly collide; one merchant account receiving every payment (high
#                    contention, a hot row) serialises everybody on that row and, with optimistic locking, turns conflicts into a
#                    retry storm. This scenario shows the shape of the difference as COUNTERS; it never claims a performance number.
# Prerequisites    : The application is already running IN LAB MODE with the jdbc or jpa adapter: bash scripts/start.sh --lab
#                    (strategies are chosen per request through POST /lab/transfers). Java 21, Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable, lab mode is off or the adapter is mongo, the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-07   or   bash scenarios/S03-07.sh)
# Commands         : fixture_reset 1000000 10 (ten accounts, 10000000 in total), then for each strategy in CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC
#                    and each profile (low = random-pairs over 10 accounts, high = hot-account):
#                    stats_reset ; fixture_reset 1000000 10 ;
#                    TransferClient --transfers 200 --concurrency 20 --mode random-pairs|hot-account --accounts 10 --amount 1000
#                    --expected-total 10000000 --lab-json '"strategy":"<S>"' ; GET /admin/stats counters ; bash scripts/db.sh invariants
# Configuration key to change : the request field strategy (and isolation) of POST /lab/transfers; pocketbank.retry.max-attempts
#                    (start.sh --max-attempts N) bounds the optimistic retry storm; Hikari pool size (start.sh --pool N).
# Assertions       : 20 fixed assertions: the lab endpoint lists PESSIMISTIC and OPTIMISTIC (2); for each of the 6 runs total_ok, reconcile_ok and
#                    the SQL invariants (3 x 6 = 18). They are INVARIANTS only, never counters or times (2 + 6 x 3 = 20).
# Predicted outcome (PREDICTED, not measured): every run ends with total_ok=true and reconcile_ok=true. Counters differ in SHAPE only:
#                    CONDITIONAL_UPDATE and PESSIMISTIC show 0 versionConflicts in both profiles; OPTIMISTIC shows few conflicts at low
#                    contention and many at high contention (a retry storm), and may exhaust attempts (503 try_again, money NOT moved).
#                    elapsed_ms is printed for orientation; it is a single laptop run and proves nothing about production.
# Diagnostic hypotheses: a false total_ok or reconcile_ok in ANY run is a real defect (a strategy that loses money under contention);
#                    a growing exhausted counter at high contention is the optimistic retry storm, not a bug.
# Fix              : for hot rows use CONDITIONAL_UPDATE or PESSIMISTIC (short lock), or remove the hot row (split balances, ledger-only append
#                    with an asynchronous balance projection, batching).
# Rollback         : fixture_reset before every run; bash scripts/seed.sh resets it again.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes.
# Production adaptation: decide per access pattern: optimistic for rarely contended rows, a conditional UPDATE or a short pessimistic lock for hot
#                    rows; always bound the retries, use jitter, and watch the conflict counter as an alarm for a new hot spot.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-07 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-07 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
LABP="$HTTP_BODY"
PERSISTENCE="$(json_val "$LABP" persistence)"
case "$PERSISTENCE" in
  jdbc|jpa) ;;
  *)
    echo "S03-07 precondition failed: the adapter is '$PERSISTENCE'; this scenario needs jdbc or jpa (mongo has no PESSIMISTIC strategy)." >&2
    echo "  restart with:  bash scripts/stop.sh ; bash scripts/start.sh --lab --persistence jdbc" >&2
    exit 2
    ;;
esac
OUT="$(result_file S03-07)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
setv() { eval "$1=\$2"; }
getv() { eval "printf '%s' \"\${$1:-}\""; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-07 locking strategies under low and high contention (adapter=$PERSISTENCE, 10 accounts, 200 transfers, 20 threads) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. REPORT ONLY: counters are not pass limits."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  echo "lab/persistence: $LABP"
  fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with the default strategy (compiles the lab tool and pays the first-request costs before any measured run)
  run_client --base "$BASE_URL" --transfers 50 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 \
    --seed 1 --key-prefix "s0307-warm-$RUN_ID" >/dev/null || true

  TABLE=""
  for STRAT in CONDITIONAL_UPDATE PESSIMISTIC OPTIMISTIC; do
    for PROFILE in low high; do
      if [ "$PROFILE" = "low" ]; then MODE="random-pairs"; else MODE="hot-account"; fi
      TAG="${STRAT}_${PROFILE}"
      # key prefix: COND / PESS / OPTI (unique 4-letter strategy prefixes) + l / h + run id = for example s0307-CONDl-20260101120000 (26 characters,
      # all from [A-Za-z0-9_-], far below 40); the long $TAG is deliberately NOT used because the client appends its own counter.
      echo
      echo "-- run $TAG: strategy $STRAT, contention $PROFILE (mode $MODE) --"
      fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
      stats_reset || { echo "stats reset failed"; exit 1; }
      CO="$(run_client --base "$BASE_URL" --transfers 200 --concurrency 20 --mode "$MODE" --accounts 10 --amount 1000 \
        --seed 307 --key-prefix "s0307-${STRAT:0:4}${PROFILE:0:1}-$RUN_ID" --expected-total 10000000 \
        --lab-json "\"strategy\":\"$STRAT\"")" || true
      echo "$CO"
      INVS="$(db_invariants 2>/dev/null || true)"
      echo "$INVS"
      R_RETRIES="$(stat retries || true)"
      R_CONFLICTS="$(stat versionConflicts || true)"
      R_EXHAUSTED="$(stat exhausted || true)"
      R_DEADLOCKS="$(stat deadlocks || true)"
      setv "TOTALOK_$TAG" "$(kv "$CO" total_ok)"
      setv "RECON_$TAG" "$(reconcile_ok)" || true
      setv "SQLTRUE_$TAG" "$(count_of "$INVS" '_ok=true')"
      setv "SQLFALSE_$TAG" "$(count_of "$INVS" '_ok=false')"
      TABLE="$TABLE$(printf '%-18s %-5s %9s %8s %8s %9s %9s %10s %9s' "$STRAT" "$PROFILE" \
        "$(kv_or_zero "$CO" committed)" "$(kv_or_zero "$CO" insufficient)" "$(kv_or_zero "$CO" try_again)" \
        "${R_RETRIES:-?}" "${R_CONFLICTS:-?}" "${R_EXHAUSTED:-?}" "$(kv "$CO" elapsed_ms)")
"
    done
  done

  echo
  echo "== Report (REPORT ONLY, no performance claim: one laptop, one run, cold-ish JVM) =="
  printf '%-18s %-5s %9s %8s %8s %9s %9s %10s %9s\n' strategy load committed insuff try_again retries conflicts exhausted elapsed_ms
  printf '%s' "$TABLE"
  echo "retries and conflicts come from GET /admin/stats after each run (stats_reset before it); attempts_total/attempts_max are in the client output above."

  echo
  echo "== Assertions =="
  assert_contains "lab endpoint lists PESSIMISTIC as supported" "$LABP" 'PESSIMISTIC'
  assert_contains "lab endpoint lists OPTIMISTIC as supported" "$LABP" 'OPTIMISTIC'
  for STRAT in CONDITIONAL_UPDATE PESSIMISTIC OPTIMISTIC; do
    for PROFILE in low high; do
      TAG="${STRAT}_${PROFILE}"
      assert_eq "[$TAG] client total_ok (sum of balances is 10000000)" "true" "$(getv "TOTALOK_$TAG")"
      assert_eq "[$TAG] reconciliation ok" "true" "$(getv "RECON_$TAG")"
      assert_eq "[$TAG] SQL invariants: no *_ok check is false (and some are true)" "0:yes" \
        "$(getv "SQLFALSE_$TAG"):$( [ "$(getv "SQLTRUE_$TAG")" -ge 1 ] 2>/dev/null && echo yes || echo no )"
    done
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
