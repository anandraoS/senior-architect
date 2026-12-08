# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-06` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S06-01.sh` | 122 | `4a1ff0ced2771f0be27996e37b5c76ee9d03c63932f1591023196eedb830d9c3` |
| 2 | `scenarios/S06-02.sh` | 106 | `45135bc207e8db01fb9e7ec33cc8b109dd633154c970fac85c43f3307b3730b6` |
| 3 | `scenarios/S06-03.sh` | 120 | `f4647c9180eabcaf1208c3c2e9f2d0e90e26067778cad5a97defba5d552c6d62` |
| 4 | `scenarios/S06-04.sh` | 182 | `3dbfeccde0f52c11017812492eff915706521ab7ca3db3672c3f53153947bb73` |
| 5 | `scenarios/S06-05.sh` | 131 | `29ad84ec13e6d564f24a5594b55fb8325be9ed0363e1102dd1ecb93775056c94` |
| 6 | `scenarios/S06-06.sh` | 135 | `14fcee87fb0d55606d6cd2bd3707789bb8193363bfc14910e0b1aa9ab22b4216` |
| 7 | `scenarios/S06-07.sh` | 145 | `1afb69a85023c83ffe08e6db54488b495a92babe0dc19d3ced77a1621fcd8008` |
| 8 | `scenarios/S06-08.sh` | 75 | `89103e349eee7499270b1c8fd8254cb1dfe16cb63c15ecb8b7e3438b3de927a3` |
| 9 | `scenarios/S06-09.sh` | 92 | `d29db12b08508ae0459fbe36cbd54161b67fd21fb8f393fd705cfd054bd87321` |
| 10 | `scenarios/S06-10.sh` | 133 | `c10f6c3fe3c3cfb2e30274e9b4f26e9d7adadd5eaa2b63e2e1890f7c05e848a6` |
| 11 | `scenarios/S06-11.sh` | 178 | `f970d0ab4b7c5ec264d8e457c010b4aef9704ed2b5a09bd9280b0e6c9176ea7c` |
| 12 | `scenarios/S06-12.sh` | 89 | `00202ad6d27c9a63eaaf8c8c5848baae6a7afbe63334a3eec3004d3ef53967ab` |
| 13 | `scripts/build.sh` | 52 | `350613200e1ec80cf06e67845674636926405f4922001cff24a66cac8e90db55` |
| 14 | `scripts/compare.sh` | 27 | `cb8cb64b0d1cd70b6afc0a9460fa5595740a28d5370747fd7382144ef14d5e86` |
| 15 | `scripts/db-down.sh` | 34 | `15436d077913d433f75fd29445b2285c351614a7bf3c8f31cbf3dc9d6db0171d` |
| 16 | `scripts/db-up.sh` | 79 | `4b8ff6bc49cc25714758c8db2519fe92d6c4d4165433562dd7c7f0eacf28bcae` |
| 17 | `scripts/health.sh` | 60 | `d498a4d82ba2dff1f8d1e2d213b7553d523b7c1964e8d4b254e5b1188e161393` |
| 18 | `scripts/lib.sh` | 858 | `d0b6fb74df3495ff5f7ca623b710191273a38cc5195006b93baa4584553e3f14` |
| 19 | `scripts/reset.sh` | 49 | `f3a0d89e2f0dfa1ee28620a8e2fa12f683690edb256e199ecb804cad07c51864` |
| 20 | `scripts/run-scenario.sh` | 142 | `95aa78d5f094c041174fa02906368e54c0079097f41284e8ec80020f5a22a893` |
| 21 | `scripts/start.sh` | 206 | `37bc503ae9c0c8e9dd6f467fc815883933addfe4215cd983e536d6ab94788c4c` |
| 22 | `scripts/stop.sh` | 26 | `fbeb23036b6be5cfb7f0110c93d34c127c3eb779812f15018b2d49e4da947c7f` |
| 23 | `scripts/test.sh` | 131 | `1066566a725290ba6f0928234b7df9f741aa0cfee3fbd4f914fb62268d121d49` |
| 24 | `scripts/tool.sh` | 19 | `78d6485d095f39c437dd4037b8c9dabdeb543673040f463ed407a8461ba95e39` |

## `scenarios/S06-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-01
# Title            : The standard transfer gives the same result in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Asha Rao (ACC-A) sends INR 100.00 to Bala Iyer (ACC-B). Whatever architecture a team picks (layered, clean, hexagonal,
#                    onion), the customer must see the same money movement: 1000.00 and 1000.00 before, 900.00 and 1100.00 after, the bank
#                    total unchanged at 2000.00, an audit that says "balanced", and a ledger with one DEBIT on the sender and one CREDIT on the
#                    receiver. This scenario drives the SAME HTTP calls against four independent applications and compares the outcomes.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and a running PostgreSQL (bash scripts/db-up.sh), because the
#                    layered variant supports only the jdbc adapter (brief section 1, ADR-003); clean, hexagonal and onion run with memory.
#                    Ports 20601..20604 free. The scenario starts the four variants itself (bash scripts/start.sh --variant V --lab, through
#                    start_variant) and stops them again in its EXIT trap, also on failure or Ctrl-C. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-01   or   bash scenarios/S06-01.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; GET /api/v1/accounts/{id} ; POST /api/v1/transfers (ACC-A to ACC-B, 10000) ;
#                    GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary ; GET /api/v1/accounts/{id}/ledger
# Configuration key to change : pocketbank.persistence (jdbc|memory) per variant; the transfer amount (10000 minor units) in this script.
# Assertions       : 58 fixed assertions = 4 variants x 13 + 6 parity assertions. Per variant (13): before ACC-A 100000 (1), before ACC-B 100000
#                    (1), transfer answers 201 (1), transferId is TRF-000001 after the reset (1), status COMPLETED (1), after ACC-A 90000 (1),
#                    after ACC-B 110000 (1), total of both accounts 200000 (1), audit balanced true (1), audit transfers 1 (1), audit
#                    ledgerEntries 2 (1), ACC-A ledger has exactly one DEBIT (1), ACC-B ledger has exactly one CREDIT (1). Parity (6): for each of
#                    the three variants after the first, the transfer signature (status, amount, both balances, id) equals the first variant's (1)
#                    and the audit body equals the first variant's (1).
# Predicted outcome (PREDICTED, not measured): all four variants answer 201 with transferId TRF-000001, balances 90000 and 110000, audit
#                    {"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":1,"ledgerEntries":2}.
# Diagnostic hypotheses: a variant start failure means a missing jar (bash scripts/build.sh all) or a busy port; transferId other than TRF-000001
#                    means /lab/reset did not restart the sequence; ledger counts of 0 mean the ledger entries were not written in the same
#                    unit of work; a parity failure names the first variant that differs: compare its TransferService/Interactor/Policy code.
# Fix              : keep the transfer rules in one place per variant and the contract (brief section 3) identical; re-run the contract suite.
# Rollback         : n/a (the lab reset restores the fixture; nothing outside .run/ is written).
# Cleanup          : the trap stops every variant this scenario started (stop_variant). Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: run the same black-box calls against each candidate service in a staging environment before a migration between styles.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-01 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-01)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
{
  STARTED=""
  # begin_variant <V> [persistence]: stop a leftover instance, remember it for the trap, start it (lab mode on).
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S06-01 the standard transfer on all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""
  FIRST_AUDIT=""

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V --"
    lab_reset "$V"
    B_A="$(balance "$V" ACC-A || true)"
    B_B="$(balance "$V" ACC-B || true)"
    echo "before: ACC-A=${B_A:-?} ACC-B=${B_B:-?}"
    transfer "$V" "$(idem_key s0601 "$N")" ACC-A ACC-B 10000
    T_CODE="$HTTP_CODE"
    T_BODY="$HTTP_BODY"
    T_ID="$(json_val "$T_BODY" transferId)"
    T_STATUS="$(json_val "$T_BODY" status)"
    echo "transfer: HTTP $T_CODE $T_BODY"
    A_A="$(balance "$V" ACC-A || true)"
    A_B="$(balance "$V" ACC-B || true)"
    echo "after : ACC-A=${A_A:-?} ACC-B=${A_B:-?}"
    if is_int "$A_A" && is_int "$A_B"; then TOTAL=$((A_A + A_B)); else TOTAL=""; fi
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit : $AUD_BODY"
    api "$V" GET /api/v1/accounts/ACC-A/ledger
    L_DEBIT="$(count_of "$HTTP_BODY" '"direction" *: *"DEBIT"')"
    echo "ledger ACC-A: $HTTP_BODY"
    api "$V" GET /api/v1/accounts/ACC-B/ledger
    L_CREDIT="$(count_of "$HTTP_BODY" '"direction" *: *"CREDIT"')"
    echo "ledger ACC-B: $HTTP_BODY"
    SIG="$T_CODE|$T_STATUS|$(json_val "$T_BODY" amountMinor)|$(json_val "$T_BODY" fromBalanceMinor)|$(json_val "$T_BODY" toBalanceMinor)|$T_ID"

    assert_eq "$V: before, ACC-A balance" "100000" "$B_A"
    assert_eq "$V: before, ACC-B balance" "100000" "$B_B"
    assert_eq "$V: the transfer answers 201" "201" "$T_CODE"
    assert_eq "$V: transferId after a lab reset" "TRF-000001" "$T_ID"
    assert_eq "$V: transfer status" "COMPLETED" "$T_STATUS"
    assert_eq "$V: after, ACC-A balance" "90000" "$A_A"
    assert_eq "$V: after, ACC-B balance" "110000" "$A_B"
    assert_eq "$V: the total of both accounts is unchanged" "200000" "$TOTAL"
    assert_eq "$V: audit says balanced" "true" "$(json_val "$AUD_BODY" balanced)"
    assert_eq "$V: audit counts one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: audit counts two ledger entries" "2" "$(json_val "$AUD_BODY" ledgerEntries)"
    assert_eq "$V: the ACC-A ledger has exactly one DEBIT" "1" "$L_DEBIT"
    assert_eq "$V: the ACC-B ledger has exactly one CREDIT" "1" "$L_CREDIT"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
      FIRST_AUDIT="$AUD_BODY"
    else
      assert_eq "$V: transfer signature equals $FIRST_V" "$FIRST_SIG" "$SIG"
      assert_eq "$V: audit body equals $FIRST_V" "$FIRST_AUDIT" "$AUD_BODY"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-02.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-02
# Title            : A failure in the middle of a transfer leaves no trace, in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : If the system fails after taking INR 100.00 from Asha but before giving it to Bala (or after both sides were written but
#                    before the commit), the bank must not lose or invent money and must not leave half a transfer behind. Each architecture
#                    puts the transaction boundary in a different place (service annotation, use case port, decorator, unit of work); the
#                    customer-visible result must be the same: HTTP 500 transfer_failed, both balances unchanged, no transfer, no ledger
#                    entry, and a retry with the SAME idempotency key (after the failure is cleared) succeeds.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory (snapshot rollback). Ports 20601..20604
#                    free. The scenario starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-02   or   bash scenarios/S06-02.sh)
# Commands         : start_variant V (x4) ; per variant and per failure point (AFTER_DEBIT, AFTER_CREDIT): lab_reset ; lab_failure V AT ;
#                    POST /api/v1/transfers ; GET /api/v1/accounts/{id} ; GET /api/v1/transfers/TRF-000001 ; GET /api/v1/audit/summary ;
#                    lab_failure V NONE ; POST /api/v1/transfers (same key) ; GET /api/v1/accounts/{id}
# Configuration key to change : the FaultPoint seam (ADR-011), POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT.
# Assertions       : 88 fixed assertions = 4 variants x 2 failure points x 11. Per run (11): the failed transfer answers 500 (1), error code
#                    transfer_failed (1), the body shows no exception class, package or file name (1), ACC-A still 100000 (1), ACC-B still
#                    100000 (1), GET /api/v1/transfers/TRF-000001 answers 404 (1), audit transfers 0 (1), audit ledgerEntries 0 (1), the retry
#                    with the same key after NONE answers 201 (1), then ACC-A 90000 (1) and ACC-B 110000 (1).
# Predicted outcome (PREDICTED, not measured): every variant rolls back completely at both points (memory: snapshot restore; jdbc: database
#                    transaction); the retry succeeds because the key was rolled back together with the transfer.
# Diagnostic hypotheses: balances changed after the 500 means the exception was swallowed inside the transaction scope or the snapshot was not
#                    restored; ledgerEntries above 0 with unchanged balances means the ledger write sits outside the unit of work; a retry that
#                    answers 200 or 422 means the idempotency key survived the rollback; an exception name in the body is a mapping defect.
# Fix              : let the exception propagate out of the transaction scope, map it once in the web layer to transfer_failed, and keep the
#                    idempotency record inside the same transaction as the money movement.
# Rollback         : n/a (the lab reset restores the fixture; the failure point is set back to NONE by each run and by the reset).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: fault injection at named seams in a staging environment, plus a database-level test that kills the connection mid-transaction.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-02 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-02)"
status=0
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S06-02 rollback on an injected failure, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done

  N=0
  for V in $VARIANTS; do
    for AT in AFTER_DEBIT AFTER_CREDIT; do
      N=$((N + 1))
      echo
      echo "-- step 2.$N: $V, failure at $AT --"
      lab_reset "$V"
      lab_failure "$V" "$AT"
      KEY="$(idem_key s0602 "$N")"
      transfer "$V" "$KEY" ACC-A ACC-B 10000
      F_CODE="$HTTP_CODE"
      F_BODY="$HTTP_BODY"
      echo "failed transfer: HTTP $F_CODE $F_BODY"
      R_A="$(balance "$V" ACC-A || true)"
      R_B="$(balance "$V" ACC-B || true)"
      echo "balances after the failure: ACC-A=${R_A:-?} ACC-B=${R_B:-?}"
      api "$V" GET /api/v1/transfers/TRF-000001
      L_CODE="$HTTP_CODE"
      api "$V" GET /api/v1/audit/summary
      AUD_BODY="$HTTP_BODY"
      echo "audit after the failure: $AUD_BODY"
      lab_failure "$V" NONE
      transfer "$V" "$KEY" ACC-A ACC-B 10000
      Y_CODE="$HTTP_CODE"
      echo "retry with the same key: HTTP $Y_CODE $HTTP_BODY"
      Y_A="$(balance "$V" ACC-A || true)"
      Y_B="$(balance "$V" ACC-B || true)"
      echo "balances after the retry: ACC-A=${Y_A:-?} ACC-B=${Y_B:-?}"

      assert_eq "$V/$AT: the failed transfer answers 500" "500" "$F_CODE"
      assert_eq "$V/$AT: error code" "transfer_failed" "$(json_val "$F_BODY" error)"
      assert_not_contains "$V/$AT: the body shows no exception class or file name" "$F_BODY" 'Exception|com\.senior|\.java'
      assert_eq "$V/$AT: ACC-A is unchanged" "100000" "$R_A"
      assert_eq "$V/$AT: ACC-B is unchanged" "100000" "$R_B"
      assert_eq "$V/$AT: no transfer row exists (TRF-000001 answers 404)" "404" "$L_CODE"
      assert_eq "$V/$AT: audit counts no transfer" "0" "$(json_val "$AUD_BODY" transfers)"
      assert_eq "$V/$AT: audit counts no ledger entry" "0" "$(json_val "$AUD_BODY" ledgerEntries)"
      assert_eq "$V/$AT: the retry with the same key answers 201" "201" "$Y_CODE"
      assert_eq "$V/$AT: after the retry ACC-A" "90000" "$Y_A"
      assert_eq "$V/$AT: after the retry ACC-B" "110000" "$Y_B"
    done
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-03
# Title            : Idempotency behaves identically in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A mobile app retries a transfer after a lost response. The bank must answer the retry with the ORIGINAL result and move no
#                    money a second time (200 plus the header Idempotent-Replay: true), and must refuse a DIFFERENT request that reuses the same
#                    key (422 idempotency_key_reused). The four architectures keep the fingerprint check in different layers; the customer must
#                    not be able to tell.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory. Ports 20601..20604 free. The scenario
#                    starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-03   or   bash scenarios/S06-03.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; POST /api/v1/transfers (key K, ACC-A to ACC-B, 10000) twice ;
#                    POST (key K, amount 20000) ; POST (key K, ACC-B to ACC-A, 10000) ; GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary
# Configuration key to change : the request fingerprint SHA-256 of from|to|amount (ADR-012) in each variant's hasher.
# Assertions       : 55 fixed assertions = 4 variants x 13 + 3 parity assertions. Per variant (13): the first request answers 201 (1) and has no
#                    Idempotent-Replay header (1); the replay answers 200 (1), carries Idempotent-Replay: true (1) and has the same body as the
#                    first answer (1); ACC-A 90000 (1) and ACC-B 110000 (1) after the replay; the same key with amount 20000 answers 422 (1) with
#                    idempotency_key_reused (1); the same key with the accounts swapped answers 422 (1) with idempotency_key_reused (1); ACC-A
#                    still 90000 after both refusals (1); audit transfers 1 (1). Parity (3): for each variant after the first, the signature
#                    (replay status, reuse status and code, swapped status and code) equals the first variant's.
# Predicted outcome (PREDICTED, not measured): 201, 200 with the replay header and an identical body, 422 idempotency_key_reused twice, balances
#                    90000 and 110000, one transfer in the audit.
# Diagnostic hypotheses: a second movement of money (ACC-A 80000) means the replay path re-executed the transfer; a replay body that differs
#                    only in createdAt means the body is rebuilt instead of read from the stored transfer; 201 instead of 422 for the swapped
#                    accounts means the fingerprint ignores the account order.
# Fix              : compare the stored request hash inside the same transaction before any account is touched, and answer a replay from the
#                    stored transfer row.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: scope keys per caller and endpoint, give them an expiry, and store the full original response.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-03 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-03)"
status=0
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S06-03 idempotency parity, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V --"
    lab_reset "$V"
    KEY="$(idem_key s0603 "$N")"
    transfer "$V" "$KEY" ACC-A ACC-B 10000
    F_CODE="$HTTP_CODE"
    F_BODY="$HTTP_BODY"
    F_HEADERS="$HTTP_HEADERS"
    echo "first request : HTTP $F_CODE $F_BODY"
    transfer "$V" "$KEY" ACC-A ACC-B 10000
    R_CODE="$HTTP_CODE"
    R_BODY="$HTTP_BODY"
    R_HEADERS="$HTTP_HEADERS"
    echo "replay        : HTTP $R_CODE $R_BODY"
    P_A="$(balance "$V" ACC-A || true)"
    P_B="$(balance "$V" ACC-B || true)"
    echo "balances after the replay: ACC-A=${P_A:-?} ACC-B=${P_B:-?}"
    transfer "$V" "$KEY" ACC-A ACC-B 20000
    K_CODE="$HTTP_CODE"
    K_ERR="$(json_val "$HTTP_BODY" error)"
    echo "same key, amount 20000: HTTP $K_CODE error=${K_ERR:-?}"
    transfer "$V" "$KEY" ACC-B ACC-A 10000
    S_CODE="$HTTP_CODE"
    S_ERR="$(json_val "$HTTP_BODY" error)"
    echo "same key, accounts swapped: HTTP $S_CODE error=${S_ERR:-?}"
    U_A="$(balance "$V" ACC-A || true)"
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit: $AUD_BODY"
    SIG="$R_CODE|$K_CODE:$K_ERR|$S_CODE:$S_ERR"

    assert_eq "$V: the first request answers 201" "201" "$F_CODE"
    assert_not_contains "$V: the first answer has no Idempotent-Replay header" "$F_HEADERS" '^[Ii]dempotent-[Rr]eplay:'
    assert_eq "$V: the replay answers 200" "200" "$R_CODE"
    assert_contains "$V: the replay carries Idempotent-Replay: true" "$R_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
    assert_eq "$V: the replay body equals the first body" "$F_BODY" "$R_BODY"
    assert_eq "$V: ACC-A after the replay" "90000" "$P_A"
    assert_eq "$V: ACC-B after the replay" "110000" "$P_B"
    assert_eq "$V: the same key with another amount answers 422" "422" "$K_CODE"
    assert_eq "$V: error code for another amount" "idempotency_key_reused" "$K_ERR"
    assert_eq "$V: the same key with swapped accounts answers 422" "422" "$S_CODE"
    assert_eq "$V: error code for swapped accounts" "idempotency_key_reused" "$S_ERR"
    assert_eq "$V: ACC-A is still 90000 after both refusals" "90000" "$U_A"
    assert_eq "$V: audit counts one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
    else
      assert_eq "$V: idempotency signature equals $FIRST_V" "$FIRST_SIG" "$SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-04
# Title            : Invalid requests are refused the same way in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Client teams write one error handler. If the layered service answers a bad idempotency key with 400 and the onion service with
#                    422, or one variant leaks a framework error page, every client needs special cases. The shared contract fixes status and
#                    error code for 34 kinds of invalid request and an error body of exactly three fields (status, error, message, in that
#                    order). This scenario sends the same table of bad requests to each variant and checks status, code, body shape, and that no
#                    money moved.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory. Ports 20601..20604 free. The scenario
#                    starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-04   or   bash scenarios/S06-04.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; the 34 requests of the table below (GET account, ledger, transfer lookups,
#                    POST /api/v1/transfers with bad key, bad JSON, bad amount, unknown account, wrong media type, unknown path, wrong method,
#                    POST /lab/failure?at=BOGUS) ; GET /api/v1/audit/summary ; GET /api/v1/accounts/ACC-A
# Configuration key to change : the error mapping (ApiExceptionHandler) and the strict JSON reading of each variant's web adapter (ADR-013).
# Assertions       : 419 fixed assertions = 4 variants x 104 + 3 parity assertions. Per variant: 34 cases x 3 (HTTP status (1), error code (1),
#                    body is exactly {"status":<code>,"error":"<code>","message":"..."} (1)) = 102, plus audit transfers 0 (1) and ACC-A still
#                    100000 (1). Parity (3): for each variant after the first, the concatenated list of (status:error) of all 34 cases equals
#                    the first variant's.
#                    The 34 cases (status error): 1 account id bad_id (400 invalid_account_id); 2 account ACC-ZZ (404 account_not_found); 3 ledger
#                    of bad_id (400 invalid_account_id); 4 ledger of ACC-ZZ (404 account_not_found); 5 transfer TRF-999999 (404
#                    transfer_not_found); 6 transfer id notanid (404 transfer_not_found); 7 key header missing (400 idempotency_key_required);
#                    8 key too short (400 invalid_idempotency_key); 9 key with spaces (400 invalid_idempotency_key); 10 key of 65 characters (400
#                    invalid_idempotency_key); 11 malformed JSON; 12 trailing tokens; 13 unknown property; 14 duplicate property; 15 amount as a
#                    string; 16 amount with a fraction; 17 amount with an exponent; 18 amount beyond the long range; 19 missing field; 20 empty
#                    body (all 400 invalid_request); 21 bad key AND bad body (400 invalid_request, the body is judged first); 22 amount 0; 23
#                    amount -5; 24 amount 100000001 (422 invalid_amount); 25 same account (422 same_account); 26 unknown sender; 27 unknown
#                    receiver; 28 account id bad_id (404 account_not_found); 29 amount 100001 above the balance (422 insufficient_funds);
#                    30 text/plain (415 unsupported_media_type); 31 application/json with charset ISO-8859-1 (415 unsupported_media_type);
#                    32 unknown path (404 not_found); 33 DELETE /api/v1/accounts (405 method_not_allowed); 34 lab failure point BOGUS (400
#                    invalid_request).
# Predicted outcome (PREDICTED, not measured): all four variants answer every case identically; the audit still counts 0 transfers.
# Diagnostic hypotheses: a 500 or an HTML body for cases 11 to 20 means the variant relies on the framework's lenient JSON conversion instead of
#                    the strict reader; 400 instead of 404 in case 28 means the account regex is applied in the wrong place for POST; 200 in
#                    case 17 or 18 means the amount is read through a double or truncated; a body with a fourth field or another field order
#                    means the error record is not the single ApiError.
# Fix              : read POST bodies as a JsonNode tree with a strict mapper, check types from the tree, and map every framework exception to
#                    the one error body in one handler.
# Rollback         : n/a (the scenario moves no money).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 3 minutes (four JVM starts, 4 x 34 requests).
# Production adaptation: generate this table from the API specification and run it as a consumer-driven contract test in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-04 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-04)"
status=0
# tb <from> <to> <amount>: a well-formed transfer body.
tb() { printf '{"fromAccount":"%s","toAccount":"%s","amountMinor":%s}' "$1" "$2" "$3"; }
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # expect <label> <status> <error>: three assertions on the last HTTP result, and the (status:error) pair is appended to SIG.
  expect() {
    assert_eq "$V: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$V: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$V: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
    SIG="$SIG|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
  }

  echo "== S06-04 validation and error parity, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""
  LONGKEY="$(printf '%065d' 0)"

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V (34 invalid requests) --"
    lab_reset "$V"
    GK="$(idem_key s0604 "$N")"
    URL="$(url_of "$V")"
    SIG=""

    api "$V" GET /api/v1/accounts/bad_id
    expect "01 account id bad_id" 400 invalid_account_id
    api "$V" GET /api/v1/accounts/ACC-ZZ
    expect "02 unknown account" 404 account_not_found
    api "$V" GET /api/v1/accounts/bad_id/ledger
    expect "03 ledger of bad_id" 400 invalid_account_id
    api "$V" GET /api/v1/accounts/ACC-ZZ/ledger
    expect "04 ledger of an unknown account" 404 account_not_found
    api "$V" GET /api/v1/transfers/TRF-999999
    expect "05 unknown transfer" 404 transfer_not_found
    api "$V" GET /api/v1/transfers/notanid
    expect "06 malformed transfer id" 404 transfer_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" ""
    expect "07 Idempotency-Key header missing" 400 idempotency_key_required
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "short"
    expect "08 key too short" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "has space in it"
    expect "09 key with spaces" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "$LONGKEY"
    expect "10 key of 65 characters" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A",' "$GK"
    expect "11 malformed JSON" 400 invalid_request
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100) {}" "$GK"
    expect "12 trailing tokens" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100,"extra":1}' "$GK"
    expect "13 unknown property" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100}' "$GK"
    expect "14 duplicate property" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":"100"}' "$GK"
    expect "15 amount as a string" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100.5}' "$GK"
    expect "16 amount with a fraction" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":1e2}' "$GK"
    expect "17 amount with an exponent" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":99999999999999999999}' "$GK"
    expect "18 amount beyond the long range" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","amountMinor":100}' "$GK"
    expect "19 missing field" 400 invalid_request
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: application/json' --data-raw ''
    expect "20 empty body" 400 invalid_request
    api "$V" POST /api/v1/transfers '{bad' "short"
    expect "21 bad key and bad body (body judged first)" 400 invalid_request
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 0)" "$GK"
    expect "22 amount 0" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B -5)" "$GK"
    expect "23 amount -5" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100000001)" "$GK"
    expect "24 amount 100000001" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-A 100)" "$GK"
    expect "25 same account" 422 same_account
    api "$V" POST /api/v1/transfers "$(tb ACC-ZZ ACC-B 100)" "$GK"
    expect "26 unknown sender" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-ZZ 100)" "$GK"
    expect "27 unknown receiver" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb bad_id ACC-B 100)" "$GK"
    expect "28 account id that does not match the regex" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100001)" "$GK"
    expect "29 amount above the balance" 422 insufficient_funds
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: text/plain' --data-raw "$(tb ACC-A ACC-B 100)"
    expect "30 text/plain" 415 unsupported_media_type
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: application/json; charset=ISO-8859-1' --data-raw "$(tb ACC-A ACC-B 100)"
    expect "31 charset other than UTF-8" 415 unsupported_media_type
    api "$V" GET /api/v1/nothing-here
    expect "32 unknown path" 404 not_found
    api "$V" DELETE /api/v1/accounts
    expect "33 wrong method" 405 method_not_allowed
    api "$V" POST "/lab/failure?at=BOGUS"
    expect "34 lab failure point BOGUS" 400 invalid_request

    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    A_A="$(balance "$V" ACC-A || true)"
    echo "audit: $AUD_BODY   ACC-A=${A_A:-?}"
    assert_eq "$V: no invalid request moved money (audit transfers)" "0" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: ACC-A is still 100000" "100000" "$A_A"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
    else
      assert_eq "$V: the 34 (status:error) pairs equal $FIRST_V" "$FIRST_SIG" "$SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-05
