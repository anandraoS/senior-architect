#!/usr/bin/env bash
# seed-plan-lab.sh - creates and fills the two query-plan lab tables plan_entries_noidx and plan_entries_idx in the application schema
# (pocketbank) by running src/main/resources/db/lab/plan-lab.sql through psql inside the database container as role pocketbank_app,
# then prints the row counts. The SQL file is idempotent (safe to run again). Used by scenario S03-09 before 'bash scripts/db.sh plan'.
#
# Usage (from week-03):  bash scripts/seed-plan-lab.sh
# Output keys: plan_entries_noidx_rows=N  plan_entries_idx_rows=N  (100000 each when the file did what the brief describes)
# Needs the database container (bash scripts/db-up.sh); the application does not have to run. Nothing is written outside the database.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,8p' "$0"; exit 0 ;;
  *) sed -n '2,8p' "$0" >&2; die "unknown option: $1" ;;
esac

SQL_FILE="$PROJECT_DIR/src/main/resources/db/lab/plan-lab.sql"
[ -f "$SQL_FILE" ] || die "missing $SQL_FILE"

need_docker
load_db_passwords
[ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"

DB_SCHEMA="pocketbank"
log "running db/lab/plan-lab.sql in schema $DB_SCHEMA (this fills 100000 rows per table; it can take a few seconds)"
dc_exec_psql -q < "$SQL_FILE" || die "plan-lab.sql failed (see the psql message above)"

# The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
# is parsed badly by macOS bash 3.2.
IFS= read -r -d '' COUNT_SQL <<'EOSQL' || true
SELECT 'plan_entries_noidx_rows', count(*) FROM plan_entries_noidx;
SELECT 'plan_entries_idx_rows', count(*) FROM plan_entries_idx;
EOSQL
COUNTS="$(printf '%s\n' "$COUNT_SQL" | dc_exec_psql -q -At -F '=')" || die "could not count the plan lab rows"
printf '%s\n' "$COUNTS"
