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