# Title            : A real PostgreSQL transaction rolls back, in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The memory adapter proves the idea; the database proves the promise. With persistence=jdbc each variant must move the money
#                    in ONE database transaction: an exception after the debit or after the credit must roll back rows in accounts, transfers
#                    and ledger_entries together, and a restart of the application must find the committed transfer still there. The four
#                    architectures put the transaction boundary in different places (declarative @Transactional, TransactionBoundary port,
#                    decorator, UnitOfWork), the database result must be identical.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh: Compose project
#                    pocketbank-w06 on 127.0.0.1:20605, password generated into .run/db-password and passed to the JVM only through the
#                    environment variable PB_DB_PASSWORD by start.sh). Ports 20601..20604 free. Without the database the scenario exits with status 2.
#                    The scenario starts ONE variant at a time with --persistence jdbc --lab, restarts it once, and stops it again.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-05   or   bash scenarios/S06-05.sh)
# Commands         : per variant: start_variant V jdbc ; lab_reset ; POST /api/v1/transfers ; lab_failure AFTER_DEBIT ; POST ; lab_failure
#                    AFTER_CREDIT ; POST ; lab_failure NONE ; GET /api/v1/audit/summary ; GET /lab/info ; stop_variant V ; start_variant V jdbc ;
#                    GET /api/v1/accounts/{id} ; GET /api/v1/transfers/TRF-000001 ; GET /api/v1/audit/summary
# Configuration key to change : pocketbank.persistence=jdbc, the JDBC URL parameter currentSchema (pb_<variant>), the role pocketbank_app.
# Assertions       : 72 fixed assertions = 4 variants x 18. Per variant (18): transfer answers 201 (1), ACC-A 90000 (1), ACC-B 110000 (1); failure
#                    AFTER_DEBIT: 500 (1), error transfer_failed (1), ACC-A 90000 (1), ACC-B 110000 (1); failure AFTER_CREDIT: 500 (1), error
#                    transfer_failed (1), ACC-A 90000 (1), ACC-B 110000 (1); audit balanced true (1) and transfers 1 (1); /lab/info persistence
#                    jdbc (1); after a restart of the variant (no lab reset): ACC-A 90000 (1), ACC-B 110000 (1), GET /api/v1/transfers/TRF-000001
#                    answers 200 (1), audit transfers still 1 (1).
# Predicted outcome (PREDICTED, not measured): the database holds exactly one transfer and two ledger entries; both injected failures leave the
#                    balances at 90000 and 110000; the data survives the restart because the schema script is idempotent and the fixture is only
#                    inserted when missing.
# Diagnostic hypotheses: a start failure means the database is not up, the password file is missing or the role cannot create its schema objects;
#                    balances changed after a 500 means the transaction did not span both account updates (a second connection, or the exception
#                    was caught inside the transactional method); data missing after the restart means the startup initializer re-seeded the
#                    fixture unconditionally.
# Fix              : one transaction around lock, check, both updates, transfer row and ledger rows; seed the fixture with insert-if-missing only.
# Rollback         : n/a (the lab reset restores the fixture rows; bash scripts/db-down.sh removes the database).
# Cleanup          : the trap stops the variant in flight. The database keeps running; stop it with bash scripts/db-down.sh when finished.
# Expected runtime (ESTIMATE): 2 to 4 minutes (eight JVM starts).
# Production adaptation: run the same checks against a managed PostgreSQL of the same major version and kill the connection mid-transaction as well.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-05 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-05)"
status=0
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S06-05 PostgreSQL run: transfer, rollback, restart, audit =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: $V with --persistence jdbc --"
    begin_variant "$V" jdbc
    lab_reset "$V"
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 1))")" ACC-A ACC-B 10000
    T_CODE="$HTTP_CODE"
    echo "transfer: HTTP $T_CODE $HTTP_BODY"
    T_A="$(balance "$V" ACC-A || true)"
    T_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" AFTER_DEBIT
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 2))")" ACC-A ACC-B 10000
    D_CODE="$HTTP_CODE"
    D_ERR="$(json_val "$HTTP_BODY" error)"
    echo "AFTER_DEBIT : HTTP $D_CODE error=${D_ERR:-?}"
    D_A="$(balance "$V" ACC-A || true)"
    D_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" AFTER_CREDIT
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 3))")" ACC-A ACC-B 10000
    C_CODE="$HTTP_CODE"
    C_ERR="$(json_val "$HTTP_BODY" error)"
    echo "AFTER_CREDIT: HTTP $C_CODE error=${C_ERR:-?}"
    C_A="$(balance "$V" ACC-A || true)"
    C_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" NONE
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit: $AUD_BODY"
    api "$V" GET /lab/info
    INFO_PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
    echo "lab info: $HTTP_BODY"

    echo "restarting $V (no lab reset: the data must survive)"
    stop_variant "$V" >/dev/null 2>&1 || true
    start_variant "$V" jdbc || { echo "restart of $V failed (see .run/$V.log)"; exit 1; }
    S_A="$(balance "$V" ACC-A || true)"
    S_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/transfers/TRF-000001
    S_CODE="$HTTP_CODE"
    api "$V" GET /api/v1/audit/summary
    S_AUD="$HTTP_BODY"
    echo "after restart: ACC-A=${S_A:-?} ACC-B=${S_B:-?} transfer lookup HTTP $S_CODE audit $S_AUD"

    assert_eq "$V: the transfer answers 201" "201" "$T_CODE"
    assert_eq "$V: ACC-A after the transfer" "90000" "$T_A"
    assert_eq "$V: ACC-B after the transfer" "110000" "$T_B"
    assert_eq "$V: AFTER_DEBIT answers 500" "500" "$D_CODE"
    assert_eq "$V: AFTER_DEBIT error code" "transfer_failed" "$D_ERR"
    assert_eq "$V: AFTER_DEBIT left ACC-A at 90000 (database rollback)" "90000" "$D_A"
    assert_eq "$V: AFTER_DEBIT left ACC-B at 110000 (database rollback)" "110000" "$D_B"
    assert_eq "$V: AFTER_CREDIT answers 500" "500" "$C_CODE"
    assert_eq "$V: AFTER_CREDIT error code" "transfer_failed" "$C_ERR"
    assert_eq "$V: AFTER_CREDIT left ACC-A at 90000 (database rollback)" "90000" "$C_A"
    assert_eq "$V: AFTER_CREDIT left ACC-B at 110000 (database rollback)" "110000" "$C_B"
    assert_eq "$V: audit says balanced" "true" "$(json_val "$AUD_BODY" balanced)"
    assert_eq "$V: audit counts exactly one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: /lab/info persistence" "jdbc" "$INFO_PERSISTENCE"
    assert_eq "$V: after the restart ACC-A" "90000" "$S_A"
    assert_eq "$V: after the restart ACC-B" "110000" "$S_B"
    assert_eq "$V: after the restart the committed transfer is found (200)" "200" "$S_CODE"
    assert_eq "$V: after the restart the audit still counts one transfer" "1" "$(json_val "$S_AUD" transfers)"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-06
