#!/usr/bin/env bash
# seed.sh - resets the fixture of a RUNNING instance: stock back to N, all carts, reservations and stock events of THAT
# instance's schema deleted (POST /admin/fixture/reset?stock=N&confirm=RESET-PHONERUSH).
#
# Usage (from week-02):
#   bash scripts/seed.sh [--stock N] [--baseline] [--port N]
#     --stock N    new stock, 0..1000 (default 3: the flash-sale fixture)
#     --baseline   target the flawed baseline instance (schema "baseline") instead of the normal one
#     --port N     target an instance on another port (1024..65535); default is read from .run/ like every other script
# Output keys: seed_instance=app|baseline  seed_url=URL  seed_stock=N  then the server's JSON answer.
# The admin token is read from .run/admin-token and sent through curl's stdin configuration, never on a command line.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

STOCK="3"
KIND="app"
PORT=""
while [ $# -gt 0 ]; do
  case "$1" in
    --stock) [ $# -ge 2 ] || die "--stock needs a value"; STOCK="$2"; shift 2 ;;
    --baseline) KIND="baseline"; shift ;;
    --port) [ $# -ge 2 ] || die "--port needs a value"; PORT="$2"; shift 2 ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
is_int "$STOCK" || die "--stock must be an integer"
{ [ "$STOCK" -ge 0 ] && [ "$STOCK" -le 1000 ]; } || die "--stock must be between 0 and 1000"
if [ -n "$PORT" ]; then is_port "$PORT" || die "--port must be a number between 1024 and 65535"; fi
need_cmd curl

if [ -n "$PORT" ]; then URL="http://127.0.0.1:$PORT"; else URL="$(url_of "$KIND")"; fi
[ "$(http_status "$URL/actuator/health" 5)" != "000" ] || die "no PhoneRush answers on $URL: start it first (bash scripts/start.sh$([ "$KIND" = "baseline" ] && echo ' --baseline'))"

admin_call POST "$URL/admin/fixture/reset?stock=$STOCK&confirm=RESET-PHONERUSH"
if [ "$HTTP_CODE" != "200" ]; then
  die "fixture reset on $URL failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
fi
GOT="$(json_num "$HTTP_BODY" stock)"
[ "$GOT" = "$STOCK" ] || die "fixture reset answered without the expected stock ($STOCK): $HTTP_BODY"
echo "seed_instance=$KIND"
echo "seed_url=$URL"
echo "seed_stock=$GOT"
echo "$HTTP_BODY"
