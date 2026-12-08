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