# Title            : Swapping memory for PostgreSQL changes nothing for the caller (and the layered variant honestly refuses memory)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A team wants to start on an in-memory store and move to a database later without rewriting business code. In clean,
#                    hexagonal and onion architectures the persistence adapter is a plug: the property pocketbank.persistence swaps it and
#                    the inner rings do not change, so the same sequence of requests must give the same answers on memory and on jdbc. The
#                    layered variant has no such seam (its @Transactional service is tied to the JDBC transaction manager and its repositories
#                    are concrete classes), so it must say so at startup instead of misbehaving: this is the documented finding of ADR-003.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh) for the jdbc half;
#                    the scenario checks the database first (the whole scenario exits with status 2 without it). Ports 20601..20604 free. The
#                    scenario starts one variant at a time and stops it again; the password reaches the JVM only through PB_DB_PASSWORD.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-06   or   bash scenarios/S06-06.sh)
# Commands         : bash scripts/start.sh --variant layered --persistence memory --lab (must fail) ; for clean, hexagonal, onion: start_variant V
#                    memory ; mini flow ; GET /lab/info ; stop ; start_variant V jdbc ; mini flow ; GET /lab/info. The mini flow is: lab_reset ;
#                    transfer 10000 ; the same key again ; the same key with another amount ; transfer 100000 (above the balance) ; failure
#                    AFTER_DEBIT with a transfer ; failure NONE ; both balances ; audit ; ledger of ACC-A.
# Configuration key to change : pocketbank.persistence (memory|jdbc) per variant. The layered refusal is made by scripts/start.sh itself
#                    (it dies before any JVM starts, with a message that names memory); StartupChecks inside the layered jar is the second line
#                    of defence and is exercised directly with java -jar in S06-11 (unknown values) rather than here.
# Assertions       : 15 fixed assertions = layered refusal 3 + 3 variants x 4. Layered (3): start.sh exits non-zero (1), its output or the
#                    variant log mentions memory (1), nothing answers on the layered health endpoint afterwards (1). Per variant of clean,
#                    hexagonal and onion (4): /lab/info persistence is memory in the first run (1) and jdbc in the second (1); the memory
#                    signature equals the documented expected signature (1); the jdbc signature equals the memory signature (1). The signature
#                    is: 201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1
#                    (statuses and codes of the mini flow, both balances, audit balanced:transfers:ledgerEntries, ACC-A ledger entry count).
# Predicted outcome (PREDICTED, not measured): the layered start is refused with a message naming memory; the three other variants give the same
#                    signature on both adapters, without any change in their inner rings (C-15).
# Diagnostic hypotheses: a signature that differs only on the jdbc side usually names a rollback or ordering difference of the adapters (for
#                    example a ledger written in another order, or a sequence value consumed by a rolled-back transfer); a layered start that
#                    succeeds with memory means StartupChecks does not refuse it; a message that does not mention memory is not a clear message.
# Fix              : keep the persistence ports (gateway, repository, store) in the inner ring and the SQL and the maps in the outer ring; make
#                    the memory adapter snapshot and restore all state in its unit of work.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap stops every variant this scenario started. The database keeps running (bash scripts/db-down.sh to stop it).
# Expected runtime (ESTIMATE): 2 to 4 minutes (seven JVM starts).
# Production adaptation: run the same contract suite against every adapter an inner ring claims to support, in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-06 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-06)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
EXPECTED_SIG='201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1'
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # mini_flow <V> <n>: runs the mini flow on a running variant and sets FLOW_SIG (see the header). Keys are s0606-<RUNTAG>-<n>..<n+2>.
  mini_flow() {
    local v="$1" n="$2" k1 s
    lab_reset "$v"
    k1="$(idem_key s0606 "$n")"
    transfer "$v" "$k1" ACC-A ACC-B 10000
    s="$HTTP_CODE:$(json_val "$HTTP_BODY" transferId)"
    transfer "$v" "$k1" ACC-A ACC-B 10000
    s="$s|$HTTP_CODE"
    transfer "$v" "$k1" ACC-A ACC-B 20000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    transfer "$v" "$(idem_key s0606 "$((n + 1))")" ACC-A ACC-B 100000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    lab_failure "$v" AFTER_DEBIT
    transfer "$v" "$(idem_key s0606 "$((n + 2))")" ACC-A ACC-B 10000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    lab_failure "$v" NONE
    s="$s|$(balance "$v" ACC-A || true):$(balance "$v" ACC-B || true)"
    api "$v" GET /api/v1/audit/summary
    s="$s|$(json_val "$HTTP_BODY" balanced):$(json_val "$HTTP_BODY" transfers):$(json_val "$HTTP_BODY" ledgerEntries)"
    api "$v" GET /api/v1/accounts/ACC-A/ledger
    s="$s|$(count_of "$HTTP_BODY" '"transferId"')"
    FLOW_SIG="$s"
  }

  echo "== S06-06 persistence swap and the layered refusal =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: layered with --persistence memory must refuse to start --"
  STARTED="$STARTED layered"
  stop_variant layered >/dev/null 2>&1 || true
  REFUSE_RC=0
  REFUSE_OUT="$(bash scripts/start.sh --variant layered --persistence memory --lab 2>&1)" || REFUSE_RC=$?
  REFUSE_LOG="$(tail -n 40 "${RUN_DIR:-.run}/layered.log" 2>/dev/null || true)"
  printf '%s\n' "$REFUSE_OUT" | tail -n 15
  if variant_up layered; then REFUSE_UP="up"; else REFUSE_UP="down"; fi
  echo "start.sh exit status $REFUSE_RC, layered health: $REFUSE_UP"
  assert_ge "layered: start.sh with --persistence memory exits non-zero" 1 "$REFUSE_RC"
  assert_contains "layered: the refusal message mentions memory" "$REFUSE_OUT
$REFUSE_LOG" 'memory'
  assert_eq "layered: nothing answers on the health endpoint afterwards" "down" "$REFUSE_UP"
  stop_variant layered >/dev/null 2>&1 || true

  N=0
  for V in clean hexagonal onion; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V on memory, then on jdbc --"
    begin_variant "$V" memory
    mini_flow "$V" "$((N * 10 + 1))"
    MEM_SIG="$FLOW_SIG"
    api "$V" GET /lab/info
    MEM_INFO="$(json_val "$HTTP_BODY" persistence)"
    echo "memory: $MEM_SIG   (persistence=${MEM_INFO:-?})"
    stop_variant "$V" >/dev/null 2>&1 || true
    begin_variant "$V" jdbc
    mini_flow "$V" "$((N * 10 + 4))"
    JDBC_SIG="$FLOW_SIG"
    api "$V" GET /lab/info
    JDBC_INFO="$(json_val "$HTTP_BODY" persistence)"
    echo "jdbc  : $JDBC_SIG   (persistence=${JDBC_INFO:-?})"
    stop_variant "$V" >/dev/null 2>&1 || true

    assert_eq "$V: /lab/info persistence in the first run" "memory" "$MEM_INFO"
    assert_eq "$V: /lab/info persistence in the second run" "jdbc" "$JDBC_INFO"
    assert_eq "$V: the memory signature equals the documented one" "$EXPECTED_SIG" "$MEM_SIG"
    assert_eq "$V: the jdbc signature equals the memory signature" "$MEM_SIG" "$JDBC_SIG"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-07
