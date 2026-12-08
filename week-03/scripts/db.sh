#!/usr/bin/env bash
# db.sh - looks into the PocketBank databases through psql / mongosh INSIDE the project's own containers.
#
# Usage (from week-03):
#   bash scripts/db.sh psql [--schema NAME] [-- <psql arguments>]
#                                      psql as role pocketbank_app on database pocketbank; with no arguments and a terminal it is
#                                      interactive; SQL can also be piped in or given with -- -c '...'. The session search_path is
#                                      NAME (pocketbank | pocketbank_test; default pocketbank), so unqualified table names resolve there.
#   bash scripts/db.sh activity        pg_stat_activity of database pocketbank (pid, application, state, wait event, running time, first
#                                      80 characters of the query) plus the keys app_connections=N active_sessions=N waiting_sessions=N
#                                      (application sessions only: psql sessions, the helper of this script, are excluded)
#   bash scripts/db.sh invariants [SCHEMA]
#                                      checks INV-TOTAL, INV-LEDGER, INV-PAIRED and INV-NONNEG with SQL against SCHEMA (pocketbank |
#                                      pocketbank_test; default pocketbank), prints one PASS or FAIL line each plus the keys schema=,
#                                      inv_total_ok=, inv_ledger_ok=, inv_paired_ok=, inv_nonneg_ok=, and exits non-zero when one fails
#   bash scripts/db.sh plan [SCHEMA]   EXPLAIN (ANALYZE, BUFFERS) of  SELECT * FROM <table> WHERE account_id = 'PL-0007' ORDER BY id DESC
#                                      LIMIT 20  for plan_entries_noidx and plan_entries_idx (run scripts/seed-plan-lab.sh first)
#   bash scripts/db.sh locks           waiting sessions and the pids that block them, then pg_locks joined with pg_stat_activity
#                                      (database pocketbank, other sessions only), plus the keys waiting_sessions=N blocking_pids=LIST
#   bash scripts/db.sh mongo [-- <JavaScript to run>]
#                                      mongosh INSIDE the mongo container (UNVERIFIED, C-13/C-14), database pocketbank, authenticated as
#                                      pb_mongo_admin by a script that reads the password from the container's own environment (see
#                                      SECURITY). With a terminal and no JavaScript: an interactive shell. With JavaScript (one string, for
#                                      example -- 'printjson(db.accounts.find().toArray())'): that code is run and the shell exits. With
#                                      neither: prints the collection names. Start the container with db-up.sh --mongo.
# A leading '--schema NAME' (before the subcommand) is accepted for psql, invariants and plan.
#
# SECURITY: nothing here puts the database password on a host command line or in the host environment. The script runs 'sh -c' INSIDE
# the container through 'docker compose exec'; for psql the password comes from the container's own PB_DB_PASSWORD (set by compose.yaml)
# for that one process, and PGOPTIONS=-csearch_path=<validated schema>. psql connects over TCP to the compose service name (-h db inside
# the container, a non-loopback address that pg_hba does not trust) so the password is genuinely verified. mongosh is started WITHOUT
# credentials and authenticates from JavaScript, db.getSiblingDB("admin").auth("pb_mongo_admin", process.env.MONGO_INITDB_ROOT_PASSWORD),
# so the Mongo root password is on NO command line (host or container); UNVERIFIED that mongosh exposes process.env and honours auth() on a
# connection started this way (check C-13). The JavaScript text you pass is visible on the container command line, so never put a
# secret in it. Every docker command uses -p pocketbank-w03.
# Reading other sessions' SQL needs the pg_monitor role that db/init/10-roles-and-schemas.sh grants to pocketbank_app.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

SCHEMA_ARG=""
if [ "${1:-}" = "--schema" ]; then
  [ $# -ge 2 ] || die "--schema needs a value: pocketbank or pocketbank_test"
  SCHEMA_ARG="$2"
  shift 2
fi
SUB="${1:-}"
case "$SUB" in
  ''|-h|--help) usage; [ -n "$SUB" ] && exit 0; exit 1 ;;
  psql|activity|invariants|plan|locks|mongo) shift ;;
  *) usage >&2; die "unknown subcommand: $SUB" ;;
esac

# pick_schema [positional candidate]: sets SCHEMA from the candidate, else from a leading --schema, else pocketbank. The value is
# whitelisted because it is interpolated into SQL and into the search_path.
pick_schema() {
  SCHEMA="${1:-${SCHEMA_ARG:-pocketbank}}"
  case "$SCHEMA" in
    pocketbank|pocketbank_test) ;;
    *) die "schema must be one of: pocketbank, pocketbank_test" ;;
  esac
}

need_docker
if [ "$SUB" = "mongo" ]; then
  # compose interpolates the WHOLE compose.yaml, so even 'exec mongo' needs PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD to be set
  # (the real values when .run/ has them, else a non-secret parse-only marker); dc exports the two Mongo variables itself.
  load_db_passwords_for_teardown
  [ "$(mongo_container_running)" = "true" ] || die "the mongo container $MONGO_CONTAINER is not running: bash scripts/db-up.sh --mongo (UNVERIFIED path)"
