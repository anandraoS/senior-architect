#!/usr/bin/env bash
# Scenario ID      : S01-10
# Title            : Administrator CSV import - validation, idempotency and access control
# Business impact  : The catalogue is imported from spreadsheets by an administrator. Bad rows must be rejected with a
#                    reason without blocking good rows, a re-sent file must not create duplicates, and only the
#                    administrator may import.
# Prerequisites    : Java 21, nothing on port 20101. The app is started with a per-run random admin token (scripts/start.sh).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-10   or   bash scenarios/S01-10.sh)
# Configuration key to change : booknest.admin.token (empty = admin disabled, 503); scripts/start.sh generates one per
#                    run into .run/admin-token. Row limit 50,000; body limit 5 MiB; catalogue ceiling 200,000 books.
# Predicted symptoms (PREDICTED, not measured): fixtures/import-mixed.csv has 4 valid rows and 6 invalid ones (duplicate in
#                    the file, duplicate of a seed SKU, unknown genre, rating 60, 6 fields instead of 7, year 1200);
#                    first import: accepted=4 rejected=6 totalBooks=10004; second import: accepted=0 rejected=10; wrong
#                    content type -> 415; no token or wrong token -> 401; imported books become searchable.
# Diagnostic hypotheses: validation too strict or too lax; auth bypass; non-idempotent import. Evidence: the report fields
#                    and the HTTP statuses asserted below, plus the unit tests CsvImporterTest and SecureDefaultsApiTest.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in CsvImporter/AdminAuth).
# Rollback         : restart the app: the catalogue lives in memory and returns to the seed fixture.
# Cleanup          : the scenario stops the app (trap); delete .run/ (it holds the token) with: bash scripts/reset.sh --yes
# Production adaptation: authenticate with a real identity provider, audit every import (who, when, counts), import into a
#                    staging table and swap atomically, enforce size/row limits at the gateway as well.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-10)"
FIXTURE="scenarios/fixtures/import-mixed.csv"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-10 CSV import: validation, idempotency, access control =="
  [ -f "$FIXTURE" ] || die "missing fixture $FIXTURE"
  bash scripts/start.sh --heap 512m || { echo "start.sh failed"; exit 1; }
  TOKEN="$(admin_token)"
  URL="$BASE_URL/admin/import"

  R1="$(curl_with_token "$TOKEN" -sS --max-time 30 -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  echo "first import : $R1"
  R2="$(curl_with_token "$TOKEN" -sS --max-time 30 -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  echo "second import: $R2"
  S_JSON="$(curl_with_token "$TOKEN" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/json' --data-binary 'x')"
  S_BADTOKEN="$(curl_with_token "not-the-real-token" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  S_NOTOKEN="$(curl -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  S_HEADER="$(curl_with_token "$TOKEN" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary 'sku,title')"
  echo "statuses: json-content-type=$S_JSON wrong-token=$S_BADTOKEN no-token=$S_NOTOKEN bad-header=$S_HEADER"
  SEARCH="$(api_get "$BASE_URL/books?q=ash+glass")"
  echo "search ash+glass: $SEARCH"
  bash scripts/stop.sh

  echo
  echo "== Assertions (order of JSON fields is not relied upon) =="
  assert_eq "first import accepted the 4 valid rows" "4" "$(json_num "$R1" accepted)"
  assert_eq "first import rejected the 6 invalid rows" "6" "$(json_num "$R1" rejected)"
  assert_eq "first import: catalogue grew from 10000 to 10004" "10004" "$(json_num "$R1" totalBooks)"
  assert_eq "second import accepted nothing (idempotent)" "0" "$(json_num "$R2" accepted)"
  assert_eq "second import rejected all 10 rows" "10" "$(json_num "$R2" rejected)"
  assert_eq "second import: catalogue size unchanged" "10004" "$(json_num "$R2" totalBooks)"
  assert_eq "wrong content type is refused" "415" "$S_JSON"
  assert_eq "wrong token is refused" "401" "$S_BADTOKEN"
  assert_eq "missing token is refused" "401" "$S_NOTOKEN"
  assert_eq "a wrong header is refused as invalid CSV" "400" "$S_HEADER"
  assert_eq "the imported quoted-comma title is searchable (exactly one match)" "1" "$(json_num "$SEARCH" total)"
  assert_contains "the search response names the imported SKU" "$SEARCH" 'FX-003'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