# Title            : Twenty parallel transfers, in opposite directions, never lose money or deadlock (all four architectures, PostgreSQL)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Two customers pay each other at the same moment. A bank that locks the sender first deadlocks when the other request locks
#                    the receiver first; a bank without locks loses an update and the books stop balancing. Every adapter locks the two
#                    account rows in ASCENDING id order inside the transaction (SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE), so
#                    opposite transfers queue instead of deadlocking. A second burst fires the SAME idempotency key ten times at once: exactly
#                    one request may create the transfer, the others must be answered as replays, never as a 500 from a unique-key violation.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh). Ports
#                    20601..20604 free. The scenario starts one variant at a time with --persistence jdbc --lab and stops it again. Without the
#                    database it exits with status 2. The bursts are released together through a barrier file (bounded wait), no sleeps decide the result.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-07   or   bash scenarios/S06-07.sh)
# Commands         : per variant: start_variant V jdbc ; lab_reset ; 10 x POST A to B 1000 and 10 x POST B to A 1000 in parallel (distinct
#                    keys) ; GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary ; lab_reset ; 10 x POST A to B 1000 with ONE key in parallel ;
#                    GET /api/v1/audit/summary ; GET /api/v1/accounts/{id}
# Configuration key to change : the lock order in each jdbc adapter (ADR-008), the idempotency re-read after a unique-key violation.
# Assertions       : 56 fixed assertions = 4 variants x 14. Burst 1 (8): exactly 20 answers were 201 (1), no 5xx answer (1), ACC-A 100000 (1),
#                    ACC-B 100000 (1), audit balanced true (1), transfers 20 (1), ledgerEntries 40 (1), totalMinor 200000 (1). Burst 2, same
#                    key x 10 (6): no 5xx answer (1), exactly one 201 (1), exactly nine 200 replays (1), audit transfers 1 (1), ACC-A 99000 (1),
#                    ACC-B 101000 (1).
# Predicted outcome (PREDICTED, not measured): burst 1 ends with 100000 on each account (ten transfers each way of equal amount) and 20 transfers;
#                    burst 2 creates one transfer and nine replays.
# Diagnostic hypotheses: a 5xx in burst 1 together with a deadlock message in .run/V.log means the lock order is not ascending or the rows are
#                    locked one at a time; balanced false means a lost update (no row lock, or the balance read before the lock); a 5xx in
#                    burst 2 means the unique-key violation of idempotency_key is mapped to transfer_failed instead of being re-read and
#                    answered as a replay; fewer than nine replays with no 5xx usually means the replays answered 201 (the check ran outside
#                    the transaction).
# Fix              : lock both rows in ascending id order in the same transaction as the idempotency check, and after a unique-key violation
#                    re-read the stored transfer in a new transaction.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap kills the background requests, stops the variant in flight and removes the temporary result files. The database
#                    keeps running (bash scripts/db-down.sh to stop it).
# Expected runtime (ESTIMATE): 2 to 4 minutes (four JVM starts, 2 x 4 bursts).
# Production adaptation: scale the burst with a load tool, add a connection-pool limit lower than the burst, and watch lock waits in pg_stat_activity.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-07 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-07)"
status=0
{
  STARTED=""
  TMPD=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/pocketbank-s0607.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # fire <V> <KEY> <FROM> <TO> <AMOUNT> <OUTFILE>: waits (bounded: 20 s) for the barrier file, sends one transfer, writes the HTTP status.
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    transfer "$1" "$2" "$3" "$4" "$5"
    printf '%s\n' "$HTTP_CODE" > "$6"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a status that matches.
  count_codes() { cat "$TMPD/$1".*.code 2>/dev/null | grep -Ec "$2" || true; }

  echo "== S06-07 concurrency on PostgreSQL, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: $V with --persistence jdbc --"
    begin_variant "$V" jdbc

    echo "burst 1: 10 x ACC-A to ACC-B and 10 x ACC-B to ACC-A, amount 1000, distinct keys"
    lab_reset "$V"
    rm -f "$TMPD/go"
    i=1
    while [ "$i" -le 10 ]; do
      fire "$V" "$(idem_key s0607 "$((N * 100 + i))")" ACC-A ACC-B 1000 "$TMPD/$V-b1.a$i.code" &
      fire "$V" "$(idem_key s0607 "$((N * 100 + 10 + i))")" ACC-B ACC-A 1000 "$TMPD/$V-b1.b$i.code" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    B1_201="$(count_codes "$V-b1" '^201$')"
    B1_5XX="$(count_codes "$V-b1" '^5[0-9][0-9]$')"
    B1_A="$(balance "$V" ACC-A || true)"
    B1_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/audit/summary
    B1_AUD="$HTTP_BODY"
    echo "burst 1: created=$B1_201 server_errors=$B1_5XX ACC-A=${B1_A:-?} ACC-B=${B1_B:-?} audit=$B1_AUD"

    echo "burst 2: 10 x ACC-A to ACC-B, amount 1000, ONE idempotency key"
    lab_reset "$V"
    rm -f "$TMPD/go"
    SAME_KEY="$(idem_key s0607 "$((N * 100 + 50))")"
    i=1
    while [ "$i" -le 10 ]; do
      fire "$V" "$SAME_KEY" ACC-A ACC-B 1000 "$TMPD/$V-b2.a$i.code" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    B2_201="$(count_codes "$V-b2" '^201$')"
    B2_200="$(count_codes "$V-b2" '^200$')"
    B2_5XX="$(count_codes "$V-b2" '^5[0-9][0-9]$')"
    B2_A="$(balance "$V" ACC-A || true)"
    B2_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/audit/summary
    B2_AUD="$HTTP_BODY"
    echo "burst 2: created=$B2_201 replays=$B2_200 server_errors=$B2_5XX ACC-A=${B2_A:-?} ACC-B=${B2_B:-?} audit=$B2_AUD"

    assert_eq "$V: burst 1, all 20 transfers answered 201" "20" "$B1_201"
    assert_eq "$V: burst 1, no 5xx answer (no deadlock, no unexpected failure)" "0" "$B1_5XX"
    assert_eq "$V: burst 1, ACC-A is back at 100000" "100000" "$B1_A"
    assert_eq "$V: burst 1, ACC-B is back at 100000" "100000" "$B1_B"
    assert_eq "$V: burst 1, audit says balanced" "true" "$(json_val "$B1_AUD" balanced)"
    assert_eq "$V: burst 1, audit counts 20 transfers" "20" "$(json_val "$B1_AUD" transfers)"
    assert_eq "$V: burst 1, audit counts 40 ledger entries" "40" "$(json_val "$B1_AUD" ledgerEntries)"
    assert_eq "$V: burst 1, the total is still 200000" "200000" "$(json_val "$B1_AUD" totalMinor)"
    assert_eq "$V: burst 2, no 5xx answer for ten requests with one key" "0" "$B2_5XX"
    assert_eq "$V: burst 2, exactly one request created the transfer (201)" "1" "$B2_201"
    assert_eq "$V: burst 2, nine requests were answered as replays (200)" "9" "$B2_200"
    assert_eq "$V: burst 2, audit counts one transfer" "1" "$(json_val "$B2_AUD" transfers)"
    assert_eq "$V: burst 2, ACC-A moved once" "99000" "$B2_A"
    assert_eq "$V: burst 2, ACC-B moved once" "101000" "$B2_B"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-08
# Title            : The architecture rules hold, and each rule is proven to catch a violation (all four variants)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : An architecture drawn on a slide erodes the first time someone imports the wrong class under deadline. Each variant carries
#                    executable rules (ArchUnit): ArchitectureTest checks the production classes, ArchitectureViolationProbeTest feeds each rule
#                    a deliberately violating test-only class and requires the rule to FAIL, so a rule that silently checks nothing is caught
#                    too. This scenario runs both test classes for every variant and requires them to be green, not skipped, and not empty.
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access to download dependencies, UNVERIFIED C-01..C-03). No database, no
#                    network afterwards. The scenario runs bash scripts/test.sh V -- -Dtest=ArchitectureTest and then bash scripts/test.sh V --
#                    -Dtest=ArchitectureViolationProbeTest for each variant and parses the line 'variant=V tests_run=N failures=N errors=N
#                    skipped=N' of each run (test.sh removes any ambient PB_DB_PASSWORD, so the runs are offline). Without mvn or java the
#                    scenario exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-08   or   bash scenarios/S06-08.sh)
# Commands         : per variant: bash scripts/test.sh V -- -Dtest=ArchitectureTest ; bash scripts/test.sh V -- -Dtest=ArchitectureViolationProbeTest
# Configuration key to change : the rule factories in variants/V/src/test/java/.../ArchitectureRules.java and the probe classes under the probe package.
# Assertions       : 40 fixed assertions = 4 variants x 10. Per variant and per class (5, two classes): test.sh exits 0 (1); tests_run is at
#                    least the documented minimum (1), failures 0 (1), errors 0 (1), skipped 0 (1). DOCUMENTED CONSERVATIVE MINIMA, not the exact
#                    declared counts (the variant authors decide those and the documents recount them): ArchitectureTest at least 4 tests (one
#                    per rule; brief section 4 lists at least four rules for every variant), ArchitectureViolationProbeTest at least 3 tests
#                    (one per probe; brief section 4 lists at least three probes for every variant).
# Predicted outcome (PREDICTED, not measured): every rule passes on the production classes and every probe makes its rule throw an AssertionError,
#                    so both classes are green.
# Diagnostic hypotheses: tests_run=0 means the class name differs from the contract (ArchitectureTest, ArchitectureViolationProbeTest) or the run
#                    stopped before the test phase (see the Maven output above); errors on ArchitectureTest with a class-file exception usually
#                    mean ArchUnit cannot read Java 21 class files (check C-02); a failing probe test means a rule does not detect the violation
#                    it claims to detect: read the probe class header to see which rule it targets.
# Fix              : repair the production dependency (not the rule) when ArchitectureTest fails; strengthen the rule when a probe is not caught.
# Rollback         : n/a (nothing is changed; target/ folders are rebuilt by Maven).
# Cleanup          : nothing is left running. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 3 to 8 minutes (eight Maven test runs; the first run downloads dependencies).
# Production adaptation: run the same rules in the pipeline on every commit and fail the build on a violation.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-08 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-08)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # run_class <V> <TestClass> <minimum tests>: runs one test class through test.sh and asserts five things about it.
  run_class() {
    local v="$1" cls="$2" min="$3" rc=0 txt line
    txt="$(bash scripts/test.sh "$v" -- "-Dtest=$cls" 2>&1)" || rc=$?
    printf '%s\n' "$txt" | tail -n 8
    line="$(printf '%s\n' "$txt" | grep -E "(^|[[:space:]])variant=$v[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    assert_eq "$v/$cls: scripts/test.sh exits 0" "0" "$rc"
    assert_ge "$v/$cls: ran at least $min tests (documented minimum)" "$min" "$(kv "$line" tests_run)"
    assert_eq "$v/$cls: failures" "0" "$(kv "$line" failures)"
    assert_eq "$v/$cls: errors" "0" "$(kv "$line" errors)"
    assert_eq "$v/$cls: skipped" "0" "$(kv "$line" skipped)"
  }

  echo "== S06-08 architecture rules and violation probes =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N.1: $V, ArchitectureTest (the rules on the production classes) --"
    run_class "$V" ArchitectureTest 4
    echo
    echo "-- step $N.2: $V, ArchitectureViolationProbeTest (each rule must catch its probe) --"
    run_class "$V" ArchitectureViolationProbeTest 3
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-09
# Title            : The business rules run without Spring in clean, hexagonal and onion, and not in layered
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The practical payoff of an inner ring is a fast, framework-free test of the money rules: no application context, no database,
#                    no port. This scenario shows it from two sides. First it runs the plain tests of every variant (classes ending in
#                    PlainTest, no org.springframework import, no Spring context) and requires them to be green. Then it asks the Compare tool
#                    to count org.springframework imports inside each variant's inner rings: 0 for clean (entity, usecase), hexagonal (domain,
#                    application) and onion (core, application); more than 0 for layered, whose service layer IS the business logic and
#                    uses Spring (@Service, @Transactional) and JdbcClient through concrete repositories. The numbers are a measurement of
#                    coupling, not a verdict on which style is better (brief section 9, item 1).
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access for dependencies, UNVERIFIED C-01..C-03). No database. The scenario
#                    runs bash scripts/test.sh V -- -Dtest='*PlainTest' per variant (test.sh removes any ambient PB_DB_PASSWORD) and then
#                    bash scripts/compare.sh --format flat (the Compare tool: java tools/Compare.java). Without mvn or java it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-09   or   bash scenarios/S06-09.sh)
# Commands         : per variant: bash scripts/test.sh V -- -Dtest='*PlainTest' (parsed line: variant=V tests_run=N failures=N errors=N skipped=N) ;
#                    once: bash scripts/compare.sh --format flat (keys variant.<name>.inner_files and variant.<name>.inner_spring_imports)
# Configuration key to change : the inner ring packages that the Compare tool scans (layered service+model; clean entity+usecase; hexagonal
#                    domain+application; onion core+application).
# Assertions       : 25 fixed assertions = 4 variants x 4 + compare 9. Per variant (4): test.sh exits 0 (1); the PlainTest classes ran at least the
#                    documented minimum of tests (1), with 0 failures (1) and 0 errors (1). DOCUMENTED CONSERVATIVE MINIMA (not exact counts):
#                    layered 3, clean 8, hexagonal 8, onion 8 (layered has only the plain helpers, brief section 4.1; the other three test their
#                    whole core in plain JUnit, brief sections 4.2 to 4.4). Compare (9): the tool exits 0 (1); inner_files is at least 1 for each
#                    variant (4, so that a zero below cannot come from scanning nothing); inner_spring_imports is 0 for clean, hexagonal and
#                    onion (3) and at least 1 for layered (1).
# Predicted outcome (PREDICTED, not measured): all plain tests green; inner_spring_imports 0, 0, 0 and a positive number for layered.
# Diagnostic hypotheses: a positive inner_spring_imports in clean, hexagonal or onion names a leak (an annotation or a Spring type in the inner
#                    ring): open the file that the ArchitectureTest rule should have caught first; 0 for layered would mean the Compare tool
#                    scans the wrong folders; tests_run below the minimum means plain tests were renamed or moved into a Spring test class.
# Fix              : move the Spring type out of the inner ring (a port or interface stays inside, its implementation goes outside).
# Rollback         : n/a (nothing is changed).
# Cleanup          : nothing is left running.
# Expected runtime (ESTIMATE): 2 to 6 minutes (four Maven test runs; the first run downloads dependencies).
# Production adaptation: publish the import counts per module on every build as a trend line and alert when an inner ring gains a framework import.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-09 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-09)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # min_plain <V>: the documented conservative minimum of PlainTest tests.
  min_plain() {
    case "$1" in
      layered) printf '3' ;;
      *) printf '8' ;;
    esac
  }

  echo "== S06-09 domain without Spring =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: bash scripts/test.sh $V -- -Dtest='*PlainTest' --"
    TEST_RC=0
    TEST_OUT="$(bash scripts/test.sh "$V" -- '-Dtest=*PlainTest' 2>&1)" || TEST_RC=$?
    printf '%s\n' "$TEST_OUT" | tail -n 8
    LINE="$(printf '%s\n' "$TEST_OUT" | grep -E "(^|[[:space:]])variant=$V[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    MIN="$(min_plain "$V")"
    echo "test.sh exit status $TEST_RC; $LINE (documented minimum of tests: $MIN)"
    assert_eq "$V: scripts/test.sh exits 0" "0" "$TEST_RC"
    assert_ge "$V: the PlainTest classes ran at least $MIN tests" "$MIN" "$(kv "$LINE" tests_run)"
    assert_eq "$V: PlainTest failures" "0" "$(kv "$LINE" failures)"
    assert_eq "$V: PlainTest errors" "0" "$(kv "$LINE" errors)"
  done

  echo
  echo "-- step 5: bash scripts/compare.sh --format flat --"
  CMP_RC=0
  CMP="$(bash scripts/compare.sh --format flat)" || CMP_RC=$?
  printf '%s\n' "$CMP" | grep -E '\.(inner_files|inner_spring_imports)=' || true
  assert_eq "compare.sh exits 0" "0" "$CMP_RC"
  for V in $VARIANTS; do
    assert_ge "$V: the inner rings contain at least one file" 1 "$(kv "$CMP" "variant.$V.inner_files")"
  done
  for V in clean hexagonal onion; do
    assert_eq "$V: org.springframework imports inside the inner rings" "0" "$(kv "$CMP" "variant.$V.inner_spring_imports")"
  done
  assert_ge "layered: org.springframework imports inside the inner rings (service and model)" 1 "$(kv "$CMP" "variant.layered.inner_spring_imports")"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-10
# Title            : Where does the transaction live? Each architecture answers differently, and says so
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : "Where is the transaction boundary?" is the first question in an incident review of a half-applied transfer. The four
#                    architectures answer differently: layered puts a framework annotation inside the business layer; clean lets the use case
#                    call a TransactionBoundary port that the use-case ring owns; hexagonal keeps the application core free of transactions and
#                    wraps the input port with a decorator in the composition root; onion lets the application service use a UnitOfWork
#                    interface owned by the domain ring. Each running variant reports its choice at /lab/info (transactionPlacement), and the
#                    Compare tool lists the source files that actually contain @Transactional or TransactionTemplate (transactional_sites),
#                    so the claim can be checked against the code. Layered: the service package; the others: only the outer ring.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant starts only with jdbc; clean, hexagonal and onion start with memory. Ports 20601..20604 free. The scenario
#                    starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-10   or   bash scenarios/S06-10.sh)
# Commands         : start_variant V (x4) ; GET /lab/info of each ; bash scripts/compare.sh --format flat (keys variant.<name>.transactional_sites)
# Configuration key to change : the transaction placement of a variant (ADR-007); the Compare tool counts the text '@Transactional' and
#                    'TransactionTemplate' per file.
# Assertions       : 30 fixed assertions = 4 variants x 7 + 2. Per variant (7): /lab/info answers 200 (1), variant name (1), transactionPlacement
#                    equals the exact text (1), persistence is the started one (jdbc for layered, memory for the others) (1); the Compare tool's
#                    transactional_sites value for the variant lists at least 1 file, counted as the ';'-separated paths (1), its listing names the expected file (layered
#                    TransferService, clean SpringTransactionBoundary, hexagonal SpringTransactionExecutor, onion SpringUnitOfWork) (1), and
#                    does not name an inner-ring or web class (layered: Controller or Repository; clean: Interactor; hexagonal:
#                    TransferMoneyService; onion: TransferApplicationService) (1). Plus: compare.sh exits 0 (1) and the four placement texts are
#                    all different (1).
#                    Exact texts: layered "declarative @Transactional on the service layer"; clean "use case calls the TransactionBoundary port
#                    (owned by the use-case ring)"; hexagonal "decorator on the input port, applied in the composition root"; onion "application
#                    service uses the UnitOfWork interface owned by the domain ring".
# Predicted outcome (PREDICTED, not measured): four different texts; the Compare listing shows only service-package files in layered (TransferService, AccountService, AuditService) and only
#                    outer-ring files (config or bootstrap or framework) in the other three.
# Diagnostic hypotheses: a text that differs by one word means the lab controller and the documentation drifted apart (the text is contractual);
#                    a transactional site inside TransferMoneyInteractor, TransferMoneyService or TransferApplicationService means the
#                    architecture rule 'no org.springframework in the inner ring' was bypassed (look at ArchitectureTest first); an empty
#                    transactional_sites listing means the Compare tool's key or file format changed (read tools/Compare.java).
# Fix              : keep the annotation or template in the outer ring (clean, hexagonal, onion) and expose the boundary through a port or
#                    decorator; accept the annotation in layered and document it (ADR-003, ADR-007).
# Rollback         : n/a (nothing is changed).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts, one Compare run).
# Production adaptation: expose the architectural choice as build metadata and diff it in code review when a transaction boundary moves.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in curl java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-10 precondition failed: '$t' was not found on PATH." >&2; exit 2; }
done
require_db
OUT="$(result_file S06-10)"
status=0
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  echo "== S06-10 transaction placement report =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done

  echo
  echo "-- step 2: the Compare tool (transactional_sites) --"
  CMP_RC=0
  CMP="$(bash scripts/compare.sh --format flat)" || CMP_RC=$?
  printf '%s\n' "$CMP" | grep -E '\.transactional_sites' || true

  echo
  echo "-- step 3: /lab/info of every variant and the matching Compare listing --"
  PLACEMENTS=""
  for V in $VARIANTS; do
    case "$V" in
      layered)
        WANT_TEXT="declarative @Transactional on the service layer"
        WANT_PERSIST="jdbc"; POS='TransferService'; NEG='Controller|Repository' ;;
      clean)
        WANT_TEXT="use case calls the TransactionBoundary port (owned by the use-case ring)"
        WANT_PERSIST="memory"; POS='SpringTransactionBoundary'; NEG='Interactor' ;;
      hexagonal)
        WANT_TEXT="decorator on the input port, applied in the composition root"
        WANT_PERSIST="memory"; POS='SpringTransactionExecutor'; NEG='TransferMoneyService' ;;
      onion)
        WANT_TEXT="application service uses the UnitOfWork interface owned by the domain ring"
        WANT_PERSIST="memory"; POS='SpringUnitOfWork'; NEG='TransferApplicationService' ;;
      *) echo "unknown variant $V"; exit 1 ;;
    esac
    api "$V" GET /lab/info
    I_CODE="$HTTP_CODE"
    I_BODY="$HTTP_BODY"
    I_VARIANT="$(json_val "$I_BODY" variant)"
    I_TEXT="$(json_val "$I_BODY" transactionPlacement)"
    I_PERSIST="$(json_val "$I_BODY" persistence)"
    PLACEMENTS="$PLACEMENTS$I_TEXT
"
    SITES_VALUE="$(kv "$CMP" "variant.$V.transactional_sites")"
    # The tool prints the value as the relative paths of the files that use @Transactional or TransactionTemplate, separated by ';', or
    # 'none' (see Compare.java); the number of sites is the number of paths. An empty value (key missing) stays empty and fails below.
    if [ -z "$SITES_VALUE" ]; then
      SITES_N=""
    elif [ "$SITES_VALUE" = "none" ] || [ "$SITES_VALUE" = "0:none" ]; then
      SITES_N="0"
    else
      SITES_N="$(printf '%s' "$SITES_VALUE" | awk -F';' '{ print NF }')"
    fi
    SITES_TEXT="$(printf '%s\n' "$CMP" | grep -E "^variant\.$V\.transactional_sites" || true)"
    echo "$V: $I_BODY"
    echo "$V: transactional_sites=${SITES_VALUE:-?}"

    assert_eq "$V: GET /lab/info answers 200" "200" "$I_CODE"
    assert_eq "$V: /lab/info variant" "$V" "$I_VARIANT"
    assert_eq "$V: /lab/info transactionPlacement" "$WANT_TEXT" "$I_TEXT"
    assert_eq "$V: /lab/info persistence" "$WANT_PERSIST" "$I_PERSIST"
    assert_ge "$V: the Compare tool finds at least one transactional site" 1 "$SITES_N"
    assert_contains "$V: the transactional sites include $POS" "$SITES_TEXT" "$POS"
    assert_not_contains "$V: no transactional site in an inner-ring or web class ($NEG)" "$SITES_TEXT" "$NEG"
  done
  DISTINCT="$(printf '%s' "$PLACEMENTS" | sed '/^$/d' | sort -u | wc -l | tr -d ' ')"
  assert_eq "compare.sh exits 0" "0" "$CMP_RC"
  assert_eq "the four placement texts are all different" "4" "$DISTINCT"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-11.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-11
