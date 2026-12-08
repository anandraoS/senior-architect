#!/usr/bin/env bash
# db.sh - looks into the PhoneRush database through psql INSIDE the project's own container.
#
# Usage (from week-02):
#   bash scripts/db.sh psql [--schema NAME] [-- <psql arguments>]
#                                                    psql as role phonerush_app on database phonerush; with no arguments and a
#                                                    terminal it is interactive; SQL can also be piped in or given with -- -c '...'.
#                                                    The session search_path is set to NAME (phonerush | baseline | phonerush_test;
#                                                    default phonerush), so unqualified table names resolve in that schema.
#   bash scripts/db.sh activity                      pg_stat_activity of database phonerush (pid, application, state, wait event,
#                                                    running time, first 80 characters of the query) plus the keys
#                                                    app_connections=N active_sessions=N pg_sleep_sessions=N
#                                                    (application sessions only: psql sessions, the 'backend' of this script, are excluded)
#   bash scripts/db.sh invariants [SCHEMA]           INV-STOCK of PHONE-001 in SCHEMA (phonerush | baseline | phonerush_test; default
#                                                    phonerush). Output keys: schema, inv_stock_ok=true|false, total, available, reserved,
#                                                    confirmed, reservations_active, oversold=true|false
#   bash scripts/db.sh plan [SCHEMA]                 EXPLAIN (ANALYZE, BUFFERS) of the checkout UPDATE and of the expiry sweep queries,
#                                                    each inside a transaction that is rolled back (nothing changes)
#   bash scripts/db.sh locks                         pg_locks joined with pg_stat_activity (database phonerush, other sessions only)
#
# SECURITY: nothing here puts the database password on a command line or in the host environment. The script runs 'sh -c' INSIDE the
# database container through 'docker compose exec'; there psql gets PGPASSWORD from the container's own PHONERUSH_DB_PASSWORD (set by
# compose.yaml) for that one process, and PGOPTIONS=-csearch_path=<validated schema>. psql connects over TCP (-h 127.0.0.1 inside the
# container) so the password is genuinely verified. Every docker command uses -p phonerush-w02.
# Reading other sessions' SQL needs the pg_monitor role that db/init/10-roles-and-schemas.sh grants to phonerush_app.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { sed -n '2,25p' "$0"; }
SUB="${1:-}"
case "$SUB" in
  ''|-h|--help) usage; [ -n "$SUB" ] && exit 0; exit 1 ;;
  psql|activity|invariants|plan|locks) shift ;;
  *) usage >&2; die "unknown subcommand: $SUB" ;;
esac

need_docker
load_db_passwords
[ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"

schema_arg() { # optional schema argument -> SCHEMA (whitelisted: it is interpolated into SQL)
  SCHEMA="${1:-phonerush}"
  case "$SCHEMA" in
    phonerush|baseline|phonerush_test) ;;
    *) die "schema must be one of: phonerush, baseline, phonerush_test" ;;
  esac
}

DB_SCHEMA="phonerush"   # search_path of the psql session (the environment is ignored); only 'psql --schema NAME' changes it

case "$SUB" in
  psql)
    if [ "${1:-}" = "--schema" ]; then
      [ $# -ge 2 ] || die "--schema needs a value: phonerush, baseline or phonerush_test"
      schema_arg "$2"
      DB_SCHEMA="$SCHEMA"
      shift 2
    fi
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
 WHERE datname = 'phonerush' AND pid <> pg_backend_pid() AND backend_type = 'client backend'
 ORDER BY query_start NULLS LAST;
\pset format unaligned
\pset tuples_only on
SELECT 'app_connections=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend';
SELECT 'active_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active';
SELECT 'pg_sleep_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active'
   AND query ILIKE '%pg_sleep%' AND query NOT ILIKE '%pg_stat_activity%';
EOSQL
    ;;

  invariants)
    schema_arg "${1:-}"
    # The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
    # is parsed badly by macOS bash 3.2.
    IFS= read -r -d '' SQL <<EOSQL || true
