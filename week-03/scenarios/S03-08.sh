#!/usr/bin/env bash
# Scenario ID      : S03-08
# Title            : Isolation levels - non-repeatable read and write skew, observed through /lab/isolation-probe
# Business impact  : "The database is transactional" does not mean "nothing odd can happen". At READ COMMITTED a statement report can
#                    read the same balance twice and get two answers; at REPEATABLE READ (PostgreSQL snapshot isolation) two
#                    transactions that each check a shared rule ("the sum of the joint accounts must stay >= 0") and then each
#                    withdraw from a DIFFERENT row can both succeed and break the rule (write skew). Only SERIALIZABLE aborts one of
#                    them (SQLSTATE 40001) so the application can retry. Which level a money flow needs is a design decision.
# Prerequisites    : The application is already running IN LAB MODE with the jdbc adapter: bash scripts/start.sh --lab
#                    (the probe uses two threads and two pooled connections, so the pool must hold at least 3). Java 21, Docker, Maven,
#                    ports 20301/20302 free. If the application is not reachable, lab mode is off or the adapter is not jdbc, the
#                    scenario prints how to start it and exits with status 2.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-08   or   bash scenarios/S03-08.sh)
# Commands         : fixture_reset ; four probes:
#                    GET /lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED
#                    GET /lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ
#                    GET /lab/isolation-probe?scenario=write-skew&isolation=REPEATABLE_READ
#                    GET /lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE
# Configuration key to change : the probe's isolation query parameter; the default pocketbank.transfer.isolation (start.sh --isolation, lab only).
# Assertions       : 10 fixed assertions: four HTTP 200 answers, four anomalyObserved values and two secondTransaction values.
# Predicted outcome (PREDICTED, not measured): non-repeatable-read at READ COMMITTED: anomalyObserved=true; at REPEATABLE_READ: false.
#                    write-skew at REPEATABLE_READ: anomalyObserved=true (final sum below 0) and the second transaction committed; at
#                    SERIALIZABLE: anomalyObserved=false and secondTransaction=aborted_40001. The probe orders its two transactions with
#                    barriers (never sleeps), so these outcomes are deterministic by construction, still labelled PREDICTED until verified.
# Diagnostic hypotheses: no anomaly at READ COMMITTED means the requested isolation did not reach PostgreSQL (check C-05: SHOW transaction_isolation
#                    inside the transaction); an anomaly at SERIALIZABLE means the level was downgraded or the probe's rule is not what PostgreSQL tracks.
# Fix              : n/a (a demonstration). In real code use SERIALIZABLE plus a bounded retry on 40001, or lock the rows the rule depends on.
# Rollback         : the probe resets its own lab_joint rows; fixture_reset restores the accounts at the end.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 seconds.
# Production adaptation: write the business rule down as an invariant, pick the weakest isolation level that preserves it, and retry
#                    40001 with jitter; do not rely on READ COMMITTED for rules that span several rows.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-08 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-08 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
if [ "$PERSISTENCE" != "jdbc" ]; then
  echo "S03-08 precondition failed: the adapter is '$PERSISTENCE'; the isolation probe is JDBC only." >&2
  echo "  restart with:  bash scripts/stop.sh ; bash scripts/start.sh --lab --persistence jdbc      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-08)"
status=0
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-08 isolation probes: non-repeatable read and write skew (adapter=$PERSISTENCE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  # probe <scenario> <isolation> <variable prefix>: stores <prefix>_CODE, _ANOMALY, _SECOND.
  probe() {
    http_call "$BASE_URL/lab/isolation-probe?scenario=$1&isolation=$2"
    echo "probe $1 at $2: HTTP $HTTP_CODE $HTTP_BODY"
    eval "$3_CODE=\$HTTP_CODE"
    eval "$3_ANOMALY=\$(json_val \"\$HTTP_BODY\" anomalyObserved)"
    eval "$3_SECOND=\$(json_val \"\$HTTP_BODY\" secondTransaction)"
  }
  echo
  echo "-- probe 1: non-repeatable read at READ COMMITTED --"
  probe non-repeatable-read READ_COMMITTED NRR_RC
  echo "-- probe 2: non-repeatable read at REPEATABLE_READ --"
  probe non-repeatable-read REPEATABLE_READ NRR_RR
  echo "-- probe 3: write skew at REPEATABLE_READ --"
  probe write-skew REPEATABLE_READ WS_RR
  echo "-- probe 4: write skew at SERIALIZABLE --"
  probe write-skew SERIALIZABLE WS_SER
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "== Assertions =="
  assert_eq "probe non-repeatable-read / READ_COMMITTED answers 200" "200" "$NRR_RC_CODE"
  assert_eq "non-repeatable read at READ_COMMITTED: anomaly observed" "true" "$NRR_RC_ANOMALY"
  assert_eq "probe non-repeatable-read / REPEATABLE_READ answers 200" "200" "$NRR_RR_CODE"
  assert_eq "non-repeatable read at REPEATABLE_READ: no anomaly" "false" "$NRR_RR_ANOMALY"
  assert_eq "probe write-skew / REPEATABLE_READ answers 200" "200" "$WS_RR_CODE"
  assert_eq "write skew at REPEATABLE_READ: anomaly observed (final sum below 0)" "true" "$WS_RR_ANOMALY"
  assert_eq "write skew at REPEATABLE_READ: the second transaction committed" "committed" "$WS_RR_SECOND"
  assert_eq "probe write-skew / SERIALIZABLE answers 200" "200" "$WS_SER_CODE"
  assert_eq "write skew at SERIALIZABLE: no anomaly" "false" "$WS_SER_ANOMALY"
  assert_eq "write skew at SERIALIZABLE: the second transaction aborted with 40001" "aborted_40001" "$WS_SER_SECOND"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