# Title            : Misconfiguration is refused at startup, lab endpoints are off by default, and the server listens on loopback only
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A bank service that starts with a typo in its persistence setting, or with a database configured but no password, fails
#                    later and in a confusing place (the first customer request). Failing fast at startup with a clear message is cheaper.
#                    The lab endpoints (reset, failure injection) can destroy a ledger, so they must answer 404 unless explicitly enabled
#                    (pocketbank.lab.enabled=true), and the application must listen on 127.0.0.1 only (no authentication exists in this lab,
#                    brief section 9 item 5). This scenario checks all four from the outside.
# Prerequisites    : Java 21, curl, the four jars (built first by ensure_built when missing or stale, which needs Maven then), and one of the
#                    tools lsof or netstat (to read the listening address). No database is needed: the refusals happen before any connection, the lab-off check uses the memory adapter.
#                    The scenario starts the refusal cases directly with java -jar (port 0, loopback, the ambient SPRING_*, POCKETBANK_* and
#                    PB_*, SERVER_*, MANAGEMENT_* and JAVA_TOOL_OPTIONS variables removed, no password) and bounds each by 120 s; it starts the lab-off cases with scripts/start.sh WITHOUT
#                    --lab, one variant at a time. Ports 20602..20604 free. Missing jars or tools: exit status 2.
#                    Not covered (needs a database): the lab-off check of the layered variant, because layered starts only with jdbc.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-11   or   bash scenarios/S06-11.sh)
# Commands         : java -jar variants/V/target/pocketbank-V.jar --pocketbank.persistence=bogus (x4) ; the same with --pocketbank.persistence=jdbc
#                    and no PB_DB_PASSWORD (x4) ; for clean, hexagonal, onion: bash scripts/start.sh --variant V --persistence memory (no --lab) ;
#                    GET /lab/info ; POST /lab/reset ; POST /lab/failure?at=NONE ; GET /actuator/health ; GET /api/v1/accounts ; lsof or netstat
# Configuration key to change : pocketbank.persistence, pocketbank.lab.enabled, server.address (StartupChecks, ADR-014).
# Assertions       : 40 fixed assertions. Unknown persistence value on each of 4 variants x 2 = 8: the JVM exits with a status of at least 1
#                    (1), its output mentions persistence (1). jdbc without password on each of 4 variants x 2 = 8: exit status at least 1 (1),
#                    output mentions password (1). Lab off on each of clean, hexagonal, onion x 6 = 18: GET /lab/info 404 (1) with error
#                    not_found (1), POST /lab/reset 404 (1), POST /lab/failure?at=NONE 404 (1), GET /actuator/health 200 (1), GET
#                    /api/v1/accounts 200 (1). Loopback on each of clean, hexagonal, onion x 2 = 6: the listener address list contains
#                    127.0.0.1:PORT (1) and no wildcard address with that port (1).
# Predicted outcome (PREDICTED, not measured): all eight refusals exit with status 1 and a message naming the property or the password; with the
#                    lab off every /lab/** call answers 404 not_found while the API and the health endpoint work; the listener is 127.0.0.1 only.
# Diagnostic hypotheses: a refusal case that times out (exit status -1 in the log) means the application started although it must not
#                    (StartupChecks missing or too late); output without the word persistence or password means a bare stack trace instead
#                    of a clear message; /lab/info answering 200 with the lab off means the gate is missing in LabController; a wildcard
#                    listener means server.address is not set to 127.0.0.1.
# Fix              : validate the property in StartupChecks (fail fast with a one-line message), gate LabController on pocketbank.lab.enabled,
#                    set server.address=127.0.0.1 in application.properties.
# Rollback         : n/a (nothing is changed).
# Cleanup          : the trap kills any refusal JVM still alive, stops the variant in flight and removes the temporary log folder.
# Expected runtime (ESTIMATE): 2 to 5 minutes (eight short JVM attempts and three JVM starts).
# Production adaptation: add the same startup checks to the deployment pipeline (a smoke start with a broken configuration must fail) and put
#                    authentication in front of any administrative endpoint instead of relying on loopback.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in curl java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-11 precondition failed: '$t' was not found on PATH." >&2; exit 2; }
done
if ! command -v lsof >/dev/null 2>&1 && ! command -v netstat >/dev/null 2>&1; then
  echo "S06-11 precondition failed: neither lsof nor netstat was found (needed to read the listening address)." >&2
  exit 2
fi
# Builds a jar only when it is missing or stale (Maven must never run inside a timed refusal wait); the build output goes to standard error.
# (ensure_built ends its shell with die when Maven is missing or a build fails: the subshell turns that into the documented status 2)
( ensure_built all ) || { echo "S06-11 precondition failed: the four jars are missing or stale and could not be built (needs JDK 21 and Maven; see above)." >&2; exit 2; }
for V in $VARIANTS; do
  if [ ! -f "variants/$V/target/pocketbank-$V.jar" ]; then
    echo "S06-11 precondition failed: variants/$V/target/pocketbank-$V.jar is missing. Build first: bash scripts/build.sh all" >&2
    exit 2
  fi
done
OUT="$(result_file S06-11)"
status=0
{
  STARTED=""
  TMPD=""
  REFUSE_PIDS=""
  scenario_cleanup() {
    kill_background_jobs $REFUSE_PIDS
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/pocketbank-s0611.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # refuse_run <V> <java args...>: starts the jar of the variant in the background with a scrubbed environment (no PB_DB_PASSWORD), waits at most
  # 120 s for it to exit and sets REFUSE_RC (the exit status, or -1 when it was still running and had to be killed) and REFUSE_LOG (its output).
  refuse_run() {
    local v="$1" logf pid i=0 rc=0
    shift
    logf="$TMPD/refuse-$v-$$.log"
    (
      for ev in $(compgen -A export || true); do
        case "$ev" in
          SPRING_*|SERVER_*|MANAGEMENT_*|POCKETBANK_*|PB_*|JDK_JAVA_OPTIONS|JAVA_TOOL_OPTIONS) unset "$ev" 2>/dev/null || true ;;
        esac
      done
      exec java -Xmx256m -jar "variants/$v/target/pocketbank-$v.jar" --server.port=0 --server.address=127.0.0.1 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 240 ]; do
      sleep 0.5
      i=$((i + 1))
    done
    if kill -0 "$pid" 2>/dev/null; then
      kill_tree "$pid"
      wait "$pid" 2>/dev/null || true
      REFUSE_RC="-1"
    else
      wait "$pid" || rc=$?
      REFUSE_RC="$rc"
    fi
    REFUSE_PIDS=""
    REFUSE_LOG="$(cat "$logf" 2>/dev/null || true)"
    rm -f "$logf"
  }
  # listen_lines <port>: the lines that show who listens on the port (lsof when available, else netstat).
  listen_lines() {
    if command -v lsof >/dev/null 2>&1; then
      lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null || true
    else
      netstat -an 2>/dev/null | grep -E "[.:]$1[[:space:]]" | grep -i LISTEN || true
    fi
  }

  echo "== S06-11 startup refusal, lab gating, loopback =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: an unknown pocketbank.persistence value must stop the startup --"
  for V in $VARIANTS; do
    refuse_run "$V" --pocketbank.persistence=bogus --pocketbank.lab.enabled=true
    echo "$V: exit status $REFUSE_RC"
    printf '%s\n' "$REFUSE_LOG" | grep -iE 'persistence' | head -n 2 || true
    assert_ge "$V: bogus persistence value, the JVM exits with a failure status" 1 "$REFUSE_RC"
    assert_contains "$V: bogus persistence value, the output mentions persistence" "$REFUSE_LOG" 'persistence'
  done

  echo
  echo "-- step 2: jdbc without a password must stop the startup --"
  for V in $VARIANTS; do
    refuse_run "$V" --pocketbank.persistence=jdbc --pocketbank.lab.enabled=true
    echo "$V: exit status $REFUSE_RC"
    printf '%s\n' "$REFUSE_LOG" | grep -iE 'password' | head -n 2 || true
    assert_ge "$V: jdbc without password, the JVM exits with a failure status" 1 "$REFUSE_RC"
    assert_contains "$V: jdbc without password, the output mentions the password" "$REFUSE_LOG" '[Pp]assword|PB_DB_PASSWORD'
  done

  echo
  echo "-- step 3: lab disabled (default) and loopback bind, clean, hexagonal, onion --"
  for V in clean hexagonal onion; do
    echo
    echo "-- $V without --lab --"
    stop_variant "$V" >/dev/null 2>&1 || true
    STARTED="$STARTED $V"
    bash scripts/start.sh --variant "$V" --persistence memory || { echo "start of $V failed (see .run/$V.log)"; exit 1; }
    api "$V" GET /lab/info
    L1_CODE="$HTTP_CODE"; L1_ERR="$(json_val "$HTTP_BODY" error)"
    api "$V" POST /lab/reset
    L2_CODE="$HTTP_CODE"
    api "$V" POST "/lab/failure?at=NONE"
    L3_CODE="$HTTP_CODE"
    api "$V" GET /actuator/health
    H_CODE="$HTTP_CODE"
    api "$V" GET /api/v1/accounts
    A_CODE="$HTTP_CODE"
    PORT="$(port_of "$V")"
    LL="$(listen_lines "$PORT")"
    echo "$V: /lab/info $L1_CODE ${L1_ERR:-?}, /lab/reset $L2_CODE, /lab/failure $L3_CODE, health $H_CODE, accounts $A_CODE"
    printf '%s\n' "$LL" | head -n 3

    assert_eq "$V: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
    assert_eq "$V: GET /lab/info error code" "not_found" "$L1_ERR"
    assert_eq "$V: POST /lab/reset answers 404 when the lab is off" "404" "$L2_CODE"
    assert_eq "$V: POST /lab/failure answers 404 when the lab is off" "404" "$L3_CODE"
    assert_eq "$V: the health endpoint still answers 200" "200" "$H_CODE"
    assert_eq "$V: the accounts API still answers 200" "200" "$A_CODE"
    assert_contains "$V: the listener is bound to 127.0.0.1:$PORT" "$LL" "127\.0\.0\.1[:.]$PORT([^0-9]|\$)"
    assert_not_contains "$V: no wildcard listener on port $PORT" "$LL" "(\*|0\.0\.0\.0|::)[:.]$PORT([^0-9]|\$)"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S06-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S06-12
# Title            : The full unit suite of every variant runs offline and reports what it skipped
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A team must be able to run every test on a laptop on a train: no PostgreSQL, no secret, no network after the first Maven
#                    download. The suites must be green, and the tests that need a database (the layered contract run and service tests, the
#                    jdbc adapter tests of the other variants) must be SKIPPED visibly, not silently passed and not failing. This scenario runs
#                    the whole unit suite of all four variants with the database password removed from the environment and prints the totals
#                    per variant, including the skipped count that C-19 recounts against the documents.
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access for dependencies, UNVERIFIED C-01..C-03). No database, no secret:
#                    the run is executed with PB_DB_PASSWORD removed from its environment, so the DB tests are skipped even if the variable is set
#                    in your shell. Without mvn or java the scenario exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-12   or   bash scenarios/S06-12.sh)
# Commands         : bash scripts/test.sh all   (parsed lines: variant=<name> tests_run=N failures=N errors=N skipped=N)
# Configuration key to change : the skip conditions of the DB tests (EnabledIfEnvironmentVariable named PB_DB_PASSWORD) in each variant.
# Assertions       : 17 fixed assertions = test.sh exits 0 (1) + 4 variants x 4. Per variant (4): tests_run is at least the documented minimum (1),
#                    failures 0 (1), errors 0 (1), skipped numeric and at least the documented minimum (1). DOCUMENTED CONSERVATIVE MINIMA
#                    (not exact counts; the variant authors still decide the exact numbers and the documents recount them, C-19): tests_run
#                    layered 15 (its contract run is skipped without a database, so only its own tests count), clean 40, hexagonal 40, onion 40
#                    (about 30 shared contract tests plus about 45 own tests are declared per variant, brief section 4); skipped layered 1 (its
#                    DB-dependent tests), clean 0, hexagonal 0, onion 0 (their jdbc adapter tests are skipped without a database, the count is
#                    only required to be present as a number).
# Predicted outcome (PREDICTED, not measured): all four suites green; layered reports a positive skipped count; the totals are blank in the
#                    documents until this scenario has run.
# Diagnostic hypotheses: tests_run far below the minimum with 0 failures means a test class was not picked up (name does not end in Test) or the
#                    shared contract sources were not added to the variant (check C-03, build-helper-maven-plugin); skipped 0 for layered
#                    means its DB tests lack the EnabledIfEnvironmentVariable guard and would fail without a database; errors on the contract
#                    class usually mean the Spring context did not start (read the surefire report).
# Fix              : give every DB test the PB_DB_PASSWORD guard, keep the other tests free of any database, and make the pom add contract/src/test/java.
# Rollback         : n/a (nothing is changed; target/ folders are rebuilt by Maven).
# Cleanup          : nothing is left running.
# Expected runtime (ESTIMATE): 3 to 8 minutes (four Maven test runs; the first run downloads dependencies).
# Production adaptation: run this offline suite on every commit and the DB-backed suite (PB_DB_PASSWORD set, database service in the pipeline) nightly.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-12 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-12)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # min_run <V>: documented conservative minimum of tests_run. min_skip <V>: documented minimum of skipped.
  min_run() {
    case "$1" in
      layered) printf '15' ;;
      *) printf '40' ;;
    esac
  }
  min_skip() {
    case "$1" in
      layered) printf '1' ;;
      *) printf '0' ;;
    esac
  }

  echo "== S06-12 the full unit suite per variant, offline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: bash scripts/test.sh all (PB_DB_PASSWORD removed from this run) --"
  TEST_RC=0
  TEST_OUT="$(bash scripts/test.sh all 2>&1)" || TEST_RC=$?
  printf '%s\n' "$TEST_OUT" | tail -n 40
  echo "test.sh exit status $TEST_RC"

  echo
  echo "== Assertions =="
  assert_eq "scripts/test.sh all exits 0" "0" "$TEST_RC"
  for V in $VARIANTS; do
    LINE="$(printf '%s\n' "$TEST_OUT" | grep -E "(^|[[:space:]])variant=$V[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    RUN="$(kv "$LINE" tests_run)"
    FAILS="$(kv "$LINE" failures)"
    ERRS="$(kv "$LINE" errors)"
    SKIPS="$(kv "$LINE" skipped)"
    echo "$V: tests_run=${RUN:-?} failures=${FAILS:-?} errors=${ERRS:-?} skipped=${SKIPS:-?}"
    assert_ge "$V: tests_run is at least $(min_run "$V") (documented minimum)" "$(min_run "$V")" "$RUN"
    assert_eq "$V: failures" "0" "$FAILS"
    assert_eq "$V: errors" "0" "$ERRS"
    assert_ge "$V: skipped is a number and at least $(min_skip "$V") (DB tests skipped without a database)" "$(min_skip "$V")" "$SKIPS"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/build.sh`

`````bash
#!/usr/bin/env bash
# build.sh - builds one or all PocketBank variants: mvn -q -f variants/V/pom.xml -Dmaven.test.skip=true package
#
# Usage (from week-06):  bash scripts/build.sh [layered|clean|hexagonal|onion|all]      (default: all)
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies (UNVERIFIED, checks C-01 and C-02: Spring Boot 4.0.0, ArchUnit 1.4.1).
# Every variant is its OWN Maven build (own pom.xml, own target/, no parent POM shared, no aggregation); the loop below runs four
# independent builds and keeps going after a failed one, so one broken variant does not hide the state of the others.
# Expected artefact per variant (printed, and checked after the build):
#   variants/<V>/target/pocketbank-<V>.jar        Spring Boot repackaged jar (java -jar)
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab); run them with:
#   bash scripts/test.sh
# The jars are touched after the build so that lib.sh ensure_built (which compares source and pom.xml times with the jar) does not
# rebuild an unchanged tree.
# Exit status: 0 every selected variant built and its jar is present; 1 a build failed or a jar is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

SELECTED="$(variants_of "${1:-all}")"

require_java21
need_cmd mvn

FAILED=""
for v in $SELECTED; do
  pom="$PROJECT_DIR/variants/$v/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  log "$v: mvn -q -f variants/$v/pom.xml -Dmaven.test.skip=true package"
  if ! ( cd "$PROJECT_DIR" && mvn -q -f "$pom" -Dmaven.test.skip=true package ); then
    log "$v: Maven build FAILED (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
    FAILED="$FAILED $v"
    continue
  fi
  art="$PROJECT_DIR/$(jar_rel "$v")"
  if [ -e "$art" ]; then
    touch "$art"
    log "$v: artefact ok:      $(jar_rel "$v")"
  else
    log "$v: artefact MISSING: $(jar_rel "$v")"
    FAILED="$FAILED $v"
  fi
done

if [ -n "$FAILED" ]; then
  die "build failed for:$FAILED (see the output above)"