SELECT total, available, reserved, confirmed, active,
       ((available + reserved + confirmed = total) AND available >= 0 AND available <= total),
       (reserved + confirmed > total OR available < 0)
  FROM (
    SELECT i.total, i.available,
           COALESCE((SELECT sum(r.qty) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status = 'RESERVED'), 0) AS reserved,
           COALESCE((SELECT sum(r.qty) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status = 'CONFIRMED'), 0) AS confirmed,
           (SELECT count(*) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status IN ('RESERVED', 'CONFIRMED')) AS active
      FROM $SCHEMA.inventory i
     WHERE i.sku = 'PHONE-001'
  ) x;
EOSQL
    ROW="$(printf '%s\n' "$SQL" | dc_exec_psql -q -At -F '|')" || die "the invariant query failed (is the schema initialised? start the app once so schema.sql runs)"
    [ -n "$ROW" ] || die "no inventory row for PHONE-001 in schema $SCHEMA: start the app (or the baseline instance) once, then seed it"
    IFS='|' read -r TOTAL AVAILABLE RESERVED CONFIRMED ACTIVE OKFLAG OVERFLAG <<<"$ROW"
    is_int "$TOTAL" && is_int "$AVAILABLE" && is_int "$RESERVED" && is_int "$CONFIRMED" && is_int "$ACTIVE" || die "unexpected query result: $ROW"
    case "$OKFLAG" in t) OKFLAG="true" ;; f) OKFLAG="false" ;; *) die "unexpected query result: $ROW" ;; esac
    case "$OVERFLAG" in t) OVERFLAG="true" ;; f) OVERFLAG="false" ;; *) die "unexpected query result: $ROW" ;; esac
    echo "schema=$SCHEMA"
    echo "inv_stock_ok=$OKFLAG"
    echo "total=$TOTAL"
    echo "available=$AVAILABLE"
    echo "reserved=$RESERVED"
    echo "confirmed=$CONFIRMED"
    echo "reservations_active=$ACTIVE"
    echo "oversold=$OVERFLAG"
    ;;

  plan)
    schema_arg "${1:-}"
    echo "== EXPLAIN (ANALYZE, BUFFERS) in schema $SCHEMA; every statement runs inside BEGIN ... ROLLBACK, nothing is kept =="
    echo "== Tables with a handful of rows use sequential scans; the plans only become informative on a larger data set. =="
    IFS= read -r -d '' SQL <<EOSQL || true
\echo -- 1. checkout: the atomic conditional UPDATE
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) UPDATE $SCHEMA.inventory SET available = available - 1 WHERE sku = 'PHONE-001' AND available >= 1;
ROLLBACK;
\echo -- 2. expiry: the sweep query that finds due reservations
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM $SCHEMA.reservations WHERE status = 'RESERVED' AND expires_at <= now() ORDER BY expires_at LIMIT 50;
ROLLBACK;
\echo -- 3. expiry: the guarded UPDATE of one reservation (the id below does not exist; the plan is what matters)
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) UPDATE $SCHEMA.reservations SET status = 'EXPIRED', updated_at = now() WHERE id = '00000000-0000-0000-0000-000000000000'::uuid AND status = 'RESERVED' AND expires_at <= now();
ROLLBACK;
EOSQL
    printf '%s\n' "$SQL" | dc_exec_psql -q
    ;;

  locks)
    dc_exec_psql -q <<'EOSQL'
SELECT a.pid, l.locktype, l.mode, l.granted,
       COALESCE(l.relation::regclass::text, '-') AS relation,
       a.state, a.wait_event_type, a.wait_event, left(a.query, 60) AS query
  FROM pg_locks l
  JOIN pg_stat_activity a ON a.pid = l.pid
 WHERE a.datname = 'phonerush' AND a.pid <> pg_backend_pid()
   AND l.locktype IN ('relation', 'transactionid', 'tuple', 'advisory')
 ORDER BY l.granted, a.pid;
EOSQL
    ;;
esac
