#!/usr/bin/env bash
# Scenario ID      : S04-03
# Title            : Pagination walks a 45-event history without gaps or duplicates
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A partner downloads the full event history of a parcel page by page while couriers keep scanning it. With offset paging
#                    (page=3) a new event shifts every later row: the partner sees duplicates or silently misses events. Keyset cursors
#                    ("continue after sequence number N") are stable for appends. A tampered or foreign cursor must be refused, not guessed.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab   (any runtime, REST only),
#                    curl, and the courier token file .run/courier-token. Otherwise the scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-03   or   bash scenarios/S04-03.sh)
# Commands         : POST /lab/reset ; walk GET /api/v1/parcels/PP-000050/history?limit=20 by following nextCursor with curl (PP-000050 has 45 events:
#                    pages of 20, 20 and 5) ; tampered cursor ; a cursor of the wrong kind (a parcel LIST cursor used on a history) ;
#                    page 1, then one courier event on PP-000050 through courier_event (seq 46), then page 2 and page 3 ; a final re-walk.
#                    NOTE (deviation from the first plan 'append x to the cursor'): the page-1 cursor is base64url("h1:20") = aDE6MjA; appending
#                    one letter such as x gives aDE6MjAx, which decodes to "h1:201" and is a VALID cursor (an empty page past the end), so the
#                    tampering here appends the character '*', which is not in the base64url alphabet.
# Configuration key to change : the history page size (query parameter limit, 1..100, default 20) and Limits.MAX_LIMIT in core; the cursor format
#                    (Cursor.encodeSeq / decodeSeq) in core.
# Assertions       : 16 fixed assertions: lab reset 200 (1); clean walk: three pages, sizes '20 20 5', seq list equals 1..45, final nextCursor null (4);
#                    tampered cursor: 400 and invalid_cursor (2); list cursor on history: 400 and invalid_cursor (2); interleaved walk: event append
#                    answers 201, page 2 starts at seq 21, no duplicate seq, the walk covers exactly 1..46 (4); final re-walk: three pages, sizes
#                    '20 20 6', 46 events (3).
# Predicted outcome (PREDICTED, not measured): the clean walk returns 20 + 20 + 5 events, the concatenated seq list is exactly 1..45 with no gap and no
#                    duplicate, the last page has "nextCursor":null. A cursor with a '*' appended and a list cursor both give 400 invalid_cursor.
#                    In the interleaved walk the append of seq 46 between page 1 and page 2 changes nothing for the cursor: page 2 starts at 21,
#                    nothing repeats, and the new event simply shows up at the end of the last page (41..46, six events). A fresh walk afterwards
#                    reads 46 events in pages of 20, 20 and 6.
# Diagnostic hypotheses: a page 2 that starts at 20 or 22 means the cursor is off by one (inclusive instead of exclusive); a duplicate after the append
#                    means the cursor is an offset, not a sequence number; a missing seq 46 in the interleaved walk means the cursor pinned a snapshot;
#                    200 for the tampered cursor means the decoder accepts garbage; 500 means the decode error is not mapped.
# Fix              : keep the cursor an opaque, validated, exclusive "after seq N" value; never expose page numbers or offsets for data that grows.
# Rollback         : the scenario ends with POST /lab/reset (PP-000050 back to 45 events); bash scripts/seed.sh does the same at any time.
# Cleanup          : no application restart, nothing left running. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 to 10 seconds.
# Production adaptation: sign or encrypt cursors if they must not be forged, expire them, cap the page size, and index the sort key; add a total
#                    count only if the product needs it, because it costs a scan and is stale a moment later.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S04-03 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-03)"
status=0
# seqs_of <history page json>: every "seq":N of the page as 'N ' (each number followed by a space); empty when none.
seqs_of() { printf '%s' "$1" | grep -Eo '"seq":[0-9]+' | cut -d: -f2 | tr '\n' ' ' || true; }
# words_of <text>: number of blank separated words.
words_of() { printf '%s' "$1" | wc -w | tr -d ' '; }
# walk_history: follows nextCursor from the first page of PP-000050 with limit=20 (at most 6 pages). Sets WALK_SEQS (all seq values, each followed
# by a space), WALK_PAGES, WALK_SIZES (page sizes separated by a space), WALK_LAST (nextCursor of the last page) and WALK_FIRST_CURSOR.
walk_history() {
  local cur="" url body page n guard=0
  WALK_SEQS=""
  WALK_PAGES=0
  WALK_SIZES=""
  WALK_LAST=""
  WALK_FIRST_CURSOR=""
  while [ "$guard" -lt 6 ]; do
    url="$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
    if [ -n "$cur" ]; then url="$url&cursor=$cur"; fi
    http_call GET "$url"
    body="$HTTP_BODY"
    page="$(seqs_of "$body")"
    n="$(words_of "$page")"
    WALK_SEQS="$WALK_SEQS$page"
    if [ -z "$WALK_SIZES" ]; then WALK_SIZES="$n"; else WALK_SIZES="$WALK_SIZES $n"; fi
    cur="$(json_val "$body" nextCursor)"
    if [ "$guard" -eq 0 ]; then WALK_FIRST_CURSOR="$cur"; fi
    guard=$((guard + 1))
    WALK_PAGES=$guard
    WALK_LAST="$cur"
    if [ -z "$cur" ] || [ "$cur" = "null" ]; then break; fi
  done
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-03 pagination over the 45-event history of PP-000050 (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  EXPECT45="$(seq 1 45 | tr '\n' ' ')"
  EXPECT46="$(seq 1 46 | tr '\n' ' ')"

  echo
  echo "-- step 1: re-create the fixture, then walk the clean history --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"
  walk_history
  A_SEQS="$WALK_SEQS"; A_PAGES="$WALK_PAGES"; A_SIZES="$WALK_SIZES"; A_LAST="$WALK_LAST"; A_FIRST="$WALK_FIRST_CURSOR"
  echo "pages=$A_PAGES sizes=$A_SIZES final nextCursor=$A_LAST"
  echo "seq list: $A_SEQS"

  echo
  echo "-- step 2: tampered cursor and a cursor of the wrong kind --"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=${A_FIRST}*"
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "tampered cursor (page-1 cursor plus '*'): HTTP $T_CODE $T_BODY"
  http_call GET "$BASE_URL/api/v1/parcels?limit=20"
  LIST_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$LIST_CURSOR"
  W_CODE="$HTTP_CODE"; W_BODY="$HTTP_BODY"
  echo "list cursor used on a history: HTTP $W_CODE $W_BODY"

  echo
  echo "-- step 3: page 1, then a courier event (seq 46), then page 2 and page 3 --"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
  P1_SEQS="$(seqs_of "$HTTP_BODY")"
  P1_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  EID="$(event_id s0403 1)"
  courier_event PP-000050 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"appended between pages\"}"
  APPEND_CODE="$HTTP_CODE"
  echo "append between pages: HTTP $APPEND_CODE $HTTP_BODY"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$P1_CURSOR"
  P2_SEQS="$(seqs_of "$HTTP_BODY")"
  P2_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$P2_CURSOR"
  P3_SEQS="$(seqs_of "$HTTP_BODY")"
  B_SEQS="$P1_SEQS$P2_SEQS$P3_SEQS"
  P2_FIRST="${P2_SEQS%% *}"
  DUPS="$(printf '%s' "$B_SEQS" | tr ' ' '\n' | grep -v '^$' | sort | uniq -d | wc -l | tr -d ' ' || true)"
  echo "page 2 first seq=$P2_FIRST duplicates=$DUPS"
  echo "seq list: $B_SEQS"

  echo
  echo "-- step 4: final re-walk (the history now has 46 events) --"
  walk_history
  C_SEQS="$WALK_SEQS"; C_PAGES="$WALK_PAGES"; C_SIZES="$WALK_SIZES"
  echo "pages=$C_PAGES sizes=$C_SIZES events=$(words_of "$C_SEQS")"

  echo
  echo "-- restoring the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  echo "lab reset: HTTP $HTTP_CODE"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "clean walk: three pages" "3" "$A_PAGES"
  assert_eq "clean walk: page sizes" "20 20 5" "$A_SIZES"
  assert_eq "clean walk: concatenated seq list is exactly 1..45" "$EXPECT45" "$A_SEQS"
  assert_eq "clean walk: the last page has nextCursor null" "null" "$A_LAST"
  assert_eq "tampered cursor: status" "400" "$T_CODE"
  assert_eq "tampered cursor: error code" "invalid_cursor" "$(json_val "$T_BODY" error)"
  assert_eq "list cursor on a history: status" "400" "$W_CODE"
  assert_eq "list cursor on a history: error code" "invalid_cursor" "$(json_val "$W_BODY" error)"
  assert_eq "courier event between the pages answers 201" "201" "$APPEND_CODE"
  assert_eq "interleaved walk: page 2 starts at seq 21" "21" "$P2_FIRST"
  assert_eq "interleaved walk: no duplicate seq" "0" "$DUPS"
  assert_eq "interleaved walk: covers exactly 1..46 (the new event is not skipped)" "$EXPECT46" "$B_SEQS"
  assert_eq "re-walk: three pages" "3" "$C_PAGES"
  assert_eq "re-walk: page sizes" "20 20 6" "$C_SIZES"
  assert_eq "re-walk: 46 events" "46" "$(words_of "$C_SEQS")"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
