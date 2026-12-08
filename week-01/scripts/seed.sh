#!/usr/bin/env bash
# seed.sh - exports the deterministic fixture as CSV and/or imports extra books into a running BookNest.
#
# Usage (from week-01):
#   bash scripts/seed.sh --export [DIR]     write books.csv, customers.csv and extra-books.csv (DIR default .run/seed)
#   bash scripts/seed.sh --import           import 100 NEW books (extra-books.csv) through /admin/import
#
# The 10,000-book / 100-customer fixture itself is generated in memory at application start-up (deterministic, no
# randomness); this script only makes it inspectable and exercises the admin import. Import needs the app running
# (bash scripts/start.sh); the admin token is read from .run/admin-token and sent through curl's stdin config, so it
# never appears in a process argument list. Re-running --import is harmless: duplicate SKUs are rejected.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

DO_EXPORT="false"
DO_IMPORT="false"
DIR=".run/seed"

while [ $# -gt 0 ]; do
  case "$1" in
    --export)
      DO_EXPORT="true"
      shift
      if [ $# -gt 0 ] && [ "${1#--}" = "$1" ]; then DIR="$1"; shift; fi
      ;;
    --import) DO_IMPORT="true"; shift ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) sed -n '2,12p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
if [ "$DO_EXPORT" != "true" ] && [ "$DO_IMPORT" != "true" ]; then
  sed -n '2,12p' "$0" >&2
  die "nothing to do: pass --export and/or --import"
fi
printf '%s' "$DIR" | grep -Eq '^[A-Za-z0-9._/-]+$' || die "the export directory may only contain letters, digits, . _ / -"
case "$DIR" in /*|*..*) die "the export directory must be relative to week-01 and must not contain '..'" ;; esac

require_java21
need_cmd curl
ensure_classes
cd "$PROJECT_DIR"
mkdir -p "$RUN_DIR"

if [ "$DO_EXPORT" = "true" ] || [ ! -f "$DIR/extra-books.csv" ]; then
  java -cp target/classes com.senior.booknest.lab.SeedCsv --out "$DIR" --extra 100
fi

if [ "$DO_IMPORT" = "true" ]; then
  [ -f "$DIR/extra-books.csv" ] || die "missing $DIR/extra-books.csv"
  log "importing $DIR/extra-books.csv into $BASE_URL"
  TOKEN="$(admin_token)"
  [ -n "$TOKEN" ] || die "no admin token: start the app with scripts/start.sh first"
  curl_with_token "$TOKEN" -sS --fail-with-body --max-time 30 -X POST "$BASE_URL/admin/import" \
    -H 'Content-Type: text/csv' --data-binary @"$DIR/extra-books.csv"
  echo
fi
