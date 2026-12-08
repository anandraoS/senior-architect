#!/usr/bin/env bash
# seed.sh - resets the fixture of the RUNNING application: ledger and transfers of THIS schema (or Mongo database) deleted, accounts
# ACC-A, ACC-B, ACC-C, ... re-created with the given opening balance, extra accounts deleted
# (POST /admin/fixture/reset?balanceMinor=N&accounts=N&confirm=RESET-POCKETBANK).
#
# Usage (from week-03):
#   bash scripts/seed.sh [--accounts N] [--balance MINOR] [--port N]
#     --accounts N     number of accounts, 2..20 (default 2: ACC-A "Asha Rao" and ACC-B "Bala Iyer")
#     --balance MINOR  opening balance of every account in minor units (paise), 0..100000000 (default 1000000 = INR 10,000.00)
#     --port N         target an instance on another port (1024..65535); default is read from .run/ like every other script
# Output keys: seed_url=URL  seed_accounts=N  seed_balance_minor=N  seed_total_minor=N  then the server's JSON answer.
# The admin token is read from .run/admin-token and sent through curl's stdin configuration, never on a command line.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ACCOUNTS="2"
BALANCE="1000000"
PORT=""
while [ $# -gt 0 ]; do
  case "$1" in
    --accounts) [ $# -ge 2 ] || die "--accounts needs a value"; ACCOUNTS="$2"; shift 2 ;;
    --balance) [ $# -ge 2 ] || die "--balance needs a value"; BALANCE="$2"; shift 2 ;;
    --port) [ $# -ge 2 ] || die "--port needs a value"; PORT="$2"; shift 2 ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) sed -n '2,12p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
is_uint "$ACCOUNTS" || die "--accounts must be an integer"
{ [ "$ACCOUNTS" -ge 2 ] && [ "$ACCOUNTS" -le 20 ]; } || die "--accounts must be between 2 and 20"
is_uint "$BALANCE" || die "--balance must be an integer number of minor units"
{ [ "$BALANCE" -ge 0 ] && [ "$BALANCE" -le 100000000 ]; } || die "--balance must be between 0 and 100000000"
if [ -n "$PORT" ]; then is_port "$PORT" || die "--port must be a number between 1024 and 65535"; fi
need_cmd curl

if [ -n "$PORT" ]; then URL="http://127.0.0.1:$PORT"; else URL="$(url_of)"; fi
[ "$(http_status "$URL/actuator/health" 5)" != "000" ] || die "no PocketBank answers on $URL: start it first (bash scripts/start.sh)"

admin_call POST "$URL/admin/fixture/reset?balanceMinor=$BALANCE&accounts=$ACCOUNTS&confirm=RESET-POCKETBANK"
if [ "$HTTP_CODE" != "200" ]; then
  die "fixture reset on $URL failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
fi
GOT="$(json_num "$HTTP_BODY" accounts)"
[ "$GOT" = "$ACCOUNTS" ] || die "fixture reset answered without the expected account count ($ACCOUNTS): $HTTP_BODY"
echo "seed_url=$URL"
echo "seed_accounts=$GOT"
echo "seed_balance_minor=$(json_num "$HTTP_BODY" balanceMinor)"
echo "seed_total_minor=$(json_num "$HTTP_BODY" totalMinor)"
echo "$HTTP_BODY"