fi
log "build complete: $SELECTED"
`````

## `scripts/compare.sh`

`````bash
#!/usr/bin/env bash
# compare.sh - runs the Compare tool over the four variants: java tools/Compare.java --variants variants --format <flat|table>
#
# Usage (from week-06):  bash scripts/compare.sh [--format flat|table]       (default: flat)
# The tool (tools/Compare.java, JDK only, single-file source program, no build step) scans each variant's src/main/java and
# src/test/java and prints per variant: main_files, main_lines, main_packages, inner_files, inner_spring_imports,
# inner_jdbc_imports, framework_imports_total, transactional_sites, ports_or_interfaces, test_files, test_methods, tests_with_spring,
# tests_plain. It counts text and import lines, so the numbers are indicative (known defect 14); it never writes a file and makes no
# judgement. For other arguments use: bash scripts/tool.sh ...
# Exit status: the tool's (0 ran, 2 usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FORMAT="flat"
while [ $# -gt 0 ]; do
  case "$1" in
    --format) need_val "$@"; FORMAT="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$FORMAT" in
  flat|table) ;;
  *) die "--format must be flat or table" ;;
esac

run_tool --variants variants --format "$FORMAT"
`````

## `scripts/db-down.sh`

`````bash
#!/usr/bin/env bash
# db-down.sh - stops and removes the PostgreSQL container of this project (docker compose -p pocketbank-w06 down). Idempotent.
#
# Usage (from week-06):  bash scripts/db-down.sh [--volumes]
#   (default)   the container and its network are removed, the data volume pocketbank-w06-pgdata is KEPT: the next db-up.sh starts
#               with the same data and the same passwords (.run/db-password and .run/db-admin-password are kept as well)
#   --volumes   also removes the volume pocketbank-w06-pgdata: all data of the four schemas is lost and the next db-up.sh runs the init
#               script again (role and schemas are recreated with the password in .run/db-password)
# Only this Compose project is addressed (-p pocketbank-w06); nothing here prunes or removes any other container, image, network or
# volume, and the running application variants are not touched (stop them with: bash scripts/stop.sh all).
# Exit status: 0 done; 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

VOLUMES="false"
case "${1:-}" in
  '') ;;
  --volumes) VOLUMES="true" ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac
[ "$#" -le 1 ] || die "at most one option is accepted"

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"

if [ "$VOLUMES" = "true" ]; then
  log "removing the container AND the volume pocketbank-w06-pgdata (all database data of this lab is deleted)"
  dc down --volumes >/dev/null || die "docker compose down --volumes failed (see the message above)"
else
  log "removing the container (the volume pocketbank-w06-pgdata is kept)"
  dc down >/dev/null || die "docker compose down failed (see the message above)"
fi
log "done"
`````

## `scripts/db-up.sh`

`````bash
#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project (127.0.0.1:20605) and waits until it is healthy. Idempotent.
#
# Usage (from week-06):  bash scripts/db-up.sh
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-password (the application role pocketbank_app) and .run/db-admin-password (the container superuser
#      pocketbank_admin): 48 hex characters each (openssl rand -hex 24, else od on /dev/urandom), mode 600, ONLY when they do not
#      exist yet; they are reused until the files are deleted
#   3. hands both to Compose through the ENVIRONMENT only (PB_DB_PASSWORD, PB_DB_ADMIN_PASSWORD; never a command line, never printed)
#   4. docker compose -p pocketbank-w06 -f compose.yaml up -d
#   5. waits at most 90 seconds for the container health check, then proves that the application role can log in with its password
#      and that the four schemas pb_layered, pb_clean, pb_hexagonal, pb_onion exist (psql INSIDE the container against the compose
#      service name 'db', a non-loopback address, so pg_hba asks for the password; the password is set inside the container from its
#      own environment, nothing secret is on any command line)
# It refuses to start when 127.0.0.1:20605 is already used by something that is not this project's container.
#
# SECURITY: the container environment (and therefore 'docker inspect pocketbank-w06-db') shows both passwords to anyone who can run
# docker on this machine; treat .run/ as sensitive. That is acceptable for a local laboratory and wrong for production (ADR-014).
# The init script db/init/10-roles-and-schemas.sh only runs on the FIRST start with an empty volume: if you delete .run/ by hand but keep
# the volume, the new passwords will not match and the login check fails. Remedy: bash scripts/db-down.sh --volumes, then db-up again.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"
mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true

ensure_secret_file "$DB_ADMIN_PASSWORD_FILE"
ensure_secret_file "$DB_PASSWORD_FILE"

if [ "$(db_container_running)" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d"
dc up -d >/dev/null || die "docker compose up failed (see the message above; is Docker running?)"

# wait_healthy <seconds>: returns when the container health check reports healthy; dies when it stops or never gets healthy.
wait_healthy() {
  local limit="$1" i=0 h=""
  while [ "$i" -lt "$limit" ]; do
    h="$(docker inspect --format '{{.State.Health.Status}}' "$DB_CONTAINER" 2>/dev/null || true)"
    if [ "$h" = "healthy" ]; then return 0; fi
    if [ "$(db_container_running)" = "false" ]; then
      docker logs --tail 20 "$DB_CONTAINER" >&2 || true
      die "the container $DB_CONTAINER stopped during start-up (log above)"
    fi
    i=$((i + 1))
    sleep 1
  done
  docker logs --tail 20 "$DB_CONTAINER" >&2 || true
  die "the container $DB_CONTAINER did not become healthy within $limit seconds (last status: ${h:-none})"
}
wait_healthy 90

# login_check: the application role logs in over a non-loopback address and sees the four schemas. The SQL goes through standard
# input; PGPASSWORD is set inside the container from the container's own PB_DB_PASSWORD, for that one psql process only.
# Returns 0 only when the count of the four schemas is 4.
login_check() {
  local n
  n="$(printf '%s\n' "SELECT count(*) FROM pg_namespace WHERE nspname IN ('pb_layered','pb_clean','pb_hexagonal','pb_onion');" \
    | dc exec -T db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" psql -h db -U pocketbank_app -d pocketbank -At -v ON_ERROR_STOP=1 -f -' 2>/dev/null)" || return 1
  [ "$n" = "4" ]
}
if ! bounded 30 login_check; then
  die "the database is healthy but the application role could not log in with .run/db-password, or the four schemas are missing, or the check timed out. Either db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/db-down.sh --volumes, then bash scripts/db-up.sh."
fi
log "database ready: 127.0.0.1:$DB_PORT database pocketbank (container $DB_CONTAINER, role pocketbank_app, schemas pb_layered pb_clean pb_hexagonal pb_onion; secrets in .run/, never printed)"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of one or all PocketBank variants.
#
# Usage (from week-06):  bash scripts/health.sh [layered|clean|hexagonal|onion|all]      (default: all)
# Output, one line per variant (the persistence and lab values are the ones recorded at start in .run/):
#   variant=<v> port=<p> app=UP|DOWN persistence=<jdbc|memory|none> lab=<true|false|none>
# and, for 'all', a line  database=listening|closed port=20605  (a TCP check only: it does not log in).
# Exit status: 0 every variant that is started (pid file or live process) answers {"status":"UP"} and at least one is started;
#              1 a started variant does not answer UP (log: .run/<variant>.log);
#              2 nothing selected is running.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

SEL="${1:-all}"
STARTED=0
UNHEALTHY=0
SELECTED="$(variants_of "$SEL")"
for v in $SELECTED; do
  recorded="false"
  alive="false"
  [ -f "$RUN_DIR/$v.pid" ] && recorded="true"
  if variant_pid "$v" >/dev/null 2>&1; then alive="true"; fi
  app="DOWN"
  if [ "$recorded" = "true" ] || [ "$alive" = "true" ]; then
    STARTED=$((STARTED + 1))
    if printf '%s' "$(curl -sS --max-time 3 "$(url_of "$v")/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
      app="UP"
    else
      UNHEALTHY=$((UNHEALTHY + 1))
    fi
  fi
  per="$(read_first_line "$RUN_DIR/$v.persistence")"
  lab="$(read_first_line "$RUN_DIR/$v.lab")"
  echo "variant=$v port=$(port_of "$v") app=$app persistence=${per:-none} lab=${lab:-none}"
done

if [ "$SEL" = "all" ]; then
  if port_in_use "$DB_PORT"; then
    echo "database=listening port=$DB_PORT"
  else
    echo "database=closed port=$DB_PORT"
  fi
fi

if [ "$STARTED" -eq 0 ]; then
  echo "not running (start one with: bash scripts/start.sh --variant <name> --lab)" >&2
  exit 2
fi
if [ "$UNHEALTHY" -gt 0 ]; then
  echo "UNHEALTHY: $UNHEALTHY started variant(s) do not answer UP (logs: .run/<variant>.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 06 (PocketBank Architecture Lab) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project
# folder (and the one Compose project pocketbank-w06). No secret is stored in a script or placed on a command line: the database
# passwords travel through files with mode 600 under .run/ and through ENVIRONMENT variables only (PB_DB_PASSWORD to the JVM and to
# Compose, PB_DB_ADMIN_PASSWORD to Compose), never through an argument list, a URL or a log.
#
# Four independent applications (layered 20601, clean 20602, hexagonal 20603, onion 20604, all 127.0.0.1) and one PostgreSQL 16
# container on 127.0.0.1:20605. Files under .run/ (folder mode 700, files mode 600):
#   db-password  db-admin-password  <variant>.pid  <variant>.log  <variant>.persistence  <variant>.lab  results/

if [ -n "${POCKETBANK_LIB_LOADED:-}" ]; then
  return 0
fi
POCKETBANK_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Everything created from here on (.run/, secrets, logs, result files) is readable by this user only. The umask also applies to the
# sourcing script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

VARIANTS="layered clean hexagonal onion"
DB_PORT="20605"
COMPOSE_PROJECT="pocketbank-w06"
DB_CONTAINER="pocketbank-w06-db"
DB_PASSWORD_FILE="$RUN_DIR/db-password"
DB_ADMIN_PASSWORD_FILE="$RUN_DIR/db-admin-password"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[pocketbank] %s\n' "$*" >&2; }
die() { printf '[pocketbank] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# usage_of <script>: prints the header comment of a script (everything between the shebang and the first 'set -euo pipefail' line)
# without the leading '# '.
usage_of() {
  awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { sub(/^# ?/, ""); print }' "$1"
}

# need_val <option> [value...]: the option needs a value that does not look like another option. Call it as: need_val "$@"
need_val() {
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. Secrets are never read from it (the database passwords are generated into .run/).
ENV_KEYS="PB_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable).
load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
  return 0
}
load_env_file

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (use whatever 'java' and 'mvn' are on PATH).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  # first line that carries the version (an ambient JAVA_TOOL_OPTIONS makes java print a "Picked up ..." line before it)
  first="$(printf '%s\n' "$out" | grep -m 1 ' version "' || true)"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ----------------------------------------------------------------------------------------------- variants

# is_variant <name>: true for layered, clean, hexagonal or onion.
is_variant() {
  case "${1:-}" in
    layered|clean|hexagonal|onion) return 0 ;;
  esac
  return 1
}

# port_of <variant>: prints 20601..20604; dies for an unknown variant.
port_of() {
  case "${1:-}" in
    layered) printf '20601' ;;
    clean) printf '20602' ;;
    hexagonal) printf '20603' ;;
    onion) printf '20604' ;;
    *) die "unknown variant '${1:-}' (expected one of: $VARIANTS)" ;;
  esac
}

# url_of <variant>: prints http://127.0.0.1:<port>
url_of() { printf 'http://127.0.0.1:%s' "$(port_of "${1:-}")"; }

# default_persistence <variant>: layered supports jdbc only (ADR-003); the others default to memory.
default_persistence() {
  if [ "${1:-}" = "layered" ]; then printf 'jdbc'; else printf 'memory'; fi
}

# variants_of <selector>: prints the variants a script argument selects: 'all' (or empty) means every variant, a name means that one.
variants_of() {
  case "${1:-all}" in
    all|'') printf '%s' "$VARIANTS" ;;
    layered|clean|hexagonal|onion) printf '%s' "$1" ;;
    *) die "unknown variant '$1' (expected one of: $VARIANTS all)" ;;
  esac
}

# jar_rel <variant>: the repackaged jar, relative to the project root.
jar_rel() { printf 'variants/%s/target/pocketbank-%s.jar' "$1" "$1"; }

# --------------------------------------------------------------------------------------------- processes

# _cmd_matches <command line> <pattern...>: true when the command line contains one of the patterns.
_cmd_matches() {
  local cmd="$1" pat
  shift
  for pat in "$@"; do
    case "$cmd" in
      *"$pat"*) return 0 ;;
    esac
  done
  return 1
}

# live_pid <pidfile> <pattern...>: prints the pid and returns 0 when the pid file names a live process whose command line contains one
# of the patterns (guards against a pid reused by an unrelated process after a reboot); returns 1 otherwise.
live_pid() {
  local f="$1" pid cmd
  shift
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  is_uint "$pid" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  _cmd_matches "$cmd" "$@" || return 1
  printf '%s' "$pid"
}

# variant_pid <variant>: pid of the running application (java -jar pocketbank-<variant>.jar), or return 1.
variant_pid() { live_pid "$RUN_DIR/$1.pid" "pocketbank-$1.jar"; }

# running_variants: prints the variants that have a pid file (started by start.sh), space separated.
running_variants() {
  local v out=""
  for v in $VARIANTS; do
    if [ -f "$RUN_DIR/$v.pid" ]; then out="$out $v"; fi
  done
  printf '%s' "${out# }"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# port_owner_hint <port>: prints (stderr) which process listens on the port when lsof exists. Never kills anything.
port_owner_hint() {
  if command -v lsof >/dev/null 2>&1; then
    lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null | sed -n '1,3p' >&2 || true
  fi
  return 0
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PB_*, POCKETBANK_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
# This is 'env -i' without putting anything on a command line (a secret exported afterwards stays out of every argument list).
_scrub_environment() {
  local v
  for v in $(compgen -A export || true); do
    case " PATH HOME LANG TMPDIR " in
      *" $v "*) continue ;;
    esac
    unset "$v" 2>/dev/null || true
  done
  return 0
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# _signal_tree <SIGNAL> <pid>: sends the signal (TERM, KILL, ...) to <pid> and to all of its descendants, nothing else.
_signal_tree() {
  local sig="$1" root="${2:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "-$sig" "$p" 2>/dev/null || true
  done
  return 0
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/x.sh' has java and tee below it).
kill_tree() { _signal_tree TERM "${1:-}"; }

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell and for each extra pid given. Tolerates empty
# or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# stop_process <label> <pidfile> <wait seconds> <pattern...>: idempotent stop of the process named by the pid file. SIGTERM (graceful),
# a bounded wait, then SIGKILL of that pid tree only. Refuses to signal a pid whose command line does not contain one of the patterns.
# Removes the pid file. Always returns 0.
stop_process() {
  local label="$1" pf="$2" wait_s="$3" pid cmd i=0 limit
  shift 3
  if [ ! -f "$pf" ]; then
    log "$label: not running (no pid file)"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  if ! is_uint "$pid"; then
    rm -f "$pf"
    log "$label: removed an invalid pid file"
    return 0
  fi
  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pf"
    log "$label: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  if ! _cmd_matches "$cmd" "$@"; then
    rm -f "$pf"
    log "$label: pid $pid is not the expected process; refusing to signal it, pid file removed"
    return 0
  fi
  log "$label: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  limit=$((wait_s * 2))
  while [ "$i" -lt "$limit" ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 0.5
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$label: still running after $wait_s s: SIGKILL of its process tree"
    _signal_tree KILL "$pid"
    i=0
    while [ "$i" -lt 10 ] && kill -0 "$pid" 2>/dev/null; do
      i=$((i + 1))
      sleep 0.5
    done
  fi
  rm -f "$pf"
  log "$label: stopped"
  return 0
}

# ------------------------------------------------------------------------------------------------ HTTP

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME (seconds, as curl prints it) and HTTP_TIME_MS (integer milliseconds).
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"; HTTP_TIME_MS="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  if is_num "$HTTP_TIME"; then
    HTTP_TIME_MS="$(awk -v t="$HTTP_TIME" 'BEGIN { printf "%d", t * 1000 + 0.5 }')"
  else
    HTTP_TIME_MS="0"
  fi
  return 0
}

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure), HTTP_BODY, HTTP_TIME, HTTP_TIME_MS,
# HTTP_HEADERS (the response header block, CR removed) and HTTP_CURL_EXIT (curl's exit status, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one.
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/pocketbank-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  fi
  HTTP_HEADERS="$(tr -d '\r' < "$hdr" 2>/dev/null || true)"
  rm -f "$hdr"
  HTTP_CURL_EXIT="$rc"
  _http_parse "$raw"
  return 0
}

# http_header <NAME>: prints the value of a header of the last http_call (case-insensitive, last occurrence), empty when absent.
http_header() {
  awk -v n="$(printf '%s' "$1" | tr 'A-Z' 'a-z')" '
    { k = $0; sub(/:.*/, "", k); if (tolower(k) == n) { v = $0; sub(/^[^:]*:[ \t]*/, "", v); last = v } }
    END { print last }' <<<"$HTTP_HEADERS"
}

# _has_content_type <args...>: true when one of the curl arguments is a Content-Type header (then api does not add its own, so a
# scenario can send another media type: curl would otherwise send both headers).
_has_content_type() {
  local a
  for a in "$@"; do
    case "$a" in
      [Cc]ontent-[Tt]ype:*) return 0 ;;
    esac
  done
  return 1
}