else
  load_db_passwords
  [ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"
fi

DB_SCHEMA="pocketbank"   # search_path of the psql session (the environment is ignored); changed only through --schema

case "$SUB" in
  psql)
    if [ "${1:-}" = "--schema" ]; then
      [ $# -ge 2 ] || die "--schema needs a value: pocketbank or pocketbank_test"
      SCHEMA_ARG="$2"
      shift 2
    fi
    pick_schema ""
    DB_SCHEMA="$SCHEMA"
    if [ "${1:-}" = "--" ]; then shift; fi
    if [ $# -eq 0 ] && [ -t 0 ] && [ -t 1 ]; then DB_INTERACTIVE=1; fi
    dc_exec_psql "$@"
    ;;

  activity)
    dc_exec_psql -q <<'EOSQL'
\pset footer off
SELECT pid, application_name AS app, state, wait_event_type, wait_event,
       now() - query_start AS running_for, left(query, 80) AS query
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND pid <> pg_backend_pid() AND backend_type = 'client backend'
 ORDER BY query_start NULLS LAST;
\pset format unaligned
\pset tuples_only on
SELECT 'app_connections=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend';
SELECT 'active_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active';
SELECT 'waiting_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND wait_event_type = 'Lock';
EOSQL
    ;;

  invariants)
    pick_schema "${1:-}"
    # The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
    # is parsed badly by macOS bash 3.2.
    IFS= read -r -d '' SQL <<EOSQL || true
SELECT
  (SELECT COALESCE(sum(balance_minor), 0) FROM $SCHEMA.accounts),
  (SELECT COALESCE(sum(opening_minor), 0) FROM $SCHEMA.accounts),
  (SELECT count(*) FROM $SCHEMA.accounts WHERE balance_minor < 0),
  (SELECT count(*) FROM $SCHEMA.accounts a
    WHERE a.opening_minor
          + COALESCE((SELECT sum(e.amount_minor) FROM $SCHEMA.ledger_entries e WHERE e.account_id = a.id AND e.direction = 'CREDIT'), 0)
          - COALESCE((SELECT sum(e.amount_minor) FROM $SCHEMA.ledger_entries e WHERE e.account_id = a.id AND e.direction = 'DEBIT'), 0)
          <> a.balance_minor),
  (SELECT count(*) FROM $SCHEMA.transfers t
    WHERE NOT (
      (SELECT count(*) FROM $SCHEMA.ledger_entries e
        WHERE e.transfer_id = t.id AND e.direction = 'DEBIT' AND e.account_id = t.from_account AND e.amount_minor = t.amount_minor) = 1
      AND (SELECT count(*) FROM $SCHEMA.ledger_entries e
        WHERE e.transfer_id = t.id AND e.direction = 'CREDIT' AND e.account_id = t.to_account AND e.amount_minor = t.amount_minor) = 1
      AND (SELECT count(*) FROM $SCHEMA.ledger_entries e WHERE e.transfer_id = t.id) = 2)),
  (SELECT count(*) FROM $SCHEMA.accounts),
  (SELECT count(*) FROM $SCHEMA.transfers);
EOSQL
    ROW="$(printf '%s\n' "$SQL" | dc_exec_psql -q -At -F '|')" || die "the invariant query failed (is the schema initialised? start the app once so schema.sql runs)"
    [ -n "$ROW" ] || die "the invariant query returned no row"
    IFS='|' read -r SUM_BAL SUM_OPEN NEG LEDGER_BAD UNPAIRED ACCTS TRANSFERS <<<"$ROW"
    is_uint "$SUM_BAL" && is_uint "$SUM_OPEN" && is_uint "$NEG" && is_uint "$LEDGER_BAD" && is_uint "$UNPAIRED" && is_uint "$ACCTS" && is_uint "$TRANSFERS" \
      || die "unexpected query result: $ROW"
    [ "$ACCTS" -gt 0 ] || die "no accounts in schema $SCHEMA: start the app once (it seeds the fixture) or run bash scripts/seed.sh"
    echo "schema=$SCHEMA"
    echo "accounts=$ACCTS"
    echo "transfers=$TRANSFERS"
    T_OK="false"; L_OK="false"; P_OK="false"; N_OK="false"
    if [ "$SUM_BAL" = "$SUM_OPEN" ]; then
      T_OK="true"; pass "INV-TOTAL sum of balances $SUM_BAL equals sum of opening balances $SUM_OPEN"
    else
      fail "INV-TOTAL sum of balances $SUM_BAL differs from sum of opening balances $SUM_OPEN"
    fi
    if [ "$LEDGER_BAD" = "0" ]; then
      L_OK="true"; pass "INV-LEDGER every account: opening + credits - debits = balance"
    else
      fail "INV-LEDGER $LEDGER_BAD account(s) where opening + credits - debits differs from the balance"
    fi
    if [ "$UNPAIRED" = "0" ]; then
      P_OK="true"; pass "INV-PAIRED every transfer has exactly one DEBIT and one CREDIT entry of its amount"
    else
      fail "INV-PAIRED $UNPAIRED transfer(s) without exactly one matching DEBIT and one matching CREDIT entry"
    fi
    if [ "$NEG" = "0" ]; then
      N_OK="true"; pass "INV-NONNEG no account balance below zero"
    else
      fail "INV-NONNEG $NEG account(s) with a negative balance"
    fi
    echo "inv_total_ok=$T_OK"
    echo "inv_ledger_ok=$L_OK"
    echo "inv_paired_ok=$P_OK"
    echo "inv_nonneg_ok=$N_OK"
    if [ "$FAIL_COUNT" -eq 0 ]; then exit 0; fi
    exit 1
    ;;

  plan)
    pick_schema "${1:-}"
    DB_SCHEMA="$SCHEMA"
    echo "== EXPLAIN (ANALYZE, BUFFERS) in schema $SCHEMA, statement: SELECT * FROM <table> WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20 =="
    echo "== SELECT statements only: nothing is changed. The planner's choice can vary with the data and the server (UNVERIFIED, C-10). =="
    IFS= read -r -d '' SQL <<'EOSQL' || true
