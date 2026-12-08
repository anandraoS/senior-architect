#!/usr/bin/env bash
# Scenario ID      : S03-12
# Title            : PostgreSQL versus MongoDB replica-set variant - transactional invariants versus a deliberate partial failure
# Status           : UNVERIFIED. Everything below that touches MongoDB (image, keyfile, replica-set initialisation, driver, transaction
#                    behaviour, the transfer engine, the reconciliation) was generated and never executed (checks C-13, C-14; limitations
#                    16 and 17). No claim here that MongoDB lacks ACID: multi-document transactions work on a replica set.
# Business impact  : Some teams ask "could the ledger live in a document database?". A document store can keep the same invariants when the
#                    debit, the credit, the transfer and the two ledger documents are written in ONE multi-document transaction. Without the
#                    transaction (transactional=false: independent writes) a crash between the debit and the credit leaves money missing
#                    and only the reconciliation notices. This scenario shows both, deterministically.
# Prerequisites    : The MongoDB profile must be running: bash scripts/db-up.sh --mongo   (UNVERIFIED; generates the Mongo secrets under .run/ and
#                    waits for the replica set). If the container pocketbank-w03-mongo is not running, the scenario prints
#                    'SKIPPED: mongo profile not running', records that in its result file, prints NO PASS lines, prints the final line
#                    'scenario_result=SKIPPED assertions=0 failed=0' and exits with status 0 (run-scenario.sh all lists it as SKIPPED, not PASS).
#                    Otherwise: Java 21, Docker, Maven, ports 20301/20302/20303 free. The scenario RESTARTS the application with the mongo adapter
#                    in lab mode itself and restarts it with --persistence jdbc at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-12   or   bash scenarios/S03-12.sh)
# Commands         : restart_app --lab --persistence mongo ; fixture_reset ;
#                    healthy transfer, replay, insufficient funds (all through POST /transfers),
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT" (transactional default: nothing changes),
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT","transactional":false (the debit stays: reconciliation NOT ok),
#                    TransferClient --transfers 100 --concurrency 10 --mode mixed (mongoTransient counter reported),
#                    restart_app --persistence jdbc
# Configuration key to change : pocketbank.persistence=mongo (start.sh --persistence mongo), pocketbank.mongo.uri / database (the password comes
#                    from the environment, never from the URI), request field transactional (lab only).
# Assertions       : 22 fixed assertions: persistence and non-transactional support (2), healthy transfer (4), replay (2), insufficient funds (3),
#                    transactional injected failure (4), non-transactional injected failure (4), concurrent run (2), restoring jdbc (1).
#                    The concurrent run asserts invariants only; the mongoTransient counter and the tally are REPORTED.
# Predicted outcome (UNVERIFIED, PREDICTED): the transactional failure answers 500 injected_failure and both balances stay at 1000000 (the
#                    transaction aborts, nothing becomes visible). The non-transactional failure also answers 500 injected_failure, but the debit
#                    is already written: ACC-A shows 950000, ACC-B 1000000, the total is 1950000 and the ledger is empty, so the reconciliation reports
#                    ok=false (INV-TOTAL and INV-LEDGER broken). That part is deterministic BY CONSTRUCTION (two independent writes, the failure is injected
#                    between them), but it is still unverified until the Mongo engine runs. The concurrent run shows WriteConflict retries
#                    (mongoTransient) on the two hot accounts; some requests may exhaust their attempts (503 try_again, money not moved).
# Diagnostic hypotheses: a failed app start usually means the replica set was not initialised or the keyfile/credentials are wrong (check the application log in
#                    .run/logs and 'bash scripts/db.sh mongo'); a transactional failure that leaves the debit means the session was not used for
#                    all writes; a non-transactional failure that leaves the books balanced means the injection point is after the credit.
# Fix              : keep every write of a transfer inside one ClientSession.withTransaction callback (readConcern snapshot, writeConcern majority), retry
#                    TransientTransactionError, and run the reconciliation as an audit job.
# Rollback         : the fixture reset at the end of the non-transactional part heals the books (it truncates and re-seeds); bash scripts/seed.sh does the same.
# Cleanup          : the trap restarts the application in default mode (jdbc) and kills background jobs. The MongoDB container keeps running: bash scripts/reset.sh --yes removes it.
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application starts), or one second when the scenario is skipped.
# Production adaptation: a document database can hold a ledger only with multi-document transactions (replica set), a dedicated least-privilege role (not root),
#                    an immutable append-only ledger enforced by permissions, and the same reconciliation job; weigh that against what a relational schema gives for free.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-12)"
status=0
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-12 PostgreSQL versus MongoDB replica-set variant (UNVERIFIED) =="
  MONGO_RUNNING="$(docker inspect --format '{{.State.Running}}' pocketbank-w03-mongo 2>/dev/null || true)"
  if [ "$MONGO_RUNNING" != "true" ]; then
    echo "SKIPPED: mongo profile not running"
    echo "S03-12 was skipped: the container pocketbank-w03-mongo is not running (state: ${MONGO_RUNNING:-absent}). No assertion was evaluated and no PASS line is printed."
    echo "To run it: bash scripts/db-up.sh --mongo   (UNVERIFIED), then bash scenarios/S03-12.sh"
    # machine-readable verdict: SKIPPED is neither PASS nor FAIL (scripts/run-scenario.sh all lists it as SKIPPED)
    echo "scenario_result=SKIPPED assertions=0 failed=0"
    exit 0
  fi
  echo "Expectations are PREDICTIONS and the whole MongoDB variant is UNVERIFIED; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  RESTARTED=1
  restart_app --lab --persistence mongo || { echo "restart_app --lab --persistence mongo failed (is the replica set initialised? see .run/logs and scripts/db.sh mongo)"; exit 1; }
  refresh_urls
  wait_ready 90 || { echo "application is not ready after the restart with the mongo adapter"; exit 1; }
  http_call "$BASE_URL/lab/persistence"
  LABP="$HTTP_BODY"
  echo "lab/persistence: HTTP $HTTP_CODE $LABP"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (driver connections, first transaction), then a clean fixture
  w=1
  while [ "$w" -le 3 ]; do
    transfer_as "$(idem_key s0312-warm "$w")" ACC-A ACC-B 100
    w=$((w + 1))
  done

  echo
  echo "-- step 1: healthy transfer and replay --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  transfer_as "$(idem_key s0312-pay 1)" ACC-A ACC-B 50000
  H_CODE="$HTTP_CODE"; H_BODY="$HTTP_BODY"
  echo "transfer: HTTP $H_CODE $H_BODY"
  H_A="$(acct_balance ACC-A)" || true
  H_B="$(acct_balance ACC-B)" || true
  echo "balances: ACC-A=$H_A ACC-B=$H_B"
  transfer_as "$(idem_key s0312-pay 1)" ACC-A ACC-B 50000
  R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
  echo "replay: HTTP $R_CODE $R_BODY"

  echo
  echo "-- step 2: insufficient funds --"
  fixture_reset 100000 2 >/dev/null || { echo "fixture reset failed"; exit 1; }
  transfer_as "$(idem_key s0312-poor 1)" ACC-A ACC-B 150000
  I_CODE="$HTTP_CODE"; I_BODY="$HTTP_BODY"
  echo "overdraft attempt: HTTP $I_CODE $I_BODY"
  I_A="$(acct_balance ACC-A)" || true
  I_RECON="$(reconcile_ok)" || true
  echo "ACC-A=$I_A reconcile_ok=$I_RECON"

  echo
  echo "-- step 3: injected failure AFTER_DEBIT, transactional default (nothing may change) --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0312-tx 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_DEBIT"'
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "transactional failure: HTTP $T_CODE $T_BODY"
  T_A="$(acct_balance ACC-A)" || true
  T_B="$(acct_balance ACC-B)" || true
  T_RECON="$(reconcile_ok)" || true
  echo "ACC-A=$T_A ACC-B=$T_B reconcile_ok=$T_RECON"

  echo
  echo "-- step 4: injected failure AFTER_DEBIT with \"transactional\":false (the debit stays; the books are broken ON PURPOSE) --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0312-nontx 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_DEBIT","transactional":false'
  N_CODE="$HTTP_CODE"; N_BODY="$HTTP_BODY"
  echo "non-transactional failure: HTTP $N_CODE $N_BODY"
  N_A="$(acct_balance ACC-A)" || true
  N_B="$(acct_balance ACC-B)" || true
  # reconcile_state (true | false | unavailable): the assertion below needs a DEFINITE false; a failed request is 'unavailable' and fails it
  N_RECON="$(reconcile_state)" || true
  N_TOTAL="$(total_balance)" || true
  echo "reconciliation: $(api_get "$BASE_URL/audit/reconciliation" || true)"
  echo "ACC-A=$N_A ACC-B=$N_B total=$N_TOTAL reconcile_state=$N_RECON"
  if [ "$N_RECON" = "unavailable" ]; then
    echo "NOTE: GET /audit/reconciliation was unavailable (failed request or no report): the 'reconciliation is NOT ok' assertion below FAILS instead of being counted as reproduced."
  fi
  # heal the books for the next step (the reset truncates the ledger and re-seeds the accounts)
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "-- step 5: 100 concurrent mixed transfers (transactional default) --"
  stats_reset || { echo "stats reset failed"; exit 1; }
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
    --seed 312 --key-prefix "s0312-mx-$RUN_ID" --expected-total 2000000)" || true
  echo "$CLIENT_OUT"
  C_RECON="$(reconcile_ok)" || true
  MONGO_TRANSIENT="$(stat mongoTransient || true)"
  EXHAUSTED="$(stat exhausted || true)"
  echo "reconcile_ok=$C_RECON mongoTransient=$MONGO_TRANSIENT exhausted=$EXHAUSTED"
  echo "REPORT: committed=$(kv_or_zero "$CLIENT_OUT" committed) insufficient=$(kv_or_zero "$CLIENT_OUT" insufficient) try_again=$(kv_or_zero "$CLIENT_OUT" try_again) attempts_total=$(kv "$CLIENT_OUT" attempts_total) elapsed_ms=$(kv "$CLIENT_OUT" elapsed_ms) (REPORT ONLY, no performance claim)"

  echo
  echo "-- restoring the default adapter (jdbc) --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app --persistence jdbc ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "jdbc adapter restored"
  else
    RESTORED="failed"
    echo "restart_app --persistence jdbc failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Assertions (all UNVERIFIED until the Mongo variant has been executed) =="
  assert_eq "the active adapter is mongo" "mongo" "$(json_val "$LABP" persistence)"
  assert_eq "the mongo adapter supports non-transactional writes" "true" "$(json_val "$LABP" supportsNonTransactional)"
  assert_eq "healthy transfer answers 201" "201" "$H_CODE"
  assert_eq "healthy transfer: replayed is false" "false" "$(json_val "$H_BODY" replayed)"
  assert_eq "healthy transfer: ACC-A 950000" "950000" "$H_A"
  assert_eq "healthy transfer: ACC-B 1050000" "1050000" "$H_B"
  assert_eq "replay answers 200" "200" "$R_CODE"
  assert_eq "replay: replayed is true" "true" "$(json_val "$R_BODY" replayed)"
  assert_eq "overdraft answers 422" "422" "$I_CODE"
  assert_eq "overdraft error code" "insufficient_funds" "$(json_val "$I_BODY" error)"
  assert_eq "overdraft changed nothing (ACC-A 100000)" "100000" "$I_A"
  assert_eq "transactional injected failure answers 500" "500" "$T_CODE"
  assert_eq "transactional injected failure: error code" "injected_failure" "$(json_val "$T_BODY" error)"
  assert_eq "transactional injected failure: balances unchanged" "1000000:1000000" "$T_A:$T_B"
  assert_eq "transactional injected failure: reconciliation ok" "true" "$T_RECON"
  assert_eq "non-transactional injected failure answers 500" "500" "$N_CODE"
  assert_eq "non-transactional: the debit stayed (ACC-A 950000, ACC-B 1000000)" "950000:1000000" "$N_A:$N_B"
  assert_eq "non-transactional: reconciliation state is false, i.e. a definite NOT ok (INV-LEDGER / INV-TOTAL broken; unavailable fails)" "false" "$N_RECON"
  assert_ne "non-transactional: the total is no longer 2000000 (INV-TOTAL broken)" "2000000" "$N_TOTAL"
  assert_eq "concurrent run: reconciliation ok" "true" "$C_RECON"
  assert_eq "concurrent run: client total_ok" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "default adapter (jdbc) restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