# _id_safe <name> <value>: dies unless the value is made of [A-Za-z0-9._-] only (ids and keys that go into a URL or a JSON string).
_id_safe() {
  case "$2" in
    ''|*[!A-Za-z0-9._-]*) die "$1 must consist of letters, digits, dot, underscore and dash only" ;;
  esac
  return 0
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent.
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# skip_scenario <reason>: prints the reason and scenario_result=SKIPPED assertions=0 failed=0, then exits the scenario with status 0.
skip_scenario() {
  printf 'SKIPPED  %s\n' "$*"
  printf '\nscenario_result=SKIPPED assertions=0 failed=0\n'
  exit 0
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# sources_newer_than <artefact> <variant>: true when the artefact is missing, or any runtime source (src/main) or the pom.xml of the
# variant is newer. Tests (src/test) and the shared contract sources are deliberately NOT compared: they do not end up in the jar
# (counting them made Maven run again on every call in an earlier week).
sources_newer_than() {
  local art="$1" v="$2" dir n
  dir="$PROJECT_DIR/variants/$v"
  [ -e "$art" ] || return 0
  if [ -d "$dir/src/main" ]; then
    n="$(find "$dir/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$dir/pom.xml" ] && [ "$dir/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# ensure_built [variant|all]: runs scripts/build.sh for each selected variant (default all) whose jar is missing, or whose pom.xml or
# a main source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build
# output goes to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local vs v art rebuild
  vs="$(variants_of "${1:-all}")"
  for v in $vs; do
    art="$PROJECT_DIR/$(jar_rel "$v")"
    rebuild="false"
    if [ ! -e "$art" ] || sources_newer_than "$art" "$v"; then rebuild="true"; fi
    if [ "$rebuild" = "true" ]; then
      log "$v: the jar is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
      bash "$PROJECT_DIR/scripts/build.sh" "$v" 1>&2 || die "build of $v failed; see the Maven output above"
    fi
    [ -e "$art" ] || die "build did not produce $(jar_rel "$v")"
  done
  return 0
}

# run_tool <ARGS...>: runs the Compare tool from the project root:  java tools/Compare.java ARGS  (JDK only, single-file source
# program, no build step; the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output; the exit status is the
# tool's (0 ran, 2 usage error).
run_tool() {
  require_java21
  [ -f "$PROJECT_DIR/tools/Compare.java" ] || die "tools/Compare.java not found"
  ( cd "$PROJECT_DIR" && exec java tools/Compare.java "$@" )
}

# ------------------------------------------------------------------------------ PocketBank scenario helpers
# None of these prints a secret; nothing here needs one (the HTTP API has no credentials, known defect 5).

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-]. The prefix is
# sanitised (other characters become '-') and cut to 20 characters; n must be an unsigned integer. RUNTAG is fixed per sourcing
# shell, so the same arguments print the same key within one run and never collide with an earlier run (the applications keep keys
# until they restart or a lab reset).
idem_key() {
  local p="${1:-key}" n="${2:-0}" k
  is_uint "$n" || die "idem_key: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9._-' '-')"
  p="${p:0:20}"
  [ -n "$p" ] || p="key"
  k="$p-$RUNTAG-$n"
  { [ "${#k}" -ge 8 ] && [ "${#k}" -le 64 ]; } || die "idem_key: the key '$k' is not 8..64 characters"
  printf '%s' "$k"
}