\echo
\echo -- plan for plan_entries_noidx (table WITHOUT an index on account_id)
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_entries_noidx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20;
\echo
\echo -- plan for plan_entries_idx (table WITH the index plan_entries_idx_account on (account_id, id desc))
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_entries_idx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20;
EOSQL
    printf '%s\n' "$SQL" | dc_exec_psql -q || die "the plan query failed: are the plan lab tables there? run: bash scripts/seed-plan-lab.sh"
    ;;

  locks)
    dc_exec_psql -q <<'EOSQL'
\pset footer off
\echo -- sessions that wait for a lock, and the pids that block them
SELECT a.pid AS waiting_pid, pg_blocking_pids(a.pid) AS blocked_by, a.state, a.wait_event_type, a.wait_event,
       now() - a.query_start AS waiting_for, left(a.query, 60) AS query
  FROM pg_stat_activity a
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid() AND cardinality(pg_blocking_pids(a.pid)) > 0
 ORDER BY a.query_start;
\echo -- locks held or awaited (pg_locks joined with pg_stat_activity)
SELECT a.pid, l.locktype, l.mode, l.granted,
       COALESCE(l.relation::regclass::text, '-') AS relation,
       a.state, a.wait_event_type, a.wait_event, left(a.query, 60) AS query
  FROM pg_locks l
  JOIN pg_stat_activity a ON a.pid = l.pid
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid()
   AND l.locktype IN ('relation', 'transactionid', 'tuple', 'advisory')
 ORDER BY l.granted, a.pid;
\pset format unaligned
\pset tuples_only on
SELECT 'waiting_sessions=' || count(*)
  FROM pg_stat_activity a
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid() AND cardinality(pg_blocking_pids(a.pid)) > 0;
SELECT 'blocking_pids=' || COALESCE(string_agg(DISTINCT p::text, ','), '')
  FROM (SELECT unnest(pg_blocking_pids(a.pid)) AS p
          FROM pg_stat_activity a
         WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid()) x;
EOSQL
    ;;

  mongo)
    # UNVERIFIED (C-13, C-14). The wrapper runs INSIDE the container. mongosh is started without credentials and the JavaScript in
    # MONGO_AUTH_JS authenticates from that container's own environment variable, so no password is on any argv. The JavaScript is
    # handed to 'sh -c' as a positional parameter ($1), where the shell does not expand it again (process.env is JavaScript, not shell).
    # The database name is the last argument (mongosh treats a positional that is not a file as the database to use).
    if [ "${1:-}" = "--" ]; then shift; fi
    [ $# -le 1 ] || die "db.sh mongo takes at most one JavaScript string after '--' (quote it)"
    MONGO_AUTH_JS='db.getSiblingDB("admin").auth("pb_mongo_admin", process.env.MONGO_INITDB_ROOT_PASSWORD);'
    MONGO_WRAPPER='auth="$1"; js="${2:-}"; if [ -n "$js" ]; then exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth $js" pocketbank; elif [ -t 0 ] && [ -t 1 ]; then exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth" --shell pocketbank; else exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth printjson(db.getCollectionNames());" pocketbank; fi'
    if [ $# -eq 0 ] && [ -t 0 ] && [ -t 1 ]; then
      dc --profile mongo exec mongo sh -c "$MONGO_WRAPPER" sh "$MONGO_AUTH_JS"
    else
      dc --profile mongo exec -T mongo sh -c "$MONGO_WRAPPER" sh "$MONGO_AUTH_JS" "$@"
    fi
    ;;
esac
