#!/usr/bin/env bash
# Scenario ID      : S08-01
# Title            : The story on both apps: earn 100, redeem 30, balance 70; the event-sourced app can also replay the past, the CRUD baseline cannot
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Member M1 earns 100 points (version 1) and redeems 30 (version 2). Whatever the internal structure of the wallet (an append-only
#                    event stream with an asynchronous read model, or one mutable balance row), the member must see the same business result:
#                    wallet balance 70 at version 2, a history of two entries with balanceAfter 100 and 70, and a /balance read that reaches
#                    70 / asOfVersion 2 / stale false (the event-sourced read model catches up asynchronously, the baseline is always current).
#                    Only the event-sourced app can answer "what was the balance as of version 1" (100) and "as of version 0" (0); the baseline
#                    answers 501 not_supported. /lab/events shows exactly two stored events with the current (schema v2) payloads.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself through start_app (always --lab, in-memory storage,
#                    automatic projection) and stops them again in its EXIT trap, also on failure or Ctrl-C.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-01   or   bash scenarios/S08-01.sh)
# Commands         : start_app eventsourced ; start_app crud ; per app: lab_reset ; GET /lab/info ; POST /api/v1/members/M1/earn (c-0001, 100) ;
#                    POST .../redeem (c-0002, 30) ; GET .../wallet ; await_projection M1 2 ; GET .../balance ; GET .../history ;
#                    eventsourced: GET /lab/events, GET .../wallet?asOfVersion=1 and =0 ; crud: GET .../wallet?asOfVersion=1
# Assertions       : 38 fixed assertions = 2 apps x 13 + 9 (event-sourced extras) + 2 (crud extras) + 1 (parity).
#                    Per app (13): /lab/info names the application (1); the earn answers 201 (1) and its raw body is exactly
#                    {"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100} (1; on the baseline the
#                    eventId is only checked against TX-nnnnnn); the redeem answers 201 (1) with the body EV-000002 (baseline TX-nnnnnn), version 2,
#                    PointsRedeemed, 30, balance 70 (1); /wallet balance 70 (1) and version 2
#                    (1); the read model catches up to version 2 within the bounded wait (1); /balance balance 70 (1), asOfVersion 2 (1), stale
#                    false (1); /history balanceAfter values are 100,70 (1) and the types in order are PointsEarned,PointsRedeemed (1).
#                    Event-sourced extras (9): /lab/events holds exactly 2 events (1); the raw payloads are {"points":100,"reason":"UNSPECIFIED"}
#                    (1) and {"points":30,"reason":"UNSPECIFIED"} (1); both schemaVersion values are 2 (1); wallet?asOfVersion=1 answers 200 (1)
#                    with balance 100 (1) and version 1 (1); wallet?asOfVersion=0 gives balance 0 (1) and version 0 (1). CRUD extras (2):
#                    wallet?asOfVersion=1 answers 501 (1) with error not_supported (1). Parity (1, for the second app): the raw /wallet body of
#                    the baseline equals the one of the event-sourced app.
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): both apps give balance 70 at version 2 with identical /wallet bodies; the event-sourced app also
#                    answers 100 for version 1 and 0 for version 0 and holds exactly two v2 events; the baseline refuses time travel with 501.
# Diagnostic hypotheses: balance 0 / stale true for a long time on the event-sourced app means the projection worker is not running (see
#                    .run/eventsourced.log and GET /lab/projection/status); a 201 with another eventId means the lab reset did not restart the
#                    position counter; a wrong balanceAfter means the projector computed the balance from the wrong base.
# Fix              : keep the HTTP contract of the brief (section 3) identical in both apps and re-run the shared contract suites (scripts/test.sh).
# Rollback         : n/a (the lab reset restores an empty ledger; nothing outside .run/ is written).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-01 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-01 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-01)"
status=0
{
  STARTED=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }

  echo "== S08-01 the story on the event-sourced app and on the CRUD baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  FIRST_WALLET=""
  N=0
  for A in eventsourced crud; do
    N=$((N + 1))
    # The exact event ids are only pinned for the event-sourced app (EV-000001, EV-000002); the baseline numbers its transactions
    # TX-nnnnnn from its own counter, so there only the pattern is asserted.
    if [ "$A" = "eventsourced" ]; then ID1="EV-000001"; ID2="EV-000002"; else ID1="TX-[0-9]{6}"; ID2="TX-[0-9]{6}"; fi
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"
    api "$A" GET /lab/info
    assert_eq "$A: /lab/info names the application" "$A" "$(json_val "$HTTP_BODY" application)"

    earn "$A" M1 c-0001 100
    E_CODE="$HTTP_CODE"
    E_BODY="$HTTP_BODY"
    echo "earn 100: HTTP $E_CODE $E_BODY"
    redeem "$A" M1 c-0002 30
    R_CODE="$HTTP_CODE"
    R_BODY="$HTTP_BODY"
    echo "redeem 30: HTTP $R_CODE $R_BODY"
    assert_eq "$A: the earn answers 201" "201" "$E_CODE"
    assert_contains "$A: earn body keeps the contract field order and values" "$E_BODY" "^\{\"memberId\":\"M1\",\"eventId\":\"$ID1\",\"version\":1,\"type\":\"PointsEarned\",\"points\":100,\"balance\":100\}\$"
    assert_eq "$A: the redeem answers 201" "201" "$R_CODE"
    assert_contains "$A: redeem body keeps the contract field order and values" "$R_BODY" "^\{\"memberId\":\"M1\",\"eventId\":\"$ID2\",\"version\":2,\"type\":\"PointsRedeemed\",\"points\":30,\"balance\":70\}\$"

    # /wallet is strongly consistent: it is right at once, even on the event-sourced app (snapshot plus tail, never the read model).
    api "$A" GET /api/v1/members/M1/wallet
    W_BODY="$HTTP_BODY"
    echo "wallet: HTTP $HTTP_CODE $W_BODY"
    assert_eq "$A: wallet balance" "70" "$(json_val "$W_BODY" balance)"
    assert_eq "$A: wallet version" "2" "$(json_val "$W_BODY" version)"

    # /balance and /history come from the read model: eventually consistent on the event-sourced app, so wait (bounded 5 s).
    if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
    assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"
    api "$A" GET /api/v1/members/M1/balance
    B_BODY="$HTTP_BODY"
    echo "balance: HTTP $HTTP_CODE $B_BODY"
    assert_eq "$A: balance from the read model" "70" "$(json_val "$B_BODY" balance)"
    assert_eq "$A: balance asOfVersion" "2" "$(json_val "$B_BODY" asOfVersion)"
    assert_eq "$A: balance is not stale" "false" "$(json_val "$B_BODY" stale)"
    api "$A" GET /api/v1/members/M1/history
    H_BODY="$HTTP_BODY"
    echo "history: HTTP $HTTP_CODE $H_BODY"
    assert_eq "$A: history balanceAfter values in version order" "100,70" "$(all_vals "$H_BODY" balanceAfter)"
    assert_eq "$A: history types in version order" "PointsEarned,PointsRedeemed" "$(all_vals "$H_BODY" type)"

    if [ "$A" = "eventsourced" ]; then
      echo
      echo "-- step 3: eventsourced, the stored events and time travel --"
      api "$A" GET "/lab/events?member=M1"
      EV_BODY="$HTTP_BODY"
      echo "events: HTTP $HTTP_CODE $EV_BODY"
      assert_eq "$A: exactly two events are stored" "2" "$(count_of "$EV_BODY" '"eventId":"EV-[0-9]{6}"')"
      assert_contains "$A: the first raw payload is a v2 PointsEarned" "$EV_BODY" '"payload":\{"points":100,"reason":"UNSPECIFIED"\}'
      assert_contains "$A: the second raw payload is a v2 PointsRedeemed" "$EV_BODY" '"payload":\{"points":30,"reason":"UNSPECIFIED"\}'
      assert_eq "$A: both events carry schemaVersion 2" "2,2" "$(all_vals "$EV_BODY" schemaVersion)"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
      T1_CODE="$HTTP_CODE"
      T1_BODY="$HTTP_BODY"
      echo "as of version 1: HTTP $T1_CODE $T1_BODY"
      assert_eq "$A: time travel to version 1 answers 200" "200" "$T1_CODE"
      assert_eq "$A: balance as of version 1" "100" "$(json_val "$T1_BODY" balance)"
      assert_eq "$A: version as of version 1" "1" "$(json_val "$T1_BODY" version)"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=0"
      T0_BODY="$HTTP_BODY"
      echo "as of version 0: HTTP $HTTP_CODE $T0_BODY"
      assert_eq "$A: balance as of version 0" "0" "$(json_val "$T0_BODY" balance)"
      assert_eq "$A: version as of version 0" "0" "$(json_val "$T0_BODY" version)"
      FIRST_WALLET="$W_BODY"
    else
      echo
      echo "-- step 3: crud, no time travel and the same wallet --"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
      echo "as of version 1: HTTP $HTTP_CODE $HTTP_BODY"
      assert_eq "$A: time travel answers 501" "501" "$HTTP_CODE"
      assert_eq "$A: time travel error code" "not_supported" "$(json_val "$HTTP_BODY" error)"
      assert_eq "$A: the wallet body equals the event-sourced app's" "$FIRST_WALLET" "$W_BODY"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