# api <VARIANT> <METHOD> <PATH> [BODY] [KEY] [extra curl args...]: one request to url_of VARIANT + PATH. PATH starts with '/' and is
# relative to the host root (callers pass /api/v1/accounts, /lab/info, /actuator/health). BODY empty = no body; otherwise it is
# sent with --data-raw and 'Content-Type: application/json' (unless an extra '-H Content-Type: ...' is given, which wins). KEY
# empty = no Idempotency-Key header. Sets HTTP_CODE (000 when no connection), HTTP_BODY, HTTP_HEADERS (see http_call). Returns 0.
api() {
  local v="${1:-}" method="${2:-}" path="${3:-}" body="${4:-}" key="${5:-}" url
  local -a args
  [ "$#" -ge 3 ] || die "api: usage: api VARIANT METHOD PATH [BODY] [KEY] [curl args...]"
  # validated here, not only inside port_of: a die inside $(url_of ...) would end the subshell and leave a wrong URL behind
  is_variant "$v" || die "api: unknown variant '$v' (expected one of: $VARIANTS)"
  case "$path" in
    /*) ;;
    *) die "api: PATH must start with '/', got '$path'" ;;
  esac
  url="$(url_of "$v")$path"
  if [ "$#" -ge 5 ]; then shift 5; else shift "$#"; fi
  args=()
  if [ -n "$key" ]; then args+=(-H "Idempotency-Key: $key"); fi
  if [ -n "$body" ]; then
    if ! _has_content_type "$@"; then args+=(-H 'Content-Type: application/json'); fi
    args+=(--data-raw "$body")
  fi
  http_call "$method" "$url" ${args[@]+"${args[@]}"} "$@"
  return 0
}

# transfer <VARIANT> <KEY> <FROM> <TO> <AMOUNT>: POST /api/v1/transfers with Idempotency-Key KEY and the JSON body
# {"fromAccount","toAccount","amountMinor"}. Account ids and KEY must consist of [A-Za-z0-9._-]; AMOUNT must be an integer (minor
# units). Scenarios that need a hostile request build it with api. Sets HTTP_*.
transfer() {
  local v="${1:-}" key="${2:-}" from="${3:-}" to="${4:-}" amount="${5:-}"
  _id_safe key "$key"; _id_safe fromAccount "$from"; _id_safe toAccount "$to"
  is_int "$amount" || die "transfer: AMOUNT must be an integer, got '$amount'"
  api "$v" POST /api/v1/transfers "$(printf '{"fromAccount":"%s","toAccount":"%s","amountMinor":%s}' "$from" "$to" "$amount")" "$key"
  return 0
}

# balance <VARIANT> <ACCOUNT>: prints balanceMinor of GET /api/v1/accounts/ACCOUNT; prints nothing when the answer is not 200.
# (It runs in a subshell when used as $(balance ...), so HTTP_* of that call are not visible to the caller.)
balance() {
  _id_safe account "${2:-}"
  api "$1" GET "/api/v1/accounts/$2"
  if [ "$HTTP_CODE" = "200" ]; then json_val "$HTTP_BODY" balanceMinor; fi
  return 0
}

# lab_reset <VARIANT>: POST /lab/reset. Dies unless the answer is 200 (is the variant running with --lab?).
lab_reset() {
  api "$1" POST /lab/reset
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# lab_failure <VARIANT> <NONE|AFTER_DEBIT|AFTER_CREDIT>: POST /lab/failure?at=AT. Dies unless the answer is 200.
lab_failure() {
  case "${2:-}" in
    NONE|AFTER_DEBIT|AFTER_CREDIT) ;;
    *) die "lab_failure: AT must be NONE, AFTER_DEBIT or AFTER_CREDIT, got '${2:-}'" ;;
  esac
  api "$1" POST "/lab/failure?at=$2"
  if [ "$HTTP_CODE" != "200" ]; then die "lab failure of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# variant_up <VARIANT>: returns 0 when GET /actuator/health answers 200.
variant_up() {
  [ "$(http_status "$(url_of "$1")/actuator/health" 3)" = "200" ]
}

# require_variant <VARIANT>: exit 2 (precondition missing) with a hint unless the variant answers health and was started with --lab.
require_variant() {
  local v="${1:-}" lab
  is_variant "$v" || die "require_variant: unknown variant '$v'"
  lab="$(read_first_line "$RUN_DIR/$v.lab")"
  if ! variant_up "$v" || { [ -n "$lab" ] && [ "$lab" != "true" ]; }; then
    echo "precondition failed: variant $v is not running with the lab endpoints. Start it with: bash scripts/start.sh --variant $v --lab" >&2
    exit 2
  fi
  return 0
}

# require_db: exit 2 (precondition missing) unless 127.0.0.1:20605 accepts a TCP connection and .run/db-password exists.
require_db() {
  if ! port_in_use "$DB_PORT" || [ ! -s "$DB_PASSWORD_FILE" ]; then
    echo "precondition failed: the database is not available (127.0.0.1:$DB_PORT closed or .run/db-password missing). Start it with: bash scripts/db-up.sh" >&2
    exit 2
  fi
  return 0
}

# start_variant <VARIANT> [PERSISTENCE]: bash scripts/start.sh --variant V --persistence P --lab (P defaults to memory, layered: jdbc).
# Returns start.sh's status (non-zero when the start failed or was refused), so 'if start_variant ...' works.
start_variant() {
  local v="${1:-}" p="${2:-}" rc=0
  is_variant "$v" || die "start_variant: unknown variant '$v'"
  if [ -z "$p" ]; then p="$(default_persistence "$v")"; fi
  case "$p" in
    jdbc|memory) ;;
    *) die "start_variant: PERSISTENCE must be jdbc or memory, got '$p'" ;;
  esac
  bash "$PROJECT_DIR/scripts/start.sh" --variant "$v" --persistence "$p" --lab || rc=$?
  if [ "$rc" -ne 0 ]; then log "start.sh failed (variant=$v persistence=$p, exit $rc)"; fi
  return "$rc"
}

# stop_variant <VARIANT>: bash scripts/stop.sh V (idempotent; nothing running is not an error).
stop_variant() {
  is_variant "${1:-}" || die "stop_variant: unknown variant '${1:-}'"
  bash "$PROJECT_DIR/scripts/stop.sh" "$1" >/dev/null 2>&1 || true
  return 0
}

# restore_default_runtime: the documented final state of a scenario that started variants: nothing is left running
# (bash scripts/stop.sh all). Scenarios call it from their EXIT trap.
restore_default_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
  return 0
}

# wait_ready [VARIANT] [SECONDS]: bounded wait (default 60) until GET /actuator/health answers UP, for the named variant or, without
# one, for every variant that has a pid file. The arguments may come in any order (a known variant name, an unsigned integer).
# Returns 1 at once for a variant whose JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec),
# so a live recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit=60 sel="" a vs v start deadline body rec
  for a in "$@"; do
    if is_variant "$a"; then sel="$a"
    elif is_uint "$a"; then limit="$a"
    else die "wait_ready: unexpected argument '$a'"
    fi
  done
  if [ -n "$sel" ]; then vs="$sel"; else vs="$(running_variants)"; fi
  [ -n "$vs" ] || return 1
  for v in $vs; do
    start="$(date +%s)"
    deadline=$((start + limit))
    while :; do
      [ "$(date +%s)" -lt "$deadline" ] || return 1
      if ! variant_pid "$v" >/dev/null 2>&1; then
        rec="$(read_first_line "$RUN_DIR/$v.pid")"
        if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
      fi
      body="$(curl -sS --max-time 2 "$(url_of "$v")/actuator/health" 2>/dev/null || true)"
      if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then break; fi
      sleep 0.5
    done
  done
  return 0
}

# ------------------------------------------------------------------------------------ database (Compose)

# need_docker: docker and the 'docker compose' v2 plugin must exist.
need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "the 'docker compose' v2 plugin is required (docker compose version failed)"
}

# random_hex48: 48 hex characters (24 random bytes) from openssl when present, else from /dev/urandom through od. Never printed here.
random_hex48() {
  local s=""
  if command -v openssl >/dev/null 2>&1; then
    s="$(openssl rand -hex 24 2>/dev/null | tr -d '\n\r ' || true)"
  fi
  if [ "${#s}" -ne 48 ]; then
    s="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
  fi
  printf '%s' "$s"
}

# ensure_secret_file <file>: creates the file with a new random 48 hex character secret (mode 600) ONLY when it is missing or empty.
ensure_secret_file() {
  local f="$1" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  s="$(random_hex48)"
  [ "${#s}" -eq 48 ] || die "could not generate a random secret (got ${#s} characters)"
  mkdir -p "$RUN_DIR"
  chmod 700 "$RUN_DIR" 2>/dev/null || true
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}

# dc <docker compose args...>: docker compose for THIS project only (-p pocketbank-w06, this compose.yaml). The two passwords are
# exported for the command inside a subshell (environment only). compose.yaml refuses to be read without them (the ':?' form), so
# for commands that never use them (down, ps, logs) a non-secret placeholder stands in when the files are missing; 'up' is refused then.
dc() {
  local a="" p=""
  if [ -s "$DB_ADMIN_PASSWORD_FILE" ]; then a="$(cat "$DB_ADMIN_PASSWORD_FILE")"; fi
  if [ -s "$DB_PASSWORD_FILE" ]; then p="$(cat "$DB_PASSWORD_FILE")"; fi
  if [ -z "$a" ] || [ -z "$p" ]; then
    case " $* " in
      *" up "*) die "the database secrets are missing: run bash scripts/db-up.sh (it generates them), not docker compose directly" ;;
    esac
    [ -n "$a" ] || a="unused-placeholder-not-a-secret"
    [ -n "$p" ] || p="unused-placeholder-not-a-secret"
  fi
  (
    export PB_DB_ADMIN_PASSWORD="$a" PB_DB_PASSWORD="$p"
    exec docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"
  )
}

# bounded <seconds> <command...>: runs the command (a function or a program) in the background and abandons it after <seconds>, so a
# hung 'docker compose exec' can never block a script for ever. Output is discarded. Returns the command's status, or 1 on timeout.
bounded() {
  local limit="$1" pid i=0
  shift
  ( "$@" >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge "$limit" ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}

# db_container_running: prints true or false for the container of this project (never touches another container).
db_container_running() {
  local s
  s="$(docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true)"
  if [ "$s" = "true" ]; then printf 'true'; else printf 'false'; fi
}
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - resets the lab state of running variants: POST /lab/reset. Needs the variant started with --lab.
#
# Usage (from week-06):  bash scripts/reset.sh [layered|clean|hexagonal|onion|all]      (default: all)
# What a lab reset does inside the variant (brief section 3): restores ACC-A and ACC-B to 100000, deletes all transfers, ledger entries
# and stored idempotency keys, restarts the transfer sequence at 1 and sets the failure point to NONE. With the jdbc adapters this
# deletes rows of that variant's schema in the database; nothing else is touched (no container, no file, no other variant).
# Output, one line per selected variant:
#   variant=<v> reset=ok | reset=skipped (not running) | reset=failed http=<code>
# Exit status: 0 every variant that was reset answered 200 (for 'all', variants that are not running are skipped; at least one must
# have been reset); 1 a reset failed (for example 404: the variant runs without --lab); 2 a NAMED variant is not running, or for
# 'all' none is.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

SEL="${1:-all}"
DONE=0
FAILED=0
SELECTED="$(variants_of "$SEL")"
for v in $SELECTED; do
  if ! variant_up "$v"; then
    echo "variant=$v reset=skipped (not running)"
    continue
  fi
  api "$v" POST /lab/reset
  if [ "$HTTP_CODE" = "200" ]; then
    echo "variant=$v reset=ok"
    DONE=$((DONE + 1))
  else
    echo "variant=$v reset=failed http=$HTTP_CODE"
    FAILED=$((FAILED + 1))
  fi
done

if [ "$FAILED" -gt 0 ]; then
  echo "a reset failed: the variant must run with --lab (bash scripts/start.sh --variant <name> --lab)" >&2
  exit 1
fi
if [ "$DONE" -eq 0 ]; then
  echo "nothing was reset: no selected variant is running (bash scripts/start.sh --variant <name> --lab)" >&2
  exit 2
fi
exit 0
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 06 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-06):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S06-07       run a single scenario (ids S06-01 .. S06-12): bash scenarios/S06-07.sh
#   bash scripts/run-scenario.sh all          run S06-01 .. S06-12 in order and print a PASS / FAIL / SKIPPED table
#
# A single run uses what is ALREADY running. A scenario whose precondition is missing (a variant that is not running, no database)
# prints one explanatory line and exits 2, with nothing asserted; start what it names first, for example
#   bash scripts/start.sh --variant clean --lab        bash scripts/db-up.sh
# Scenarios that need another configuration start and stop variants themselves and leave nothing running when they finish.
# 'all' gives every scenario a clean slate: it stops all variants before each scenario and after the last one (it does NOT start any
# variant and does not start the database: the scenarios start the variants they need; the database scenarios S06-05, S06-06 (jdbc
# half) and S06-07 need 'bash scripts/db-up.sh' first and exit 2 without it). It keeps going after a failure. The table reads the last
# line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'
# because nothing was proven; a missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed
# as SKIPPED, never as PASS, and does not make 'all' fail. 'all' prints  passed=N failed=M skipped=K total=12  and exits 1 when any
# scenario failed, else 0. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
# Output of every run is kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
IDS="S06-01 S06-02 S06-03 S06-04 S06-05 S06-06 S06-07 S06-08 S06-09 S06-10 S06-11 S06-12"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the earlier weeks); empty for a missing file.
title_of() {
  if [ -f "$1" ]; then
    awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
  fi
}

list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S06-01.sh .. S06-12.sh)" >&2; fi
  return 0
}

# result_word <capture file>: PASS, FAIL or SKIPPED from the last scenario_result= line, empty when there is none.
result_word() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=}"
  printf '%s' "${line%% *}"
}

# result_counts <capture file>: 'assertions=N failed=M' from the last scenario_result= line.
result_counts() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=* }"
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S06-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S06-01 .. S06-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Start what it names (a variant: bash scripts/start.sh --variant <name> --lab; the database: bash scripts/db-up.sh)."
    } >&2
  fi
  return "$status"
}

case "$ARG" in
  -h|--help) usage_of "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    PASSED=0
    COUNT=0
    for id in $IDS; do
      COUNT=$((COUNT + 1))
      rc=0
      word=""
      counts=""
      ran="no"
      if [ -f "$PROJECT_DIR/scenarios/$id.sh" ]; then
        # clean slate: nothing of an earlier scenario may be left running
        bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
        run_one "$id" || rc=$?
        ran="yes"
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
      fi
      if [ "$ran" = "no" ]; then
        verdict="FAIL"; counts="(scenario script missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="(exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="(exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $counts  $(title_of "$PROJECT_DIR/scenarios/$id.sh")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts ONE PocketBank variant in the background (127.0.0.1 only, cleartext HTTP). The four variants may run together.
#
# Usage (from week-06):
#   bash scripts/start.sh --variant layered|clean|hexagonal|onion [--persistence jdbc|memory] [--lab] [--heap 256m]
#
#   --variant V        required: layered (port 20601), clean (20602), hexagonal (20603) or onion (20604)
#   --persistence P    jdbc or memory. Default: memory, except layered which is jdbc only. layered with memory is REFUSED here
#                      (its @Transactional service layer ties rollback to the JDBC transaction manager: ADR-003, ADR-007)
#   --lab              enable the /lab/** endpoints (pocketbank.lab.enabled=true); without it /lab/** answers 404
#   --heap 256m        -Xmx of the JVM (default PB_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed.
#
# What it does, in order: validates every option (before anything is built or stopped); for jdbc requires .run/db-password (created
# by scripts/db-up.sh) and a database answering on 127.0.0.1:20605; builds the variant's jar when it is missing or stale
# (ensure_built); stops a running instance of THIS variant; REFUSES to start when the port is in use by a process that is not ours;
# starts  java -jar variants/V/target/pocketbank-V.jar  with the settings as spring arguments (--server.port, --server.address,
# --pocketbank.persistence, --pocketbank.lab.enabled); records .run/V.pid, V.log, V.persistence, V.lab; waits at most 60 seconds for
# GET /actuator/health and prints one line:
#   started variant=<v> persistence=<p> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, PB_*, POCKETBANK_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting
# everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value
# after 'env' would sit on a command line. Only non-secret settings are program arguments.
# SECRET: the database password goes to the JVM ONLY as the environment variable PB_DB_PASSWORD (read from .run/db-password), and only
# when the persistence is jdbc. It is on no command line, in no URL and is never printed or logged. Same-user visibility through
# 'ps eww' and through the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 5, check C-18).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${PB_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PB_HEAP)"; else HEAP="256m"; fi
OPT_VARIANT=""
OPT_PERSISTENCE=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --variant) need_val "$@"; OPT_VARIANT="$2"; shift 2 ;;
    --persistence) need_val "$@"; OPT_PERSISTENCE="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20601..20604)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
[ -n "$OPT_VARIANT" ] || { usage_of "$0" >&2; die "--variant is required (one of: $VARIANTS)"; }
is_variant "$OPT_VARIANT" || die "--variant must be one of: $VARIANTS (got: $OPT_VARIANT)"
VARIANT="$OPT_VARIANT"
PORT="$(port_of "$VARIANT")"
if [ -z "$OPT_PERSISTENCE" ]; then
  PERSISTENCE="$(default_persistence "$VARIANT")"
  PERSISTENCE_SRC="default for $VARIANT"
else
  PERSISTENCE="$OPT_PERSISTENCE"
  PERSISTENCE_SRC="flag --persistence"
fi
case "$PERSISTENCE" in
  jdbc|memory) ;;
  *) die "--persistence must be jdbc or memory (got: $PERSISTENCE)" ;;
esac
if [ "$VARIANT" = "layered" ] && [ "$PERSISTENCE" = "memory" ]; then
  die "layered supports only --persistence jdbc: its @Transactional service layer ties rollback to the JDBC transaction manager (ADR-003, ADR-007). Use clean, hexagonal or onion for memory."
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

DB_PW=""
if [ "$PERSISTENCE" = "jdbc" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "persistence jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  chmod 600 "$DB_PASSWORD_FILE" 2>/dev/null || true
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
  port_in_use "$DB_PORT" || die "persistence jdbc needs the database on 127.0.0.1:$DB_PORT, which does not answer: bash scripts/db-up.sh"
fi

require_java21
need_cmd curl
ensure_built "$VARIANT"

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PB_ SPRING_ SERVER_ MANAGEMENT_ POCKETBANK_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PB_HEAP) ;;   # consumed above as a tunable default, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done
for _v in JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS; do
  if [ -n "${!_v:-}" ]; then
    SCRUBBED="$SCRUBBED $_v"
    unset "$_v"
  fi
done

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$VARIANT.log"
VPID="$RUN_DIR/$VARIANT.pid"

# ---- 4. stop a running instance of this variant, then refuse to start when the port is used by something that is not ours
bash "$PROJECT_DIR/scripts/stop.sh" "$VARIANT" || true
if port_in_use "$PORT"; then
  log "ERROR: port $PORT is already in use by a process that is not ours (it has no matching .run/$VARIANT.pid). Stop that process or free the port:"
  port_owner_hint "$PORT"
  exit 1
fi

# ---- 5. report: effective settings (never a secret)
log "effective variant         = $VARIANT"
log "effective persistence     = $PERSISTENCE ($PERSISTENCE_SRC)"
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
if [ "$PERSISTENCE" = "jdbc" ]; then
  log "database password         = from .run/db-password, handed to the JVM as environment variable PB_DB_PASSWORD only (never printed)"
fi
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$VLOG" ]; then
    log "last 30 lines of .run/$VARIANT.log:"
    tail -n 30 "$VLOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" "$VARIANT" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$VARIANT")"
JVM_OPTS=("-Xmx$HEAP")
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1" "--pocketbank.persistence=$PERSISTENCE" "--pocketbank.lab.enabled=$OPT_LAB")

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$VARIANT.persistence" "$RUN_DIR/$VARIANT.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (DB_PW, JAR_FILE, PERSISTENCE ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n DB_PW JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR VLOG PERSISTENCE
# The environment is assembled inside a subshell that then exec's java, so the password lives only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  if [ "$PERSISTENCE" = "jdbc" ]; then
    export PB_DB_PASSWORD="$DB_PW"
  fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"
DB_PW=""
unset DB_PW

printf '%s\n' "$PERSISTENCE" > "$RUN_DIR/$VARIANT.persistence"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/$VARIANT.lab"

# ---- 7. bounded wait (60 s): GET /actuator/health answers UP
ready_now() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$PORT/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! variant_pid "$VARIANT" >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "variant $VARIANT did not become ready within 60 seconds (or exited); persistence=$PERSISTENCE"
fi

log "pid $PID_NEW, log .run/$VARIANT.log (stop with: bash scripts/stop.sh $VARIANT)"
printf 'started variant=%s persistence=%s lab=%s url=http://127.0.0.1:%s\n' "$VARIANT" "$PERSISTENCE" "$OPT_LAB" "$PORT"
exit 0
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the PocketBank variant(s) recorded in .run/<variant>.pid. Idempotent.
#
# Usage (from week-06):  bash scripts/stop.sh [layered|clean|hexagonal|onion|all]      (default: all)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the
# pid file after checking that the process really is ours (pocketbank-<variant>.jar in the command line; guards against pid reuse).
# It never uses pkill or killall and never signals anything else. Removes .run/<variant>.pid, .persistence and .lab. The logs, the
# database password files (.run/db-password, .run/db-admin-password, mode 600) and the database container are left in place
# (stop the database with: bash scripts/db-down.sh).
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

# assigned first: a die inside $(...) in a 'for' list would be swallowed, an assignment stops the script (set -e)
SELECTED="$(variants_of "${1:-all}")"
for v in $SELECTED; do
  stop_process "$v" "$RUN_DIR/$v.pid" 10 "pocketbank-$v.jar"
  rm -f "$RUN_DIR/$v.persistence" "$RUN_DIR/$v.lab"
done
exit 0
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the tests of one or all variants with Maven and prints a short summary per variant and in total.
#
# Usage (from week-06):
#   bash scripts/test.sh [layered|clean|hexagonal|onion|all] [--with-db] [-- <maven arguments>]
#     (no variant = all)  mvn -q -f variants/V/pom.xml test
#   bash scripts/test.sh clean -- -Dtest='*PlainTest'                 only the plain inner-ring tests of clean
#   bash scripts/test.sh all -- -Dtest='Architecture*Test'            only the architecture tests of every variant
#   --with-db   hands .run/db-password to Maven as the environment variable PB_DB_PASSWORD (environment only, never a command line)
#               so that the database tests run (they also need the database: bash scripts/db-up.sh). WITHOUT this flag every
#               ambient PB_DB_PASSWORD is removed, so a default run is offline and the skipped counts are reproducible.
# The Maven arguments after '--' are limited to -Dname=value properties and the flags -q -B -e -o (nothing that could point Maven at
# another pom or settings file). When -Dtest is used, -Dsurefire.failIfNoSpecifiedTests=false is added (a variant may have no test
# that matches); a run where nothing matched shows as tests_run=0.
#
# The Spring tests start their OWN server on a random port with the memory adapter, so they need no running variant and do not collide
# with ports 20601..20604; a running variant is not touched. Every ambient setting that Spring would read from the process environment
# (SPRING_*, SERVER_*, MANAGEMENT_*, POCKETBANK_*) is removed first. The first run needs internet access (UNVERIFIED, C-01, C-02, C-03).
# Output of every variant is also saved under .run/results/ (it contains no secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (variants/V/target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as:
#   variant=V tests_run=N failures=N errors=N skipped=N
#   variant=V maven_exit_status=N
#   total tests_run=N failures=N errors=N skipped=N
# Exit status: 0 every selected variant's Maven run succeeded and no test failed or errored; 1 otherwise; 2 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SEL=""
WITH_DB="false"
EXTRA=()
while [ $# -gt 0 ]; do
  case "$1" in
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    --) shift; EXTRA=("$@"); break ;;
    layered|clean|hexagonal|onion|all)
      [ -z "$SEL" ] || { usage_of "$0" >&2; echo "only one variant selector is accepted" >&2; exit 2; }
      SEL="$1"; shift ;;
    *) usage_of "$0" >&2; echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done
[ -n "$SEL" ] || SEL="all"

# Maven arguments: only -Dname=value (letters, digits and . _ - * # , ! | in the value) or one of -q -B -e -o.
HAS_TEST_FILTER="false"
if [ "${#EXTRA[@]}" -gt 0 ]; then
  for a in "${EXTRA[@]}"; do
    case "$a" in
      -q|-B|-e|-o) ;;
      -D*)
        printf '%s' "$a" | grep -Eq '^-D[A-Za-z][A-Za-z0-9_.-]*(=[A-Za-z0-9_.*#,!|-]*)?$' || { echo "refused Maven argument: $a" >&2; exit 2; }
        case "$a" in -Dtest=*|-Dtest) HAS_TEST_FILTER="true" ;; esac
        ;;
      *) echo "refused Maven argument (only -Dname=value, -q, -B, -e, -o are accepted): $a" >&2; exit 2 ;;
    esac
  done
fi

require_java21
need_cmd mvn

# Ambient settings that would change what the tests expect.
for _prefix in SPRING_ SERVER_ MANAGEMENT_ POCKETBANK_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done
unset PB_DB_PASSWORD PB_DB_ADMIN_PASSWORD 2>/dev/null || true
if [ "$WITH_DB" = "true" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "--with-db needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  port_in_use "$DB_PORT" || die "--with-db needs the database on 127.0.0.1:$DB_PORT: bash scripts/db-up.sh"
  PB_DB_PASSWORD="$(cat "$DB_PASSWORD_FILE")"
  export PB_DB_PASSWORD
fi

mkdir -p "$RUN_DIR/results"
chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
MARKER="$RUN_DIR/results/.test-marker"
touch "$MARKER"
# one second of margin for file systems with a coarse time stamp: every report of this run is written well after the marker
sleep 1

# sum_reports <reports dir>: prints "run failures errors skipped" added up over the *.txt reports newer than the marker.
sum_reports() {
  local dir="$1" reports f
  reports=""
  if [ -d "$dir" ]; then
    reports="$(find "$dir" -name '*.txt' -type f -newer "$MARKER" 2>/dev/null || true)"
  fi
  if [ -z "$reports" ]; then
    echo "0 0 0 0"
    return 0
  fi
  { printf '%s\n' "$reports" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done; } | awk '
    { for (i = 1; i <= NF; i++) {
        if ($i == "run:") r += $(i + 1) + 0
        if ($i == "Failures:") f += $(i + 1) + 0
        if ($i == "Errors:") e += $(i + 1) + 0
        if ($i == "Skipped:") s += $(i + 1) + 0 } }
    END { printf "%d %d %d %d\n", r, f, e, s }'
}

TOTAL_R=0; TOTAL_F=0; TOTAL_E=0; TOTAL_S=0
OVERALL=0
SELECTED="$(variants_of "$SEL")"
for v in $SELECTED; do
  pom="$PROJECT_DIR/variants/$v/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  OUT="$(result_file "test-$v")"
  MVN_ARGS=(-q -f "$pom" test)
  if [ "${#EXTRA[@]}" -gt 0 ]; then MVN_ARGS+=("${EXTRA[@]}"); fi
  if [ "$HAS_TEST_FILTER" = "true" ]; then MVN_ARGS+=("-Dsurefire.failIfNoSpecifiedTests=false"); fi
  log "$v: mvn ${MVN_ARGS[*]}"
  status=0
  ( cd "$PROJECT_DIR" && mvn "${MVN_ARGS[@]}" ) 2>&1 | tee "$OUT" || status=$?

  echo "== $v: surefire summary (reports newer than the start of this run; quiet mode prints only failures above) =="
  counts="$(sum_reports "$PROJECT_DIR/variants/$v/target/surefire-reports")"
  set -- $counts
  r="$1"; f="$2"; e="$3"; s="$4"
  if [ "$r" -eq 0 ] && [ "$status" -eq 0 ]; then
    echo "note: no surefire report files from this run were found for $v (no test matched?)"
  fi
  echo "variant=$v tests_run=$r failures=$f errors=$e skipped=$s"
  echo "variant=$v maven_exit_status=$status"
  TOTAL_R=$((TOTAL_R + r)); TOTAL_F=$((TOTAL_F + f)); TOTAL_E=$((TOTAL_E + e)); TOTAL_S=$((TOTAL_S + s))
  if [ "$status" -ne 0 ] || [ "$f" -ne 0 ] || [ "$e" -ne 0 ]; then OVERALL=1; fi
done
rm -f "$MARKER"

echo "total tests_run=$TOTAL_R failures=$TOTAL_F errors=$TOTAL_E skipped=$TOTAL_S"
exit "$OVERALL"
`````

## `scripts/tool.sh`

`````bash
#!/usr/bin/env bash
# tool.sh - runs the Compare tool (tools/Compare.java) with the arguments you give:
#   java tools/Compare.java ARGS      (JDK 21 only, single-file source program: no build step)
#
# Usage (from week-06):  bash scripts/tool.sh --variants variants [--format flat|table]
# Examples:
#   bash scripts/tool.sh --variants variants
#   bash scripts/tool.sh --variants variants --format table
# The working directory of the tool is the project root, so '--variants variants' works from anywhere. Standard output is the tool's
# output; the tool never writes files. For the default invocation use: bash scripts/compare.sh
# Exit status: the tool's (0 ran, 2 usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
`````

